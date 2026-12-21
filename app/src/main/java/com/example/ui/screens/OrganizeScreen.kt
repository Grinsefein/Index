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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RecentActors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SegmentPosition
import com.example.ui.components.segmentedShape
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentGreenLight
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletLight

@Composable
fun OrganizeScreen(
    duplicateCount: Int,
    labelCount: Int,
    sharedLabelCount: Int,
    pendingReminderCount: Int,
    otherContactsCount: Int,
    trashCount: Int,
    contactCount: Int,
    onOpenCallingCard: () -> Unit,
    onOpenOtherContacts: () -> Unit,
    onOpenMerge: () -> Unit,
    onOpenLabels: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text("Organize", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Clean up duplicates, manage shared directories, and back up your contacts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Section 1: Workspace tools
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Workspace tools",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    OrganizeRow(
                        title = "Your info (Calling card)",
                        subtitle = "Share selected details as a .vcf card or text",
                        icon = Icons.Filled.Badge,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        position = SegmentPosition.FIRST,
                        onClick = onOpenCallingCard,
                        testTag = "organize_calling_card_btn",
                    )
                    OrganizeRow(
                        title = "Other contacts",
                        subtitle = if (otherContactsCount > 0) "$otherContactsCount auto-saved address${if (otherContactsCount == 1) "" else "es"} to review" else "None saved from interactions",
                        icon = Icons.Filled.RecentActors,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        badgeCount = otherContactsCount,
                        position = SegmentPosition.MIDDLE,
                        onClick = onOpenOtherContacts,
                        testTag = "organize_other_contacts_btn",
                    )
                    OrganizeRow(
                        title = "Merge & fix",
                        subtitle = if (duplicateCount > 0) "$duplicateCount duplicate group${if (duplicateCount == 1) "" else "s"} ready to review" else "No duplicate contacts found",
                        icon = Icons.Filled.AutoFixHigh,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        badgeCount = duplicateCount,
                        position = SegmentPosition.MIDDLE,
                        onClick = onOpenMerge,
                        testTag = "organize_merge_btn",
                    )
                    OrganizeRow(
                        title = "Labels & shared groups",
                        subtitle = "$labelCount label${if (labelCount == 1) "" else "s"} · $sharedLabelCount shared",
                        icon = Icons.Filled.Label,
                        iconBg = AccentGreenLight,
                        iconTint = AccentGreen,
                        position = SegmentPosition.MIDDLE,
                        onClick = onOpenLabels,
                        testTag = "organize_labels_btn",
                    )
                    OrganizeRow(
                        title = "Follow-ups",
                        subtitle = if (pendingReminderCount > 0) "$pendingReminderCount scheduled check-in${if (pendingReminderCount == 1) "" else "s"}" else "All caught up",
                        icon = Icons.Filled.Notifications,
                        iconBg = AccentAmberLight,
                        iconTint = Color(0xFF4A2E00),
                        badgeCount = pendingReminderCount,
                        position = SegmentPosition.LAST,
                        onClick = onOpenReminders,
                        testTag = "organize_reminders_btn",
                    )
                }
            }
        }

        // Section 2: Device & backups
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This device & backups",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    OrganizeRow(
                        title = "Import from file",
                        subtitle = "Add contacts from a vCard (.vcf) or CSV file",
                        icon = Icons.Filled.Upload,
                        iconBg = AccentVioletLight,
                        iconTint = AccentViolet,
                        position = SegmentPosition.FIRST,
                        onClick = onOpenImport,
                        testTag = "organize_import_btn",
                    )
                    OrganizeRow(
                        title = "Export to file",
                        subtitle = "Save all $contactCount active contacts as .vcf or .csv",
                        icon = Icons.Filled.Download,
                        iconBg = AccentVioletLight,
                        iconTint = AccentViolet,
                        position = SegmentPosition.MIDDLE,
                        onClick = onOpenExport,
                        testTag = "organize_export_btn",
                    )
                    OrganizeRow(
                        title = "Trash",
                        subtitle = if (trashCount > 0) "$trashCount deleted contact${if (trashCount == 1) "" else "s"} waiting to recover" else "Empty",
                        icon = Icons.Filled.DeleteOutline,
                        iconBg = MaterialTheme.colorScheme.errorContainer,
                        iconTint = MaterialTheme.colorScheme.onErrorContainer,
                        position = SegmentPosition.LAST,
                        onClick = onOpenTrash,
                        testTag = "organize_trash_btn",
                    )
                }
            }
        }

        // Section 3: App & settings
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "App & account",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                OrganizeRow(
                    title = "Settings & members",
                    subtitle = "Theme, offline storage, and workspace accounts",
                    icon = Icons.Filled.Settings,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    position = SegmentPosition.SINGLE,
                    onClick = onOpenSettings,
                    testTag = "organize_settings_btn",
                )
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                Icon(Icons.Filled.People, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                Text(
                    text = "Stored privately on this device with Room SQLite",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OrganizeRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    position: SegmentPosition,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    testTag: String = "",
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = segmentedShape(position),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badgeCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
