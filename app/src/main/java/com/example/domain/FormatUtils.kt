package com.example.domain

import com.example.data.model.Contact
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class ParsedMilestoneDate(
    val year: Int?,
    val month: Int,
    val day: Int,
)

object FormatUtils {
    private val shortWithYear = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val shortNoYear = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val fullDateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val partialDateRegex = Regex("^--(\\d{2})-(\\d{2})$")

    fun getDisplayName(c: Contact): String {
        val full = "${c.firstName.trim()} ${c.lastName.trim()}".trim()
        if (full.isNotEmpty()) return full
        if (c.nickname.isNotBlank()) return c.nickname.trim()
        if (c.organization.isNotBlank()) return c.organization.trim()
        c.emails.firstOrNull()?.value?.takeIf { it.isNotBlank() }?.let { return it }
        c.phones.firstOrNull()?.value?.takeIf { it.isNotBlank() }?.let { return it }
        return "Unnamed contact"
    }

    fun getInitials(c: Contact): String {
        val first = c.firstName.trim().firstOrNull()?.toString().orEmpty()
        val last = c.lastName.trim().firstOrNull()?.toString().orEmpty()
        if (first.isNotEmpty() || last.isNotEmpty()) return (first + last).uppercase(Locale.getDefault())
        val org = c.organization.trim().firstOrNull()?.toString().orEmpty()
        if (org.isNotEmpty()) return org.uppercase(Locale.getDefault())
        return "?"
    }

    fun initialsFromName(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return parts.take(2).joinToString("") { it.first().toString() }.uppercase(Locale.getDefault()).ifEmpty { "?" }
    }

    fun normalizePhone(value: String): String = value.filter { it.isDigit() }

    fun todayYMD(): String = LocalDate.now().toString()

    fun addDaysYMD(ymd: String, days: Long): String = runCatching {
        LocalDate.parse(ymd).plusDays(days).toString()
    }.getOrDefault(LocalDate.now().plusDays(days).toString())

    fun advanceByRecurrence(ymd: String, monthsToAdd: Long): String = runCatching {
        LocalDate.parse(ymd).plusMonths(monthsToAdd).toString()
    }.getOrDefault(todayYMD())

    fun parseMilestoneDate(raw: String): ParsedMilestoneDate? {
        if (raw.isBlank()) return null
        fullDateRegex.matchEntire(raw.trim())?.let { match ->
            val y = match.groupValues[1].toIntOrNull()
            val m = match.groupValues[2].toIntOrNull() ?: return null
            val d = match.groupValues[3].toIntOrNull() ?: return null
            if (m in 1..12 && d in 1..31) return ParsedMilestoneDate(y, m, d)
        }
        partialDateRegex.matchEntire(raw.trim())?.let { match ->
            val m = match.groupValues[1].toIntOrNull() ?: return null
            val d = match.groupValues[2].toIntOrNull() ?: return null
            if (m in 1..12 && d in 1..31) return ParsedMilestoneDate(null, m, d)
        }
        return null
    }

    fun formatShortDate(raw: String): String {
        val parsed = parseMilestoneDate(raw) ?: return raw
        return runCatching {
            if (parsed.year != null) {
                LocalDate.of(parsed.year, parsed.month, parsed.day).format(shortWithYear)
            } else {
                LocalDate.of(2000, parsed.month, parsed.day).format(shortNoYear)
            }
        }.getOrDefault(raw)
    }

    fun daysUntilNextOccurrence(raw: String, today: LocalDate = LocalDate.now()): Int? {
        val parsed = parseMilestoneDate(raw) ?: return null
        return runCatching {
            val md = MonthDay.of(parsed.month, parsed.day)
            var next = safeDateForYear(md, today.year)
            if (next.isBefore(today)) {
                next = safeDateForYear(md, today.year + 1)
            }
            ChronoUnit.DAYS.between(today, next).toInt()
        }.getOrNull()
    }

    private fun safeDateForYear(md: MonthDay, year: Int): LocalDate =
        if (md.monthValue == 2 && md.dayOfMonth == 29 && !LocalDate.of(year, 1, 1).isLeapYear) {
            LocalDate.of(year, 2, 28)
        } else {
            md.atYear(year)
        }

    fun turningAge(raw: String, targetYear: Int = LocalDate.now().year): Int? {
        val parsed = parseMilestoneDate(raw) ?: return null
        val y = parsed.year ?: return null
        val diff = targetYear - y
        return if (diff in 1..129) diff else null
    }

    fun formatRelativeTimestamp(iso: String): String {
        val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return ""
        val now = Instant.now()
        val duration = Duration.between(instant, now)
        val minutes = duration.toMinutes()
        if (minutes < 1) return "Just now"
        if (minutes < 60) return "${minutes}m ago"
        val hours = duration.toHours()
        if (hours < 24) return "${hours}h ago"
        val days = duration.toDays()
        if (days < 7) return "${days}d ago"
        val date = instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        return date.format(shortWithYear)
    }

    const val TRASH_RETENTION_DAYS = 30

    fun daysRemainingInTrash(trashedAtIso: String): Int {
        val instant = runCatching { Instant.parse(trashedAtIso) }.getOrNull() ?: return TRASH_RETENTION_DAYS
        val elapsedDays = Duration.between(instant, Instant.now()).toDays().coerceAtLeast(0)
        return (TRASH_RETENTION_DAYS - elapsedDays.toInt()).coerceIn(0, TRASH_RETENTION_DAYS)
    }
}
