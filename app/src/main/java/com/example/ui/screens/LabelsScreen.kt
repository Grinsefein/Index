package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.WorkspaceMember
import com.example.domain.FormatUtils
import com.example.ui.components.AvatarView
import com.example.ui.theme.LabelPalette
import com.example.ui.theme.parseHexColor
import com.example.ui.util.ActionIntents

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelsScreen(
    currentUser: WorkspaceMember?,
    members: List<WorkspaceMember>,
    labels: List<ContactLabel>,
    contacts: List<Contact>,
    onBack: () -> Unit,
    onCreateLabel: (String, String, Boolean, List<String>) -> Unit,
    onUpdateLabel: (ContactLabel) -> Unit,
    onDeleteLabel: (String) -> Unit,
    onOpenLabelContacts: (String) -> Unit,
    onNotify: (String) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val ownerId = currentUser?.id.orEmpty()
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(LabelPalette.first()) }
    var isShared by remember { mutableStateOf(true) }
    var selectedMembers by remember(ownerId) { mutableStateOf(setOf(ownerId).filter { it.isNotEmpty() }.toSet()) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Labels & shared groups", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Keep personal lists private or share directories with workspace members.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Create label card
            item(key = "create_label") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Create new label", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = { Text("e.g. Household, Engineering") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    if (name.isNotBlank()) {
                                        onCreateLabel(
                                            name.trim(),
                                            color,
                                            isShared,
                                            if (isShared) selectedMembers.toList() else listOf(ownerId),
                                        )
                                        name = ""
                                    }
                                },
                                enabled = name.isNotBlank(),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabelPalette.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex))
                                        .then(if (color == hex) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                        .clickable { color = hex },
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { isShared = !isShared },
                        ) {
                            Checkbox(checked = isShared, onCheckedChange = { isShared = it })
                            Text("Share with workspace members", style = MaterialTheme.typography.bodyMedium)
                        }

                        if (isShared && members.size > 1) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                members.forEach { m ->
                                    val active = m.id in selectedMembers || m.id == ownerId
                                    Surface(
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                        shape = CircleShape,
                                        modifier = Modifier.clickable(enabled = m.id != ownerId) {
                                            selectedMembers = if (m.id in selectedMembers) selectedMembers - m.id else selectedMembers + m.id
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AvatarView(m.name, FormatUtils.initialsFromName(m.name), m.avatarColor, size = 22.dp)
                                            Text(
                                                text = if (m.id == ownerId) "${m.name} (you)" else m.name,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Existing labels
            items(labels, key = { it.id }) { label ->
                val labelContacts = contacts.filter { label.id in it.labelIds }
                val count = labelContacts.size
                val groupEmails = labelContacts.flatMap { c -> c.emails.take(1).map { it.value } }.distinct()
                val groupPhones = labelContacts.flatMap { c -> c.phones.take(1).map { it.value } }.distinct()
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenLabelContacts(label.id) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(label.color)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(label.name, style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            if (label.isShared) Icons.Filled.People else Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "$count contact${if (count == 1) "" else "s"} · ${if (label.isShared) "Shared (${label.memberIds.size})" else "Private"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (groupEmails.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            if (!ActionIntents.emailGroup(context, groupEmails, label.name)) {
                                                onNotify("Email app unavailable on this device.")
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Filled.Email, contentDescription = "Email ${label.name}", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (groupPhones.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            if (!ActionIntents.smsGroup(context, groupPhones)) {
                                                onNotify("Messaging app unavailable on this device.")
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Outlined.Message, contentDescription = "Message ${label.name}", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(onClick = { onDeleteLabel(label.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete label", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onUpdateLabel(label.copy(isShared = !label.isShared)) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(if (label.isShared) "Make private" else "Share with workspace", style = MaterialTheme.typography.labelSmall)
                            }
                            if (count > 0) {
                                OutlinedButton(
                                    onClick = { onOpenLabelContacts(label.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text("View contacts", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        if (label.isShared && members.size > 1) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                members.forEach { m ->
                                    val hasAccess = m.id in label.memberIds
                                    val isOwner = m.id == label.ownerId
                                    Surface(
                                        color = if (hasAccess) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                        shape = CircleShape,
                                        modifier = Modifier.clickable(enabled = !isOwner) {
                                            val next = if (hasAccess) label.memberIds - m.id else label.memberIds + m.id
                                            onUpdateLabel(label.copy(memberIds = next.distinct(), isShared = true))
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AvatarView(m.name, FormatUtils.initialsFromName(m.name), m.avatarColor, size = 20.dp)
                                            Text(m.name, style = MaterialTheme.typography.labelSmall)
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
