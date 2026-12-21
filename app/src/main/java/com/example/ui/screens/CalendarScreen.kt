package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Contact
import com.example.data.model.Reminder
import com.example.domain.FormatUtils
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentGreen
import com.example.ui.util.ActionIntents
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private enum class CalendarEventKind { BIRTHDAY, ANNIVERSARY, REMINDER }

private data class CalendarEventItem(
    val id: String,
    val date: LocalDate?,
    val dateLabel: String,
    val kind: CalendarEventKind,
    val title: String,
    val subtitle: String,
    val contact: Contact,
    val daysAway: Int = 0,
)

private val WEEKDAYS = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun CalendarScreen(
    contacts: List<Contact>,
    reminders: List<Reminder>,
    onOpenContact: (Contact) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var viewMode by remember { mutableStateOf("month") } // "month" | "agenda"
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val contactMap = remember(contacts) { contacts.associateBy { it.id } }

    val monthEvents = remember(contacts, reminders, currentMonth) {
        val list = mutableListOf<CalendarEventItem>()
        for (c in contacts) {
            if (c.birthday.isNotBlank()) {
                val parsed = FormatUtils.parseMilestoneDate(c.birthday)
                if (parsed != null && parsed.month == currentMonth.monthValue) {
                    val safeDay = parsed.day.coerceAtMost(currentMonth.lengthOfMonth())
                    val date = currentMonth.atDay(safeDay)
                    val age = FormatUtils.turningAge(c.birthday, currentMonth.year)
                    list.add(
                        CalendarEventItem(
                            id = "bday-${c.id}-${currentMonth.year}",
                            date = date,
                            dateLabel = FormatUtils.formatShortDate(date.toString()),
                            kind = CalendarEventKind.BIRTHDAY,
                            title = "${FormatUtils.getDisplayName(c)}'s birthday",
                            subtitle = if (age != null) "Turning $age" else "Birthday",
                            contact = c,
                        ),
                    )
                }
            }
            for (ann in c.anniversaries) {
                val parsed = FormatUtils.parseMilestoneDate(ann.date)
                if (parsed != null && parsed.month == currentMonth.monthValue) {
                    val safeDay = parsed.day.coerceAtMost(currentMonth.lengthOfMonth())
                    val date = currentMonth.atDay(safeDay)
                    val yrs = FormatUtils.turningAge(ann.date, currentMonth.year)
                    list.add(
                        CalendarEventItem(
                            id = "ann-${ann.id}-${currentMonth.year}",
                            date = date,
                            dateLabel = FormatUtils.formatShortDate(date.toString()),
                            kind = CalendarEventKind.ANNIVERSARY,
                            title = "${FormatUtils.getDisplayName(c)} · ${ann.label}",
                            subtitle = if (yrs != null) "$yrs year${if (yrs == 1) "" else "s"}" else ann.label,
                            contact = c,
                        ),
                    )
                }
            }
        }
        for (r in reminders) {
            if (r.completed) continue
            val c = contactMap[r.contactId] ?: continue
            val d = runCatching { LocalDate.parse(r.dueDate) }.getOrNull() ?: continue
            if (YearMonth.from(d) == currentMonth) {
                list.add(
                    CalendarEventItem(
                        id = "rem-${r.id}",
                        date = d,
                        dateLabel = FormatUtils.formatShortDate(r.dueDate),
                        kind = CalendarEventKind.REMINDER,
                        title = r.title,
                        subtitle = "Follow-up · ${FormatUtils.getDisplayName(c)}",
                        contact = c,
                    ),
                )
            }
        }
        list.sortedBy { it.date }
    }

    val upcomingAgenda = remember(contacts, reminders, today) {
        val list = mutableListOf<CalendarEventItem>()
        for (c in contacts) {
            if (c.birthday.isNotBlank()) {
                val d = FormatUtils.daysUntilNextOccurrence(c.birthday, today)
                if (d != null && d <= 90) {
                    list.add(
                        CalendarEventItem(
                            id = "ag-bday-${c.id}",
                            date = today.plusDays(d.toLong()),
                            dateLabel = FormatUtils.formatShortDate(c.birthday),
                            kind = CalendarEventKind.BIRTHDAY,
                            title = "${FormatUtils.getDisplayName(c)}'s birthday",
                            subtitle = when (d) { 0 -> "Today"; 1 -> "Tomorrow"; else -> "In $d days" },
                            contact = c,
                            daysAway = d,
                        ),
                    )
                }
            }
            for (ann in c.anniversaries) {
                val d = FormatUtils.daysUntilNextOccurrence(ann.date, today)
                if (d != null && d <= 90) {
                    list.add(
                        CalendarEventItem(
                            id = "ag-ann-${ann.id}",
                            date = today.plusDays(d.toLong()),
                            dateLabel = FormatUtils.formatShortDate(ann.date),
                            kind = CalendarEventKind.ANNIVERSARY,
                            title = "${FormatUtils.getDisplayName(c)} · ${ann.label}",
                            subtitle = when (d) { 0 -> "Today"; 1 -> "Tomorrow"; else -> "In $d days" },
                            contact = c,
                            daysAway = d,
                        ),
                    )
                }
            }
        }
        for (r in reminders) {
            if (r.completed) continue
            val c = contactMap[r.contactId] ?: continue
            val due = runCatching { LocalDate.parse(r.dueDate) }.getOrNull() ?: continue
            val diff = ChronoUnit.DAYS.between(today, due).toInt()
            if (diff in -7..90) {
                list.add(
                    CalendarEventItem(
                        id = "ag-rem-${r.id}",
                        date = due,
                        dateLabel = FormatUtils.formatShortDate(r.dueDate),
                        kind = CalendarEventKind.REMINDER,
                        title = r.title,
                        subtitle = when {
                            diff < 0 -> "Overdue · ${FormatUtils.getDisplayName(c)}"
                            diff == 0 -> "Today · ${FormatUtils.getDisplayName(c)}"
                            else -> "In $diff days · ${FormatUtils.getDisplayName(c)}"
                        },
                        contact = c,
                        daysAway = diff,
                    ),
                )
            }
        }
        list.sortedBy { it.daysAway }
    }

    val monthLabel = remember(currentMonth) {
        currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }

    val firstOfMonth = currentMonth.atDay(1)
    val startOffset = (firstOfMonth.dayOfWeek.value - 1) // Monday = 0
    val cells = remember(currentMonth) {
        List(42) { idx -> firstOfMonth.plusDays((idx - startOffset).toLong()) }
    }
    val selectedEvents = remember(monthEvents, selectedDate) {
        monthEvents.filter { it.date == selectedDate }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            currentMonth = YearMonth.from(today)
                            selectedDate = today
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = CircleShape,
                    ) {
                        Text("Today", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = { currentMonth = currentMonth.minusMonths(1) },
                        modifier = Modifier.testTag("calendar_prev_month"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    IconButton(
                        onClick = { currentMonth = currentMonth.plusMonths(1) },
                        modifier = Modifier.testTag("calendar_next_month"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            // Segmented Month / Upcoming toggle
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("month" to "Month", "agenda" to "Upcoming (90d)").forEach { (key, label) ->
                        val active = viewMode == key
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shape = CircleShape,
                            shadowElevation = if (active) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewMode = key }
                                .testTag("calendar_tab_$key"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        if (viewMode == "month") {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "grid") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                WEEKDAYS.forEach { wd ->
                                    Text(
                                        text = wd,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                                    )
                                }
                            }
                            cells.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    week.forEach { date ->
                                        val inMonth = YearMonth.from(date) == currentMonth
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val dayEvents = monthEvents.filter { it.date == date }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                    else Color.Transparent,
                                                )
                                                .clickable {
                                                    selectedDate = date
                                                    if (!inMonth) currentMonth = YearMonth.from(date)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = date.dayOfMonth.toString(),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        ),
                                                        color = when {
                                                            isToday -> MaterialTheme.colorScheme.onPrimary
                                                            !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        },
                                                    )
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    dayEvents.take(3).forEach { ev ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    when (ev.kind) {
                                                                        CalendarEventKind.BIRTHDAY -> MaterialTheme.colorScheme.primary
                                                                        CalendarEventKind.ANNIVERSARY -> AccentGreen
                                                                        CalendarEventKind.REMINDER -> AccentAmber
                                                                    },
                                                                ),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Day header
                item(key = "selected_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = FormatUtils.formatShortDate(selectedDate.toString()),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${selectedEvents.size} event${if (selectedEvents.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (selectedEvents.isEmpty()) {
                    item(key = "no_events") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No birthdays, anniversaries, or follow-ups on this date.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(selectedEvents, key = { it.id }) { ev ->
                        CalendarEventCard(
                            event = ev,
                            onOpen = { onOpenContact(ev.contact) },
                            onText = {
                                val phone = ev.contact.phones.firstOrNull()?.value ?: return@CalendarEventCard
                                val msg = if (ev.kind == CalendarEventKind.BIRTHDAY) "Happy birthday, ${ev.contact.firstName}!" else null
                                if (!ActionIntents.sms(context, phone, msg)) onNotify("Messaging app unavailable.")
                            },
                            onEmail = {
                                val email = ev.contact.emails.firstOrNull()?.value ?: return@CalendarEventCard
                                val subj = if (ev.kind == CalendarEventKind.BIRTHDAY) "Happy birthday, ${ev.contact.firstName}!" else null
                                if (!ActionIntents.email(context, email, subj)) onNotify("Email app unavailable.")
                            },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (upcomingAgenda.isEmpty()) {
                    item {
                        Text(
                            text = "No birthdays, anniversaries, or follow-ups in the next 90 days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        )
                    }
                } else {
                    items(upcomingAgenda, key = { it.id }) { ev ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenContact(ev.contact) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ContactAvatar(contact = ev.contact, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${ev.dateLabel} · ${ev.subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                EventKindIcon(ev.kind)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarEventCard(
    event: CalendarEventItem,
    onOpen: () -> Unit,
    onText: () -> Unit,
    onEmail: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
            ) {
                ContactAvatar(contact = event.contact, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleSmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        EventKindIcon(event.kind, size = 14)
                        Text(event.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (event.contact.phones.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onText,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (event.kind == CalendarEventKind.BIRTHDAY) "Send wish" else "Text", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (event.contact.emails.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onEmail,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Email", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventKindIcon(kind: CalendarEventKind, size: Int = 18) {
    when (kind) {
        CalendarEventKind.BIRTHDAY -> Icon(
            Icons.Filled.Cake,
            contentDescription = "Birthday",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(size.dp),
        )
        CalendarEventKind.ANNIVERSARY -> Icon(
            Icons.Filled.Favorite,
            contentDescription = "Anniversary",
            tint = AccentGreen,
            modifier = Modifier.size(size.dp),
        )
        CalendarEventKind.REMINDER -> Icon(
            Icons.Filled.Notifications,
            contentDescription = "Follow-up",
            tint = AccentAmber,
            modifier = Modifier.size(size.dp),
        )
    }
}
