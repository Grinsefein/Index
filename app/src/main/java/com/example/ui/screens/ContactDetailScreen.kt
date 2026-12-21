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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.Interaction
import com.example.data.model.InteractionType
import com.example.data.model.Reminder
import com.example.data.model.ReminderRecurrence
import com.example.domain.FormatUtils
import com.example.domain.VCardCsvCodec
import com.example.ui.components.AvatarShape
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.AccentGreen
import com.example.ui.util.ActionIntents
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactDetailScreen(
    contact: Contact,
    labels: List<ContactLabel>,
    interactions: List<Interaction>,
    reminders: List<Reminder>,
    isSplitPane: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleStar: () -> Unit,
    onToggleLabel: (String) -> Unit = {},
    onTrash: () -> Unit,
    onAddInteraction: (InteractionType, String) -> Unit,
    onDeleteInteraction: (String) -> Unit,
    onAddReminder: (String, String, ReminderRecurrence) -> Unit,
    onToggleReminder: (Reminder) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isSplitPane) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var confirmTrash by remember { mutableStateOf(false) }
    var showAvatarZoom by remember { mutableStateOf(false) }
    var showLabelPicker by remember { mutableStateOf(false) }
    var lastCopiedKey by remember { mutableStateOf<String?>(null) }
    var interactionType by remember { mutableStateOf(InteractionType.CALL) }
    var interactionSummary by remember { mutableStateOf("") }
    var showReminderForm by remember { mutableStateOf(false) }
    var reminderTitle by remember { mutableStateOf("") }
    var reminderDate by remember { mutableStateOf(FormatUtils.todayYMD()) }
    var reminderRecurrence by remember { mutableStateOf(ReminderRecurrence.NONE) }
    var showRecurrenceMenu by remember { mutableStateOf(false) }

    LaunchedEffect(lastCopiedKey) {
        if (lastCopiedKey != null) {
            delay(1500)
            lastCopiedKey = null
        }
    }

    fun copyValue(key: String, label: String, value: String) {
        clipboardManager.setText(AnnotatedString(value))
        lastCopiedKey = key
        onNotify("$label copied to clipboard.")
    }

    val primaryPhone = contact.phones.firstOrNull()?.value.orEmpty()
    val primaryEmail = contact.emails.firstOrNull()?.value.orEmpty()
    val contactLabels = remember(labels, contact.labelIds) {
        labels.filter { it.id in contact.labelIds }
    }
    val birthdayDays = remember(contact.birthday) {
        if (contact.birthday.isNotBlank()) FormatUtils.daysUntilNextOccurrence(contact.birthday) else null
    }
    val turningAge = remember(contact.birthday) {
        if (contact.birthday.isNotBlank()) FormatUtils.turningAge(contact.birthday) else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // Sticky Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isSplitPane) "Close contact panel" else "Back to contacts",
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("detail_edit_button"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit contact")
                }
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.testTag("detail_star_button"),
                ) {
                    Icon(
                        imageVector = if (contact.starred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (contact.starred) "Remove from favorites" else "Add to favorites",
                        tint = if (contact.starred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        val slug = FormatUtils.getDisplayName(contact)
                            .lowercase()
                            .replace(Regex("[^a-z0-9]+"), "-")
                            .trim('-')
                            .ifEmpty { "contact" }
                        val ok = ActionIntents.shareTextFile(
                            context,
                            "$slug.vcf",
                            VCardCsvCodec.exportContactsToVCard(listOf(contact), labels.associateBy { it.id }),
                            "text/vcard",
                        )
                        if (!ok) onNotify("Could not open share sheet.")
                    },
                    modifier = Modifier.testTag("detail_export_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "Export vCard")
                }
                IconButton(
                    onClick = { confirmTrash = true },
                    modifier = Modifier.testTag("detail_trash_button"),
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Move to trash",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Scrollable body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (confirmTrash) {
                item(key = "confirm_trash") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Move ${FormatUtils.getDisplayName(contact)} to Trash?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { confirmTrash = false }) {
                                    Text("Cancel", color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                                Button(
                                    onClick = {
                                        confirmTrash = false
                                        onTrash()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                ) {
                                    Text("Trash")
                                }
                            }
                        }
                    }
                }
            }

            // Centered Expressive Hero
            item(key = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ContactAvatar(
                        contact = contact,
                        size = 128.dp,
                        avatarShape = AvatarShape.SQUIRCLE,
                        modifier = Modifier
                            .clip(RoundedCornerShape(40.dp))
                            .clickable { showAvatarZoom = true }
                            .testTag("detail_hero_avatar"),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = FormatUtils.getDisplayName(contact),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    val phonetic = listOf(contact.phoneticFirstName, contact.phoneticLastName)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    if (phonetic.isNotEmpty()) {
                        Text(
                            text = phonetic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    val roleOrg = listOf(contact.jobTitle, contact.department, contact.organization)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (roleOrg.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = roleOrg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (contact.nickname.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "“${contact.nickname}”",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        contactLabels.forEach { label ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = CircleShape,
                                modifier = Modifier.clickable { showLabelPicker = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (label.isShared) {
                                        Icon(
                                            Icons.Filled.People,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = label.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (labels.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clickable { showLabelPicker = true }
                                    .testTag("detail_manage_labels_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = "Add or remove labels",
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Labels",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5-Tile Expressive Action Bar
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickActionTile(
                        label = "Call",
                        icon = Icons.Filled.Call,
                        enabled = primaryPhone.isNotEmpty(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = {
                            if (!ActionIntents.dial(context, primaryPhone)) {
                                onNotify("Dialer unavailable on this device.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("action_call"),
                    )
                    QuickActionTile(
                        label = "Text",
                        icon = Icons.Outlined.Message,
                        enabled = primaryPhone.isNotEmpty(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = {
                            if (!ActionIntents.sms(context, primaryPhone)) {
                                onNotify("Messaging app unavailable on this device.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("action_text"),
                    )
                    QuickActionTile(
                        label = "Email",
                        icon = Icons.Filled.Email,
                        enabled = primaryEmail.isNotEmpty(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = {
                            if (!ActionIntents.email(context, primaryEmail)) {
                                onNotify("Email app unavailable on this device.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("action_email"),
                    )
                    QuickActionTile(
                        label = "Video",
                        icon = Icons.Filled.Videocam,
                        enabled = primaryPhone.isNotEmpty(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = {
                            if (!ActionIntents.videoCall(context, primaryPhone)) {
                                onNotify("Video dialer unavailable on this device.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("action_video"),
                    )
                    QuickActionTile(
                        label = "Remind",
                        icon = Icons.Filled.Notifications,
                        enabled = true,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { showReminderForm = !showReminderForm },
                        modifier = Modifier.weight(1f).testTag("action_remind"),
                    )
                }
            }

            // Contact Info Card
            item(key = "contact_info") {
                TonalDetailCard(title = "Contact info") {
                    if (contact.phones.isEmpty() && contact.emails.isEmpty() && contact.addresses.isEmpty() && contact.websites.isEmpty()) {
                        Text(
                            text = "No phone, email, or address added yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    contact.phones.forEach { phone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { ActionIntents.dial(context, phone.value) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(phone.value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text(phone.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { copyValue("phone_${phone.id}", "Phone", phone.value) }) {
                                CopyCheckIcon(isCopied = lastCopiedKey == "phone_${phone.id}", label = "Copy phone number")
                            }
                            IconButton(onClick = { ActionIntents.sms(context, phone.value) }) {
                                Icon(
                                    Icons.Outlined.Message,
                                    contentDescription = "Send message",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    contact.emails.forEach { email ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { ActionIntents.email(context, email.value) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(email.value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text(email.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { copyValue("email_${email.id}", "Email", email.value) }) {
                                CopyCheckIcon(isCopied = lastCopiedKey == "email_${email.id}", label = "Copy email address")
                            }
                        }
                    }
                    contact.addresses.forEach { addr ->
                        val formatted = listOf(addr.street, addr.city, addr.region, addr.postalCode, addr.country)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (!ActionIntents.openMap(context, formatted)) {
                                        onNotify("Maps app unavailable on this device.")
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(formatted, style = MaterialTheme.typography.bodyMedium)
                                Text("${addr.label} · Tap for map", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { copyValue("addr_${addr.id}", "Address", formatted) }) {
                                CopyCheckIcon(isCopied = lastCopiedKey == "addr_${addr.id}", label = "Copy address")
                            }
                        }
                    }
                    contact.websites.forEach { web ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { ActionIntents.openUrl(context, web.value) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(web.value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                Text(web.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // About (Significant Dates, Relationships, Custom Fields & Notes)
            if (contact.birthday.isNotBlank() || contact.anniversaries.isNotEmpty() ||
                contact.relationships.isNotEmpty() || contact.customFields.isNotEmpty() || contact.notes.isNotBlank()
            ) {
                item(key = "about_section") {
                    TonalDetailCard(title = "About ${contact.firstName.ifBlank { "this contact" }}") {
                        if (contact.birthday.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    Icons.Filled.Cake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = FormatUtils.formatShortDate(contact.birthday),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    )
                                    val meta = buildList {
                                        add("Birthday")
                                        when {
                                            birthdayDays == 0 -> add("Today!")
                                            birthdayDays != null -> add("In $birthdayDays days")
                                        }
                                        if (turningAge != null && birthdayDays != null) {
                                            add("Turning $turningAge")
                                        }
                                    }.joinToString(" · ")
                                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        contact.anniversaries.forEach { ann ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = AccentGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = FormatUtils.formatShortDate(ann.date),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    )
                                    Text(ann.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        contact.relationships.forEach { rel ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.People,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(rel.value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    Text(rel.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (contact.customFields.isNotEmpty()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                            contact.customFields.forEach { cf ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Outlined.Badge,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(cf.value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                        Text(cf.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (contact.notes.isNotBlank()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    Icons.Outlined.StickyNote2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = contact.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Follow-up Reminders
            item(key = "reminders_section") {
                TonalDetailCard(
                    title = "Follow-up reminders",
                    trailingAction = {
                        TextButton(onClick = { showReminderForm = !showReminderForm }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    },
                ) {
                    if (showReminderForm) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = reminderTitle,
                                onValueChange = { reminderTitle = it },
                                placeholder = { Text("e.g. Check in about Q1 proposal") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("detail_reminder_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val parsed = runCatching { LocalDate.parse(reminderDate) }.getOrDefault(LocalDate.now())
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d ->
                                                reminderDate = LocalDate.of(y, m + 1, d).toString()
                                            },
                                            parsed.year,
                                            parsed.monthValue - 1,
                                            parsed.dayOfMonth,
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(FormatUtils.formatShortDate(reminderDate), style = MaterialTheme.typography.labelMedium)
                                }
                                Box {
                                    OutlinedButton(
                                        onClick = { showRecurrenceMenu = true },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(reminderRecurrence.displayName, style = MaterialTheme.typography.labelMedium)
                                    }
                                    DropdownMenu(
                                        expanded = showRecurrenceMenu,
                                        onDismissRequest = { showRecurrenceMenu = false },
                                    ) {
                                        ReminderRecurrence.entries.forEach { rec ->
                                            DropdownMenuItem(
                                                text = { Text(rec.displayName) },
                                                onClick = {
                                                    reminderRecurrence = rec
                                                    showRecurrenceMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        if (reminderTitle.isNotBlank()) {
                                            onAddReminder(reminderTitle.trim(), reminderDate, reminderRecurrence)
                                            reminderTitle = ""
                                            showReminderForm = false
                                        }
                                    },
                                    enabled = reminderTitle.isNotBlank(),
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                    }

                    if (reminders.isEmpty() && !showReminderForm) {
                        Text(
                            text = "No follow-ups scheduled for ${contact.firstName.ifBlank { "this contact" }}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        reminders.forEach { rem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleReminder(rem) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (rem.completed) AccentGreen else Color.Transparent)
                                        .border(
                                            width = 2.dp,
                                            color = if (rem.completed) AccentGreen else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (rem.completed) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Completed",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rem.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (rem.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (rem.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = buildString {
                                            append(FormatUtils.formatShortDate(rem.dueDate))
                                            if (rem.recurrence != ReminderRecurrence.NONE) {
                                                append(" · ")
                                                append(rem.recurrence.displayName)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interaction Timeline
            item(key = "interaction_section") {
                TonalDetailCard(title = "Interaction timeline") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(InteractionType.entries) { type ->
                            val selected = type == interactionType
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                shape = CircleShape,
                                modifier = Modifier.clickable { interactionType = type },
                            ) {
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = interactionSummary,
                        onValueChange = { interactionSummary = it },
                        placeholder = { Text("Log a ${interactionType.displayName.lowercase()} note…") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("detail_interaction_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(
                            onClick = {
                                if (interactionSummary.isNotBlank()) {
                                    onAddInteraction(interactionType, interactionSummary.trim())
                                    interactionSummary = ""
                                }
                            },
                            enabled = interactionSummary.isNotBlank(),
                            modifier = Modifier.testTag("log_activity_btn"),
                        ) {
                            Text("Log activity")
                        }
                    }

                    if (interactions.isEmpty()) {
                        Text(
                            text = "No interactions logged yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        interactions.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.type.displayName} · ${item.authorName} · ${FormatUtils.formatRelativeTimestamp(item.occurredAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = item.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                IconButton(onClick = { onDeleteInteraction(item.id) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete interaction",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (contact.etag.isNotBlank()) {
                item(key = "revision_meta") {
                    Text(
                        text = "Rev ${contact.etag} · Updated ${FormatUtils.formatRelativeTimestamp(contact.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (showAvatarZoom) {
        Dialog(onDismissRequest = { showAvatarZoom = false }) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(32.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ContactAvatar(
                        contact = contact,
                        size = 240.dp,
                        avatarShape = AvatarShape.SQUIRCLE,
                    )
                    Text(
                        text = FormatUtils.getDisplayName(contact),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(onClick = { showAvatarZoom = false }) {
                        Text("Close")
                    }
                }
            }
        }
    }

    if (showLabelPicker) {
        AlertDialog(
            onDismissRequest = { showLabelPicker = false },
            title = { Text("Manage labels") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    labels.forEach { label ->
                        val assigned = label.id in contact.labelIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleLabel(label.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = assigned,
                                onCheckedChange = { onToggleLabel(label.id) },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (label.isShared) "${label.name} (Shared)" else label.name,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLabelPicker = false }) {
                    Text("Done")
                }
            },
        )
    }
}

@Composable
private fun CopyCheckIcon(isCopied: Boolean, label: String) {
    AnimatedContent(
        targetState = isCopied,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.7f)) togetherWith fadeOut() },
        label = "copy_check",
    ) { copied ->
        Icon(
            imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
            contentDescription = if (copied) "Copied" else label,
            tint = if (copied) AccentGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TonalDetailCard(
    title: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                trailingAction?.invoke()
            }
            content()
        }
    }
}
