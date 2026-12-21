package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Contact
import com.example.data.model.Reminder
import com.example.data.model.ReminderRecurrence
import com.example.domain.FormatUtils
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.AccentGreen
import java.time.LocalDate

@Composable
fun RemindersScreen(
    contacts: List<Contact>,
    reminders: List<Reminder>,
    onBack: () -> Unit,
    onOpenContact: (Contact) -> Unit,
    onAddReminder: (String, String, String, ReminderRecurrence) -> Unit,
    onToggleReminder: (Reminder) -> Unit,
    onSnoozeReminder: (Reminder, String) -> Unit,
    onDeleteReminder: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val today = remember { FormatUtils.todayYMD() }
    val contactMap = remember(contacts) { contacts.associateBy { it.id } }

    var showForm by remember { mutableStateOf(false) }
    var selectedContactId by remember(contacts) { mutableStateOf(contacts.firstOrNull()?.id.orEmpty()) }
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(today) }
    var recurrence by remember { mutableStateOf(ReminderRecurrence.NONE) }
    var contactMenuOpen by remember { mutableStateOf(false) }
    var recurrenceMenuOpen by remember { mutableStateOf(false) }

    val overdue = reminders.filter { !it.completed && it.dueDate < today }
    val dueToday = reminders.filter { !it.completed && it.dueDate == today }
    val upcoming = reminders.filter { !it.completed && it.dueDate > today }
    val completed = reminders.filter { it.completed }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Follow-ups", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${overdue.size} overdue · ${dueToday.size} today · ${upcoming.size} upcoming",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = { showForm = !showForm },
                enabled = contacts.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (showForm && contacts.isNotEmpty()) {
                item(key = "new_form") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                placeholder = { Text("Follow-up note (e.g. Call to catch up)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    val chosen = contactMap[selectedContactId] ?: contacts.first()
                                    OutlinedButton(
                                        onClick = { contactMenuOpen = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = FormatUtils.getDisplayName(chosen),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                    DropdownMenu(expanded = contactMenuOpen, onDismissRequest = { contactMenuOpen = false }) {
                                        contacts.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text(FormatUtils.getDisplayName(c)) },
                                                onClick = {
                                                    selectedContactId = c.id
                                                    contactMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val d = runCatching { LocalDate.parse(dueDate) }.getOrDefault(LocalDate.now())
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, day -> dueDate = LocalDate.of(y, m + 1, day).toString() },
                                            d.year,
                                            d.monthValue - 1,
                                            d.dayOfMonth,
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(FormatUtils.formatShortDate(dueDate), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box {
                                    OutlinedButton(
                                        onClick = { recurrenceMenuOpen = true },
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text(recurrence.displayName, style = MaterialTheme.typography.labelMedium)
                                    }
                                    DropdownMenu(expanded = recurrenceMenuOpen, onDismissRequest = { recurrenceMenuOpen = false }) {
                                        ReminderRecurrence.entries.forEach { rec ->
                                            DropdownMenuItem(
                                                text = { Text(rec.displayName) },
                                                onClick = {
                                                    recurrence = rec
                                                    recurrenceMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { showForm = false }) { Text("Cancel") }
                                    Button(
                                        onClick = {
                                            val targetId = selectedContactId.ifEmpty { contacts.first().id }
                                            if (title.isNotBlank()) {
                                                onAddReminder(targetId, title.trim(), dueDate, recurrence)
                                                title = ""
                                                showForm = false
                                            }
                                        },
                                        enabled = title.isNotBlank(),
                                    ) {
                                        Text("Schedule")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (reminders.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("All caught up", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Schedule a reminder to check in with friends, family, or clients right on time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                listOf(
                    Triple("Overdue", overdue, true),
                    Triple("Due today", dueToday, false),
                    Triple("Upcoming", upcoming, false),
                    Triple("Completed", completed, false),
                ).forEach { (label, group, isDanger) ->
                    if (group.isNotEmpty()) {
                        item(key = "hdr_$label") {
                            Text(
                                text = "$label (${group.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = when {
                                    isDanger -> MaterialTheme.colorScheme.error
                                    label == "Due today" -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                        items(group, key = { it.id }) { r ->
                            val c = contactMap[r.contactId]
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(if (r.completed) AccentGreen else Color.Transparent)
                                                .border(2.dp, if (r.completed) AccentGreen else MaterialTheme.colorScheme.outline, CircleShape)
                                                .clickable { onToggleReminder(r) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (r.completed) Icon(Icons.Filled.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        if (c != null) {
                                            ContactAvatar(
                                                contact = c,
                                                size = 34.dp,
                                                modifier = Modifier.clickable { onOpenContact(c) },
                                            )
                                            Spacer(Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = r.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    textDecoration = if (r.completed) TextDecoration.LineThrough else TextDecoration.None,
                                                ),
                                                color = if (r.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(c?.let { FormatUtils.getDisplayName(it) } ?: "Contact")
                                                    append(" · ")
                                                    append(FormatUtils.formatShortDate(r.dueDate))
                                                    if (r.recurrence != ReminderRecurrence.NONE) {
                                                        append(" · Repeats ${r.recurrence.displayName.lowercase()}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteReminder(r.id) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (!r.completed) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 34.dp)) {
                                            val baseDate = if (r.dueDate < today) today else r.dueDate
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = CircleShape,
                                                modifier = Modifier.clickable { onSnoozeReminder(r, FormatUtils.addDaysYMD(baseDate, 1)) },
                                            ) {
                                                Text("+1d", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = CircleShape,
                                                modifier = Modifier.clickable { onSnoozeReminder(r, FormatUtils.addDaysYMD(baseDate, 7)) },
                                            ) {
                                                Text("+1w", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}
