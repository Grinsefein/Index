package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.SortKey
import com.example.domain.FormatUtils
import com.example.domain.VCardCsvCodec
import com.example.ui.components.AvatarShape
import com.example.ui.components.ContactAvatar
import com.example.ui.components.SegmentPosition
import com.example.ui.components.SwipeContactRow
import com.example.ui.theme.MotionTokens
import com.example.ui.util.ActionIntents
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContactDirectoryScreen(
    title: String,
    contacts: List<Contact>,
    labels: List<ContactLabel>,
    searchQuery: String,
    sortKey: SortKey,
    activeLabel: ContactLabel?,
    selectedContactId: String?,
    showHighlights: Boolean,
    compactDensity: Boolean = false,
    isSyncing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSortChange: (SortKey) -> Unit,
    onClearLabelFilter: () -> Unit,
    onOpenContact: (Contact) -> Unit,
    onCreateContact: () -> Unit,
    onToggleStar: (Contact) -> Unit,
    onBulkAction: (List<String>, String, String?) -> Unit,
    onOpenImport: () -> Unit,
    onOpenCalendar: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showLabelMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }

    val sorted by remember(contacts, sortKey) {
        derivedStateOf {
            when (sortKey) {
                SortKey.UPDATED_AT -> contacts.sortedByDescending { it.updatedAt }
                SortKey.LAST_NAME -> contacts.sortedBy { "${it.lastName} ${it.firstName}".trim().lowercase() }
                SortKey.FIRST_NAME -> contacts.sortedBy { FormatUtils.getDisplayName(it).lowercase() }
            }
        }
    }

    val grouped by remember(sorted, sortKey) {
        derivedStateOf {
            if (sortKey == SortKey.UPDATED_AT) {
                if (sorted.isEmpty()) emptyList() else listOf("Recent" to sorted)
            } else {
                sorted.groupBy { c ->
                    val basis = if (sortKey == SortKey.LAST_NAME && c.lastName.isNotBlank()) {
                        c.lastName.trim()
                    } else {
                        FormatUtils.getDisplayName(c)
                    }
                    val first = basis.firstOrNull()?.uppercaseChar() ?: '#'
                    if (first in 'A'..'Z') first.toString() else "#"
                }.toList().sortedWith(compareBy({ it.first == "#" }, { it.first }))
            }
        }
    }

    val favorites by remember(contacts) {
        derivedStateOf { contacts.filter { it.starred }.take(10) }
    }

    val soonBirthday by remember(contacts, searchQuery, showHighlights) {
        derivedStateOf {
            if (!showHighlights || searchQuery.isNotBlank()) null
            else contacts
                .filter { it.birthday.isNotBlank() }
                .mapNotNull { c ->
                    val d = FormatUtils.daysUntilNextOccurrence(c.birthday) ?: return@mapNotNull null
                    if (d <= 7) c to d else null
                }
                .minByOrNull { it.second }
        }
    }

    val letterIndexMap = remember(grouped, soonBirthday, favorites, showHighlights, searchQuery, activeLabel, title) {
        var idx = 0
        if (soonBirthday != null) idx++
        if (showHighlights && searchQuery.isBlank() && favorites.isNotEmpty() && activeLabel == null && title == "Contacts") idx++
        val map = mutableMapOf<String, Int>()
        for ((letter, list) in grouped) {
            map[letter] = idx
            idx += 1 + list.size
        }
        map
    }

    val selectionMode = selectedIds.isNotEmpty()
    val showScrubber = !selectionMode && sortKey != SortKey.UPDATED_AT && grouped.size >= 3

    Column(modifier = modifier.fillMaxSize()) {
        // Title & Sort Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "(${sorted.size})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (activeLabel != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onClearLabelFilter() }
                                .testTag("clear_label_filter_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear label filter",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }
                if (activeLabel?.isShared == true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Shared label · ${activeLabel.memberIds.size} member${if (activeLabel.memberIds.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Box {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { showSortMenu = true }
                        .testTag("sort_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sort,
                            contentDescription = "Sort contacts",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = when (sortKey) {
                                SortKey.FIRST_NAME -> "First"
                                SortKey.LAST_NAME -> "Last"
                                SortKey.UPDATED_AT -> "Recent"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    SortKey.entries.forEach { key ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = key.label,
                                    fontWeight = if (key == sortKey) FontWeight.Bold else FontWeight.Normal,
                                    color = if (key == sortKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                onSortChange(key)
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        }

        // Group Email & Message pills when filtered by label
        if (activeLabel != null && sorted.isNotEmpty()) {
            val groupEmails = sorted.flatMap { c -> c.emails.take(1).map { it.value } }.distinct()
            val groupPhones = sorted.flatMap { c -> c.phones.take(1).map { it.value } }.distinct()
            if (groupEmails.isNotEmpty() || groupPhones.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (groupEmails.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                if (!ActionIntents.emailGroup(context, groupEmails, activeLabel.name)) {
                                    onNotify("Email app unavailable on this device.")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("label_group_email_btn"),
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Email group (${groupEmails.size})", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (groupPhones.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = {
                                if (!ActionIntents.smsGroup(context, groupPhones)) {
                                    onNotify("Messaging app unavailable on this device.")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("label_group_sms_btn"),
                        ) {
                            Icon(Icons.Outlined.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Message group (${groupPhones.size})", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Animated Contextual Action Bar (Multi-select)
        AnimatedVisibility(
            visible = selectionMode,
            enter = expandVertically(tween(MotionTokens.LIST_ITEM_MS, easing = MotionTokens.EmphasizedDecelerate)) +
                fadeIn(tween(MotionTokens.MICRO_MS)),
            exit = shrinkVertically(tween(MotionTokens.PANEL_EXIT_MS, easing = MotionTokens.EmphasizedAccelerate)) +
                fadeOut(tween(MotionTokens.MICRO_MS)),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("contextual_action_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear selection",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            onBulkAction(selectedIds.toList(), "star", null)
                            selectedIds = emptySet()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Star selected",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Box {
                            IconButton(onClick = { showLabelMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Label,
                                    contentDescription = "Add label to selected",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            DropdownMenu(
                                expanded = showLabelMenu,
                                onDismissRequest = { showLabelMenu = false },
                            ) {
                                if (labels.isEmpty()) {
                                    DropdownMenuItem(text = { Text("No labels yet") }, onClick = { showLabelMenu = false })
                                } else {
                                    labels.forEach { label ->
                                        DropdownMenuItem(
                                            text = { Text(label.name) },
                                            onClick = {
                                                onBulkAction(selectedIds.toList(), "addLabel", label.id)
                                                selectedIds = emptySet()
                                                showLabelMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showExportMenu = true },
                                modifier = Modifier.testTag("bulk_export_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Export selected",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export as vCard (.vcf)") },
                                    onClick = {
                                        val chosen = sorted.filter { it.id in selectedIds }
                                        val vcf = VCardCsvCodec.exportContactsToVCard(chosen, labels.associateBy { it.id })
                                        if (!ActionIntents.shareTextFile(context, "kinbook-selected.vcf", vcf, "text/vcard")) {
                                            onNotify("Could not open share sheet.")
                                        }
                                        showExportMenu = false
                                        selectedIds = emptySet()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Export as CSV (.csv)") },
                                    onClick = {
                                        val chosen = sorted.filter { it.id in selectedIds }
                                        val csv = VCardCsvCodec.exportContactsToCsv(chosen)
                                        if (!ActionIntents.shareTextFile(context, "kinbook-selected.csv", csv, "text/csv")) {
                                            onNotify("Could not open share sheet.")
                                        }
                                        showExportMenu = false
                                        selectedIds = emptySet()
                                    },
                                )
                            }
                        }
                        IconButton(onClick = {
                            onBulkAction(selectedIds.toList(), "trash", null)
                            selectedIds = emptySet()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Move selected to Trash",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        // Empty state
        if (sorted.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = if (searchQuery.isNotBlank()) "No matching contacts" else "No contacts here yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "No contacts match \"$searchQuery\". Try another name, phone, or email."
                    } else {
                        "Add your first contact manually or import a vCard (.vcf) or CSV file."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (searchQuery.isBlank()) {
                    Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onCreateContact,
                            modifier = Modifier.testTag("empty_create_contact_btn"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create contact")
                        }
                        FilledTonalButton(onClick = onOpenImport) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import file")
                        }
                    }
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isSyncing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = if (showScrubber) 34.dp else 16.dp,
                            top = 4.dp,
                            bottom = 104.dp,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                    // Upcoming birthday highlight banner
                    soonBirthday?.let { (bdayContact, days) ->
                        item(key = "birthday_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenContact(bdayContact) },
                                    ) {
                                        ContactAvatar(
                                            contact = bdayContact,
                                            size = 56.dp,
                                            avatarShape = AvatarShape.SQUIRCLE,
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Cake,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = when (days) {
                                                        0 -> "Birthday today"
                                                        1 -> "Birthday tomorrow"
                                                        else -> "Birthday in $days days"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                            Text(
                                                text = FormatUtils.getDisplayName(bdayContact),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = FormatUtils.formatShortDate(bdayContact.birthday),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val phone = bdayContact.phones.firstOrNull()?.value
                                        if (!phone.isNullOrBlank()) {
                                            Button(
                                                onClick = {
                                                    val msg = "Happy birthday, ${bdayContact.firstName.ifBlank { FormatUtils.getDisplayName(bdayContact) }}!"
                                                    if (!ActionIntents.sms(context, phone, msg)) {
                                                        onNotify("Messaging app unavailable on this device.")
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                                modifier = Modifier.testTag("birthday_send_wish_btn"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Message,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("Send wish", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = onOpenCalendar,
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        ) {
                                            Text("Calendar", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Horizontal Favorites carousel
                    if (showHighlights && searchQuery.isBlank() && favorites.isNotEmpty() && activeLabel == null && title == "Contacts") {
                        item(key = "favorites_carousel") {
                            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "Favorites",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                                ) {
                                    items(favorites, key = { "fav_${it.id}" }) { fav ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(66.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { onOpenContact(fav) }
                                                .padding(vertical = 4.dp)
                                                .testTag("favorite_avatar_${fav.id}"),
                                        ) {
                                            ContactAvatar(
                                                contact = fav,
                                                size = 56.dp,
                                                avatarShape = AvatarShape.SQUIRCLE,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = fav.firstName.ifBlank { FormatUtils.getDisplayName(fav).substringBefore(" ") },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Alphabetical grouped segmented sections with sticky headers
                    grouped.forEach { (letter, groupContacts) ->
                        stickyHeader(key = "header_$letter") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
                                    .padding(start = 12.dp, top = 10.dp, bottom = 5.dp),
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        items(
                            count = groupContacts.size,
                            key = { idx -> groupContacts[idx].id },
                        ) { idx ->
                            val contact = groupContacts[idx]
                            val position = when {
                                groupContacts.size == 1 -> SegmentPosition.SINGLE
                                idx == 0 -> SegmentPosition.FIRST
                                idx == groupContacts.lastIndex -> SegmentPosition.LAST
                                else -> SegmentPosition.MIDDLE
                            }
                            Column(modifier = Modifier.animateItem()) {
                                SwipeContactRow(
                                    contact = contact,
                                    labels = labels,
                                    selected = contact.id in selectedIds,
                                    active = contact.id == selectedContactId,
                                    selectionMode = selectionMode,
                                    compact = compactDensity,
                                    position = position,
                                    onSelectToggle = {
                                        selectedIds = if (contact.id in selectedIds) {
                                            selectedIds - contact.id
                                        } else {
                                            selectedIds + contact.id
                                        }
                                    },
                                    onOpen = { onOpenContact(contact) },
                                    onToggleStar = { onToggleStar(contact) },
                                    onNotify = onNotify,
                                )
                                if (idx < groupContacts.lastIndex) {
                                    Spacer(Modifier.height(if (compactDensity) 1.dp else 2.dp))
                                }
                            }
                        }
                    }
                }

                // Right-side A–Z Scrubber Rail
                if (showScrubber) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(end = 4.dp, top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        grouped.forEach { (letter, _) ->
                            Box(
                                modifier = Modifier
                                    .size(width = 24.dp, height = 20.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val target = letterIndexMap[letter] ?: return@clickable
                                        scope.launch { listState.animateScrollToItem(target) }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = letter,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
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
