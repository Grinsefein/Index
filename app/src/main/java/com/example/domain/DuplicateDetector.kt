package com.example.domain

import com.example.data.model.CleanupSuggestion
import com.example.data.model.Contact
import com.example.data.model.DuplicateGroup

object DuplicateDetector {
    fun findDuplicateGroups(
        contacts: List<Contact>,
        dismissedKeys: List<String>,
    ): List<DuplicateGroup> {
        val active = contacts.filter { it.trashedAt == null && !it.isOtherContact && !it.isSelfProfile }
        val dismissed = dismissedKeys.toSet()
        val visitedPairs = mutableSetOf<String>()
        val parent = mutableMapOf<String, String>()
        val reasons = mutableMapOf<String, MutableSet<String>>()

        fun find(x: String): String {
            val p = parent[x] ?: x
            if (p == x) return x
            val root = find(p)
            parent[x] = root
            return root
        }

        fun union(a: String, b: String) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) parent[rb] = ra
        }

        fun recordReason(a: String, b: String, label: String) {
            val key = listOf(a, b).sorted().joinToString("|")
            if (!visitedPairs.add(key)) {
                reasons.getOrPut(key) { mutableSetOf() }.add(label)
                return
            }
            reasons.getOrPut(key) { mutableSetOf() }.add(label)
            union(a, b)
        }

        val emailMap = mutableMapOf<String, MutableList<String>>()
        val phoneMap = mutableMapOf<String, MutableList<String>>()
        val nameMap = mutableMapOf<String, MutableList<String>>()

        for (c in active) {
            parent[c.id] = c.id
            for (e in c.emails) {
                val k = e.value.trim().lowercase()
                if (k.isNotEmpty()) emailMap.getOrPut(k) { mutableListOf() }.add(c.id)
            }
            for (p in c.phones) {
                val digits = FormatUtils.normalizePhone(p.value)
                val k = if (digits.length >= 7) digits.takeLast(9) else ""
                if (k.isNotEmpty()) phoneMap.getOrPut(k) { mutableListOf() }.add(c.id)
            }
            val fullName = "${c.firstName} ${c.lastName}".trim().lowercase()
            if (fullName.length >= 4) {
                nameMap.getOrPut(fullName) { mutableListOf() }.add(c.id)
            }
        }

        for (ids in emailMap.values) {
            for (i in 1 until ids.size) recordReason(ids[0], ids[i], "Matching email")
        }
        for (ids in phoneMap.values) {
            for (i in 1 until ids.size) recordReason(ids[0], ids[i], "Matching phone")
        }
        for (ids in nameMap.values) {
            for (i in 1 until ids.size) recordReason(ids[0], ids[i], "Matching name")
        }

        val byRoot = mutableMapOf<String, MutableList<Contact>>()
        for (c in active) {
            byRoot.getOrPut(find(c.id)) { mutableListOf() }.add(c)
        }

        val groups = mutableListOf<DuplicateGroup>()
        for (list in byRoot.values) {
            if (list.size < 2) continue
            val key = list.map { it.id }.sorted().joinToString("__")
            if (key in dismissed) continue

            val reasonSet = linkedSetOf<String>()
            for (i in list.indices) {
                for (j in i + 1 until list.size) {
                    val pk = listOf(list[i].id, list[j].id).sorted().joinToString("|")
                    reasons[pk]?.let { reasonSet.addAll(it) }
                }
            }
            val sortedContacts = list.sortedByDescending { c ->
                (if (c.photoUrl.isNotEmpty()) 3 else 0) +
                    (if (c.birthday.isNotEmpty()) 2 else 0) +
                    c.emails.size +
                    c.phones.size +
                    c.addresses.size
            }
            groups.add(
                DuplicateGroup(
                    key = key,
                    reason = reasonSet.joinToString(" · ").ifEmpty { "Possible duplicate" },
                    contacts = sortedContacts,
                ),
            )
        }
        return groups
    }

    fun buildMergedContact(primary: Contact, others: List<Contact>): Contact {
        val all = listOf(primary) + others

        fun <T> dedupeBy(items: List<T>, keySelector: (T) -> String): List<T> {
            val seen = mutableSetOf<String>()
            val out = mutableListOf<T>()
            for (item in items) {
                val key = keySelector(item)
                if (key.isEmpty() || !seen.add(key)) continue
                out.add(item)
            }
            return out
        }

        val uniqueNotes = all.map { it.notes.trim() }.filter { it.isNotEmpty() }.distinct()
        val uniqueLabels = all.flatMap { it.labelIds }.distinct()
        val uniqueAddresses = dedupeBy(all.flatMap { it.addresses }) {
            "${it.street}|${it.city}|${it.postalCode}".lowercase()
        }
        val uniqueAnniversaries = dedupeBy(all.flatMap { it.anniversaries }) {
            "${it.date}|${it.label.lowercase()}"
        }

        return primary.copy(
            firstName = all.firstOrNull { it.firstName.trim().length > 2 }?.firstName ?: primary.firstName,
            lastName = all.firstOrNull { it.lastName.trim().isNotEmpty() }?.lastName ?: primary.lastName,
            phoneticFirstName = all.firstOrNull { it.phoneticFirstName.isNotBlank() }?.phoneticFirstName.orEmpty(),
            phoneticLastName = all.firstOrNull { it.phoneticLastName.isNotBlank() }?.phoneticLastName.orEmpty(),
            nickname = all.firstOrNull { it.nickname.isNotBlank() }?.nickname.orEmpty(),
            organization = all.firstOrNull { it.organization.isNotBlank() }?.organization.orEmpty(),
            department = all.firstOrNull { it.department.isNotBlank() }?.department.orEmpty(),
            jobTitle = all.firstOrNull { it.jobTitle.isNotBlank() }?.jobTitle.orEmpty(),
            photoUrl = all.firstOrNull { it.photoUrl.isNotEmpty() }?.photoUrl.orEmpty(),
            birthday = all.firstOrNull { it.birthday.isNotEmpty() }?.birthday.orEmpty(),
            starred = all.any { it.starred },
            isOtherContact = false,
            phones = dedupeBy(all.flatMap { it.phones }) {
                FormatUtils.normalizePhone(it.value).takeLast(9).ifEmpty { it.value.lowercase() }
            },
            emails = dedupeBy(all.flatMap { it.emails }) { it.value.trim().lowercase() },
            websites = dedupeBy(all.flatMap { it.websites }) { it.value.trim().lowercase() },
            relationships = dedupeBy(all.flatMap { it.relationships }) {
                "${it.label.trim().lowercase()}|${it.value.trim().lowercase()}"
            },
            customFields = dedupeBy(all.flatMap { it.customFields }) {
                "${it.label.trim().lowercase()}|${it.value.trim().lowercase()}"
            },
            addresses = uniqueAddresses,
            anniversaries = uniqueAnniversaries,
            labelIds = uniqueLabels,
            notes = uniqueNotes.joinToString("\n\n"),
        )
    }

    fun findCleanupSuggestions(contacts: List<Contact>): List<CleanupSuggestion> {
        val out = mutableListOf<CleanupSuggestion>()
        for (c in contacts) {
            if (c.trashedAt != null || c.isOtherContact || c.isSelfProfile) continue
            when {
                c.phones.isEmpty() && c.emails.isEmpty() -> out.add(
                    CleanupSuggestion(
                        id = "${c.id}-no-reach",
                        contact = c,
                        issue = "Missing phone & email",
                        recommendation = "Add a phone number or email address so you can reach out.",
                    ),
                )
                c.phones.isEmpty() -> out.add(
                    CleanupSuggestion(
                        id = "${c.id}-no-phone",
                        contact = c,
                        issue = "Missing phone number",
                        recommendation = "Add a mobile number to enable one-swipe call and text.",
                    ),
                )
                c.emails.isEmpty() -> out.add(
                    CleanupSuggestion(
                        id = "${c.id}-no-email",
                        contact = c,
                        issue = "Missing email address",
                        recommendation = "Add an email address for quick messages and invites.",
                    ),
                )
            }
        }
        return out
    }
}
