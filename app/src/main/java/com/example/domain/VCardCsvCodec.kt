package com.example.domain

import com.example.data.model.AddressValue
import com.example.data.model.AnniversaryValue
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.LabeledValue
import java.time.Instant
import java.util.Locale
import java.util.UUID

object VCardCsvCodec {
    private fun unescapeVCard(value: String): String =
        value
            .replace(Regex("\\\\n", RegexOption.IGNORE_CASE), "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")
            .trim()

    private fun escapeVCard(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace(Regex("\r?\n"), "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")

    private fun unfoldVCard(text: String): List<String> {
        val rawLines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        val lines = mutableListOf<String>()
        for (line in rawLines) {
            if ((line.startsWith(" ") || line.startsWith("\t")) && lines.isNotEmpty()) {
                lines[lines.lastIndex] = lines.last() + line.substring(1)
            } else if (line.isNotBlank()) {
                lines.add(line)
            }
        }
        return lines
    }

    private fun extractTypeLabel(params: String, fallback: String): String {
        val match = Regex("TYPE=([^;:]+)", RegexOption.IGNORE_CASE).find(params) ?: return fallback
        val raw = match.groupValues[1].split(",").firstOrNull()?.replace("\"", "")?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        return when (raw) {
            "" -> fallback
            "cell", "mobile" -> "Mobile"
            "work" -> "Work"
            "home" -> "Home"
            else -> raw.replaceFirstChar { it.uppercase(Locale.getDefault()) }
        }
    }

    private fun normalizeVCardDate(raw: String): String {
        val s = raw.trim().replace(Regex("^value=date:", RegexOption.IGNORE_CASE), "")
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s)) return s
        if (Regex("^--\\d{2}-\\d{2}$").matches(s)) return s
        Regex("^(\\d{4})(\\d{2})(\\d{2})$").matchEntire(s)?.let {
            return "${it.groupValues[1]}-${it.groupValues[2]}-${it.groupValues[3]}"
        }
        Regex("^--(\\d{2})(\\d{2})$").matchEntire(s)?.let {
            return "--${it.groupValues[1]}-${it.groupValues[2]}"
        }
        return ""
    }

    fun parseVCard(text: String, ownerId: String): List<Contact> {
        val lines = unfoldVCard(text)
        val results = mutableListOf<Contact>()
        val now = Instant.now().toString()
        val colors = listOf("#0B57D0", "#0F766E", "#146C2E", "#B06000", "#6D28D9", "#BE185D", "#0369A1")

        var firstName = ""
        var lastName = ""
        var phoneticFirst = ""
        var phoneticLast = ""
        var nickname = ""
        var organization = ""
        var department = ""
        var jobTitle = ""
        val phones = mutableListOf<LabeledValue>()
        val emails = mutableListOf<LabeledValue>()
        val addresses = mutableListOf<AddressValue>()
        val websites = mutableListOf<LabeledValue>()
        var birthday = ""
        val anniversaries = mutableListOf<AnniversaryValue>()
        val relationships = mutableListOf<LabeledValue>()
        val customFields = mutableListOf<LabeledValue>()
        var notes = ""
        var inCard = false

        fun reset() {
            firstName = ""
            lastName = ""
            phoneticFirst = ""
            phoneticLast = ""
            nickname = ""
            organization = ""
            department = ""
            jobTitle = ""
            phones.clear()
            emails.clear()
            addresses.clear()
            websites.clear()
            birthday = ""
            anniversaries.clear()
            relationships.clear()
            customFields.clear()
            notes = ""
        }

        for (line in lines) {
            val upper = line.uppercase(Locale.US)
            if (upper == "BEGIN:VCARD") {
                reset()
                inCard = true
                continue
            }
            if (upper == "END:VCARD") {
                if (inCard && (firstName.isNotEmpty() || lastName.isNotEmpty() || organization.isNotEmpty() || emails.isNotEmpty() || phones.isNotEmpty())) {
                    results.add(
                        Contact(
                            id = UUID.randomUUID().toString(),
                            ownerId = ownerId,
                            firstName = firstName,
                            lastName = lastName,
                            phoneticFirstName = phoneticFirst,
                            phoneticLastName = phoneticLast,
                            nickname = nickname,
                            organization = organization,
                            department = department,
                            jobTitle = jobTitle,
                            phones = phones.toList(),
                            emails = emails.toList(),
                            addresses = addresses.toList(),
                            websites = websites.toList(),
                            birthday = birthday,
                            anniversaries = anniversaries.toList(),
                            relationships = relationships.toList(),
                            customFields = customFields.toList(),
                            notes = notes,
                            avatarColor = colors[results.size % colors.size],
                            etag = "v1-${UUID.randomUUID().toString().take(8)}",
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                }
                inCard = false
                continue
            }
            if (!inCard) continue

            val colonIdx = line.indexOf(':')
            if (colonIdx == -1) continue
            val keyPart = line.substring(0, colonIdx)
            val valuePart = line.substring(colonIdx + 1)
            val semiIdx = keyPart.indexOf(';')
            val prop = (if (semiIdx == -1) keyPart else keyPart.substring(0, semiIdx))
                .replace(Regex("^[^.]+\\."), "")
                .uppercase(Locale.US)
            val params = if (semiIdx == -1) "" else keyPart.substring(semiIdx + 1)

            when (prop) {
                "N" -> {
                    val parts = valuePart.split(";").map { unescapeVCard(it) }
                    if (parts.getOrNull(0)?.isNotEmpty() == true) lastName = parts[0]
                    if (parts.getOrNull(1)?.isNotEmpty() == true) firstName = parts[1]
                }
                "FN" -> {
                    val fn = unescapeVCard(valuePart)
                    if (firstName.isEmpty() && lastName.isEmpty() && fn.isNotEmpty()) {
                        val split = fn.split(Regex("\\s+"))
                        firstName = split.firstOrNull().orEmpty()
                        lastName = split.drop(1).joinToString(" ")
                    }
                }
                "X-PHONETIC-FIRST-NAME" -> phoneticFirst = unescapeVCard(valuePart)
                "X-PHONETIC-LAST-NAME" -> phoneticLast = unescapeVCard(valuePart)
                "NICKNAME" -> nickname = unescapeVCard(valuePart)
                "ORG" -> {
                    val parts = valuePart.split(";").map { unescapeVCard(it) }
                    organization = parts.getOrNull(0).orEmpty()
                    department = parts.getOrNull(1).orEmpty()
                }
                "TITLE" -> jobTitle = unescapeVCard(valuePart)
                "TEL" -> {
                    val v = unescapeVCard(valuePart)
                    if (v.isNotEmpty()) phones.add(LabeledValue(UUID.randomUUID().toString(), extractTypeLabel(params, "Mobile"), v))
                }
                "EMAIL" -> {
                    val v = unescapeVCard(valuePart)
                    if (v.isNotEmpty()) emails.add(LabeledValue(UUID.randomUUID().toString(), extractTypeLabel(params, "Work"), v))
                }
                "URL" -> {
                    val v = unescapeVCard(valuePart)
                    if (v.isNotEmpty()) websites.add(LabeledValue(UUID.randomUUID().toString(), extractTypeLabel(params, "Website"), v))
                }
                "ADR" -> {
                    val p = valuePart.split(";").map { unescapeVCard(it) }
                    val street = p.getOrNull(2).orEmpty()
                    val city = p.getOrNull(3).orEmpty()
                    val region = p.getOrNull(4).orEmpty()
                    val postal = p.getOrNull(5).orEmpty()
                    val country = p.getOrNull(6).orEmpty()
                    if (listOf(street, city, region, postal, country).any { it.isNotEmpty() }) {
                        addresses.add(AddressValue(UUID.randomUUID().toString(), extractTypeLabel(params, "Home"), street, city, region, postal, country))
                    }
                }
                "BDAY" -> birthday = normalizeVCardDate(valuePart)
                "ANNIVERSARY" -> {
                    val dt = normalizeVCardDate(valuePart)
                    if (dt.isNotEmpty()) anniversaries.add(AnniversaryValue(UUID.randomUUID().toString(), "Anniversary", dt))
                }
                "RELATED", "X-ABRELATEDNAMES" -> {
                    val v = unescapeVCard(valuePart)
                    if (v.isNotEmpty()) relationships.add(LabeledValue(UUID.randomUUID().toString(), extractTypeLabel(params, "Partner"), v))
                }
                "X-KINBOOK-CUSTOM" -> {
                    val v = unescapeVCard(valuePart)
                    if (v.isNotEmpty()) customFields.add(LabeledValue(UUID.randomUUID().toString(), extractTypeLabel(params, "Custom"), v))
                }
                "NOTE" -> {
                    val n = unescapeVCard(valuePart)
                    notes = if (notes.isEmpty()) n else "$notes\n$n"
                }
            }
        }
        return results
    }

    fun exportContactsToVCard(
        contacts: List<Contact>,
        labelsById: Map<String, ContactLabel> = emptyMap(),
    ): String = buildString {
        for (c in contacts) {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("UID:${escapeVCard(c.id)}")
            if (c.etag.isNotEmpty()) appendLine("REV:${escapeVCard(c.updatedAt.ifEmpty { c.etag })}")
            appendLine("N:${escapeVCard(c.lastName)};${escapeVCard(c.firstName)};;;")
            val fn = "${c.firstName} ${c.lastName}".trim().ifEmpty { c.organization.ifEmpty { "Contact" } }
            appendLine("FN:${escapeVCard(fn)}")
            if (c.phoneticFirstName.isNotEmpty()) appendLine("X-PHONETIC-FIRST-NAME:${escapeVCard(c.phoneticFirstName)}")
            if (c.phoneticLastName.isNotEmpty()) appendLine("X-PHONETIC-LAST-NAME:${escapeVCard(c.phoneticLastName)}")
            if (c.nickname.isNotEmpty()) appendLine("NICKNAME:${escapeVCard(c.nickname)}")
            if (c.organization.isNotEmpty() || c.department.isNotEmpty()) {
                val orgLine = if (c.department.isNotEmpty()) "${escapeVCard(c.organization)};${escapeVCard(c.department)}" else escapeVCard(c.organization)
                appendLine("ORG:$orgLine")
            }
            if (c.jobTitle.isNotEmpty()) appendLine("TITLE:${escapeVCard(c.jobTitle)}")
            c.phones.forEach { appendLine("TEL;TYPE=${it.label.uppercase(Locale.US)}:${escapeVCard(it.value)}") }
            c.emails.forEach { appendLine("EMAIL;TYPE=${it.label.uppercase(Locale.US)}:${escapeVCard(it.value)}") }
            c.addresses.forEach {
                appendLine(
                    "ADR;TYPE=${it.label.uppercase(Locale.US)}:;;${escapeVCard(it.street)};${escapeVCard(it.city)};${escapeVCard(it.region)};${escapeVCard(it.postalCode)};${escapeVCard(it.country)}",
                )
            }
            c.websites.forEach { appendLine("URL:${escapeVCard(it.value)}") }
            if (c.birthday.isNotEmpty()) appendLine("BDAY:${c.birthday}")
            c.anniversaries.firstOrNull()?.date?.takeIf { it.isNotEmpty() }?.let { appendLine("ANNIVERSARY:$it") }
            c.relationships.forEach {
                appendLine("RELATED;TYPE=${it.label.uppercase(Locale.US)}:${escapeVCard(it.value)}")
            }
            c.customFields.forEach {
                appendLine("X-KINBOOK-CUSTOM;TYPE=${escapeVCard(it.label)}:${escapeVCard(it.value)}")
            }
            val cats = c.labelIds.mapNotNull { labelsById[it]?.name }
            if (cats.isNotEmpty()) {
                appendLine("CATEGORIES:${cats.joinToString(",") { escapeVCard(it) }}")
            }
            if (c.notes.isNotEmpty()) appendLine("NOTE:${escapeVCard(c.notes)}")
            appendLine("END:VCARD")
        }
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val next = text.getOrNull(i + 1)
            when {
                inQuotes -> {
                    if (ch == '"' && next == '"') {
                        field.append('"')
                        i++
                    } else if (ch == '"') {
                        inQuotes = false
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    row.add(field.toString().trim())
                    field.clear()
                }
                ch == '\n' || (ch == '\r' && next == '\n') -> {
                    if (ch == '\r') i++
                    row.add(field.toString().trim())
                    field.clear()
                    if (row.any { it.isNotEmpty() }) rows.add(row.toList())
                    row.clear()
                }
                ch == '\r' -> {
                    row.add(field.toString().trim())
                    field.clear()
                    if (row.any { it.isNotEmpty() }) rows.add(row.toList())
                    row.clear()
                }
                else -> field.append(ch)
            }
            i++
        }
        row.add(field.toString().trim())
        if (row.any { it.isNotEmpty() }) rows.add(row.toList())
        return rows
    }

    private fun csvEscape(value: String): String =
        if (value.any { it == '"' || it == ',' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }

    fun parseCsvContacts(text: String, ownerId: String): List<Contact> {
        val rows = parseCsvRows(text)
        if (rows.size < 2) return emptyList()
        val headers = rows.first().map { it.lowercase(Locale.US).trim() }
        fun findIdx(patterns: List<String>): Int = headers.indexOfFirst { h -> patterns.any { h == it || h.contains(it) } }

        val firstIdx = findIdx(listOf("first name", "given name", "firstname", "first"))
        val lastIdx = findIdx(listOf("last name", "family name", "lastname", "last"))
        val nameIdx = findIdx(listOf("name", "full name"))
        val nickIdx = findIdx(listOf("nickname"))
        val orgIdx = findIdx(listOf("organization", "company", "org"))
        val deptIdx = findIdx(listOf("department", "dept"))
        val titleIdx = findIdx(listOf("job title", "title", "role"))
        val phoneIdx = findIdx(listOf("phone 1 - value", "mobile", "phone", "telephone"))
        val emailIdx = findIdx(listOf("e-mail 1 - value", "email", "e-mail"))
        val bdayIdx = findIdx(listOf("birthday", "bday", "birth"))
        val notesIdx = findIdx(listOf("notes", "note"))

        val now = Instant.now().toString()
        val colors = listOf("#0B57D0", "#0F766E", "#146C2E", "#B06000", "#6D28D9", "#BE185D")
        val out = mutableListOf<Contact>()

        for (i in 1 until rows.size) {
            val r = rows[i]
            fun get(idx: Int): String = if (idx >= 0) r.getOrNull(idx)?.trim().orEmpty() else ""
            var first = get(firstIdx)
            var last = get(lastIdx)
            if (first.isEmpty() && last.isEmpty() && nameIdx >= 0) {
                val split = get(nameIdx).split(Regex("\\s+"))
                first = split.firstOrNull().orEmpty()
                last = split.drop(1).joinToString(" ")
            }
            val phone = get(phoneIdx)
            val email = get(emailIdx)
            val org = get(orgIdx)
            if (listOf(first, last, org, phone, email).all { it.isEmpty() }) continue

            out.add(
                Contact(
                    id = UUID.randomUUID().toString(),
                    ownerId = ownerId,
                    firstName = first,
                    lastName = last,
                    nickname = get(nickIdx),
                    organization = org,
                    department = get(deptIdx),
                    jobTitle = get(titleIdx),
                    phones = if (phone.isNotEmpty()) listOf(LabeledValue(UUID.randomUUID().toString(), "Mobile", phone)) else emptyList(),
                    emails = if (email.isNotEmpty()) listOf(LabeledValue(UUID.randomUUID().toString(), "Work", email)) else emptyList(),
                    birthday = normalizeVCardDate(get(bdayIdx)),
                    notes = get(notesIdx),
                    avatarColor = colors[out.size % colors.size],
                    etag = "v1-${UUID.randomUUID().toString().take(8)}",
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
        return out
    }

    fun exportContactsToCsv(contacts: List<Contact>): String = buildString {
        appendLine("First Name,Last Name,Nickname,Organization,Department,Job Title,Phone,Email,Birthday,Notes")
        for (c in contacts) {
            val line = listOf(
                c.firstName,
                c.lastName,
                c.nickname,
                c.organization,
                c.department,
                c.jobTitle,
                c.phones.firstOrNull()?.value.orEmpty(),
                c.emails.firstOrNull()?.value.orEmpty(),
                c.birthday,
                c.notes,
            ).joinToString(",") { csvEscape(it) }
            appendLine(line)
        }
    }
}
