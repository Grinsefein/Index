package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Contact
import com.example.data.model.MainDestination
import com.example.domain.FormatUtils
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CallingCardScreen
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.ContactDirectoryScreen
import com.example.ui.screens.ContactEditorSheet
import com.example.ui.screens.ImportExportSheet
import com.example.ui.screens.LabelsScreen
import com.example.ui.screens.MergeFixScreen
import com.example.ui.screens.OrganizeScreen
import com.example.ui.screens.OtherContactsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.theme.KinbookTheme
import com.example.ui.theme.MotionTokens

private enum class SecondaryScreen {
    NONE,
    CALLING_CARD,
    OTHER_CONTACTS,
    MERGE,
    LABELS,
    REMINDERS,
    TRASH,
    SETTINGS,
}

@Composable
fun KinbookApp(viewModel: KinbookViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = state.darkModeOverride ?: systemDark

    val snackbarHostState = remember { SnackbarHostState() }
    var secondaryScreen by remember { mutableStateOf(SecondaryScreen.NONE) }
    var editingContact by remember { mutableStateOf<Contact?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var importExportTab by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    val filteredContacts = remember(state.contacts, state.activeTab, state.activeLabelId, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        state.activeContacts.filter { c ->
            val tabOk = when (state.activeTab) {
                MainDestination.FAVORITES -> c.starred
                MainDestination.CONTACTS -> state.activeLabelId == null || state.activeLabelId in c.labelIds
                else -> true
            }
            if (!tabOk) return@filter false
            if (q.isEmpty()) return@filter true
            FormatUtils.getDisplayName(c).lowercase().contains(q) ||
                c.nickname.lowercase().contains(q) ||
                c.organization.lowercase().contains(q) ||
                c.jobTitle.lowercase().contains(q) ||
                c.phones.any { it.value.lowercase().contains(q) } ||
                c.emails.any { it.value.lowercase().contains(q) } ||
                c.notes.lowercase().contains(q)
        }
    }

    val selectedContact = remember(state.contacts, state.selectedContactId) {
        state.activeContacts.firstOrNull { it.id == state.selectedContactId }
    }

    val directoryTitle = when {
        state.activeTab == MainDestination.FAVORITES -> "Favorites"
        state.activeLabel != null -> state.activeLabel!!.name
        else -> "Contacts"
    }

    KinbookTheme(darkTheme = isDark, dynamicColor = state.dynamicColor) {
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@KinbookTheme
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val isExpanded = maxWidth >= 840.dp
            val showDetailFullScreen = !isExpanded && selectedContact != null && secondaryScreen == SecondaryScreen.NONE
            val showSecondaryFullScreen = secondaryScreen != SecondaryScreen.NONE

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (!showDetailFullScreen && !showSecondaryFullScreen &&
                        (state.activeTab == MainDestination.CONTACTS || state.activeTab == MainDestination.FAVORITES)
                    ) {
                        FloatingActionButton(
                            onClick = {
                                editingContact = null
                                showEditor = true
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("fab_create_contact"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Create contact", modifier = Modifier.size(26.dp))
                        }
                    }
                },
                bottomBar = {
                    if (!isExpanded && !showDetailFullScreen && !showSecondaryFullScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            NavigationBarItem(
                                selected = state.activeTab == MainDestination.CONTACTS,
                                onClick = { viewModel.setActiveTab(MainDestination.CONTACTS) },
                                icon = {
                                    Icon(
                                        if (state.activeTab == MainDestination.CONTACTS) Icons.Filled.People else Icons.Outlined.People,
                                        contentDescription = "Contacts",
                                    )
                                },
                                label = { Text("Contacts") },
                                modifier = Modifier.testTag("nav_contacts"),
                            )
                            NavigationBarItem(
                                selected = state.activeTab == MainDestination.FAVORITES,
                                onClick = { viewModel.setActiveTab(MainDestination.FAVORITES) },
                                icon = {
                                    Icon(
                                        if (state.activeTab == MainDestination.FAVORITES) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Favorites",
                                    )
                                },
                                label = { Text("Favorites") },
                                modifier = Modifier.testTag("nav_favorites"),
                            )
                            NavigationBarItem(
                                selected = state.activeTab == MainDestination.CALENDAR,
                                onClick = { viewModel.setActiveTab(MainDestination.CALENDAR) },
                                icon = {
                                    Icon(
                                        if (state.activeTab == MainDestination.CALENDAR) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                                        contentDescription = "Calendar",
                                    )
                                },
                                label = { Text("Calendar") },
                                modifier = Modifier.testTag("nav_calendar"),
                            )
                            NavigationBarItem(
                                selected = state.activeTab == MainDestination.ORGANIZE,
                                onClick = { viewModel.setActiveTab(MainDestination.ORGANIZE) },
                                icon = {
                                    val badgeCount = state.duplicateGroups.size
                                    BadgedBox(
                                        badge = {
                                            if (badgeCount > 0) {
                                                Badge { Text(badgeCount.toString()) }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            if (state.activeTab == MainDestination.ORGANIZE) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                                            contentDescription = "Organize",
                                        )
                                    }
                                },
                                label = { Text("Organize") },
                                modifier = Modifier.testTag("nav_organize"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    // NavigationRail on tablets/expanded windows
                    if (isExpanded && !showSecondaryFullScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Spacer(Modifier.height(12.dp))
                            NavigationRailItem(
                                selected = state.activeTab == MainDestination.CONTACTS,
                                onClick = { viewModel.setActiveTab(MainDestination.CONTACTS) },
                                icon = {
                                    Icon(
                                        if (state.activeTab == MainDestination.CONTACTS) Icons.Filled.People else Icons.Outlined.People,
                                        contentDescription = "Contacts",
                                    )
                                },
                                label = { Text("Contacts") },
                            )
                            NavigationRailItem(
                                selected = state.activeTab == MainDestination.FAVORITES,
                                onClick = { viewModel.setActiveTab(MainDestination.FAVORITES) },
                                icon = {
                                    Icon(
                                        if (state.activeTab == MainDestination.FAVORITES) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Favorites",
                                    )
                                },
                                label = { Text("Favorites") },
                            )
                            NavigationRailItem(
                                selected = state.activeTab == MainDestination.CALENDAR,
                                onClick = { viewModel.setActiveTab(MainDestination.CALENDAR) },
                                icon = {
                                    Icon(
                                        if (state.activeTab == MainDestination.CALENDAR) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                                        contentDescription = "Calendar",
                                    )
                                },
                                label = { Text("Calendar") },
                            )
                            NavigationRailItem(
                                selected = state.activeTab == MainDestination.ORGANIZE,
                                onClick = { viewModel.setActiveTab(MainDestination.ORGANIZE) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (state.duplicateGroups.isNotEmpty()) {
                                                Badge { Text(state.duplicateGroups.size.toString()) }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            if (state.activeTab == MainDestination.ORGANIZE) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                                            contentDescription = "Organize",
                                        )
                                    }
                                },
                                label = { Text("Organize") },
                            )
                        }
                    }

                    // Main Content with M3 Emphasized transitions
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val contentKey = when {
                            secondaryScreen != SecondaryScreen.NONE -> "sec_${secondaryScreen.name}"
                            showDetailFullScreen && selectedContact != null -> "detail_${selectedContact.id}"
                            else -> "main"
                        }
                        AnimatedContent(
                            targetState = contentKey,
                            transitionSpec = {
                                val enteringSub = targetState != "main"
                                if (enteringSub) {
                                    (fadeIn(tween(MotionTokens.PANEL_ENTER_MS, easing = MotionTokens.EmphasizedDecelerate)) +
                                        slideInHorizontally(tween(MotionTokens.PANEL_ENTER_MS, easing = MotionTokens.EmphasizedDecelerate)) { it / 12 }) togetherWith
                                        fadeOut(tween(MotionTokens.MICRO_MS))
                                } else {
                                    fadeIn(tween(MotionTokens.MICRO_MS)) togetherWith
                                        (fadeOut(tween(MotionTokens.PANEL_EXIT_MS, easing = MotionTokens.EmphasizedAccelerate)) +
                                            slideOutHorizontally(tween(MotionTokens.PANEL_EXIT_MS, easing = MotionTokens.EmphasizedAccelerate)) { it / 14 })
                                }
                            },
                            label = "screen_transition",
                        ) { key ->
                        when {
                            key == "sec_${SecondaryScreen.CALLING_CARD.name}" -> CallingCardScreen(
                                selfProfile = state.selfProfile,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onEditProfile = { existing ->
                                    editingContact = existing ?: Contact(
                                        id = "",
                                        ownerId = state.currentUser?.id.orEmpty(),
                                        firstName = state.currentUser?.name?.substringBefore(" ").orEmpty(),
                                        lastName = state.currentUser?.name?.substringAfter(" ", "").orEmpty(),
                                        isSelfProfile = true,
                                    )
                                    showEditor = true
                                },
                                onNotify = viewModel::showToast,
                            )
                            key == "sec_${SecondaryScreen.OTHER_CONTACTS.name}" -> OtherContactsScreen(
                                contacts = state.otherContacts,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onPromote = viewModel::promoteOtherContact,
                                onTrash = viewModel::moveToTrash,
                            )
                            key == "sec_${SecondaryScreen.MERGE.name}" -> MergeFixScreen(
                                contacts = state.activeContacts,
                                duplicateGroups = state.duplicateGroups,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onMerge = viewModel::mergeDuplicates,
                                onDismiss = viewModel::dismissDuplicateGroup,
                                onOpenContact = { c ->
                                    secondaryScreen = SecondaryScreen.NONE
                                    viewModel.selectContact(c.id)
                                },
                            )
                            key == "sec_${SecondaryScreen.LABELS.name}" -> LabelsScreen(
                                currentUser = state.currentUser,
                                members = state.members,
                                labels = state.labels,
                                contacts = state.activeContacts,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onCreateLabel = viewModel::createLabel,
                                onUpdateLabel = viewModel::updateLabel,
                                onDeleteLabel = viewModel::deleteLabel,
                                onOpenLabelContacts = { labelId ->
                                    secondaryScreen = SecondaryScreen.NONE
                                    viewModel.openLabel(labelId)
                                },
                                onNotify = viewModel::showToast,
                            )
                            key == "sec_${SecondaryScreen.REMINDERS.name}" -> RemindersScreen(
                                contacts = state.activeContacts,
                                reminders = state.reminders,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onOpenContact = { c ->
                                    secondaryScreen = SecondaryScreen.NONE
                                    viewModel.selectContact(c.id)
                                },
                                onAddReminder = viewModel::addReminder,
                                onToggleReminder = viewModel::toggleReminder,
                                onSnoozeReminder = viewModel::snoozeReminder,
                                onDeleteReminder = viewModel::deleteReminder,
                            )
                            key == "sec_${SecondaryScreen.TRASH.name}" -> TrashScreen(
                                contacts = state.trashedContacts,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onRestore = viewModel::restoreFromTrash,
                                onPermanentDelete = viewModel::permanentDelete,
                                onEmptyTrash = viewModel::emptyTrash,
                                onBulkRestore = viewModel::bulkRestoreFromTrash,
                                onBulkPermanentDelete = viewModel::bulkPermanentDelete,
                            )
                            key == "sec_${SecondaryScreen.SETTINGS.name}" -> SettingsScreen(
                                currentUser = state.currentUser,
                                members = state.members,
                                darkMode = isDark,
                                dynamicColor = state.dynamicColor,
                                compactDensity = state.compactDensity,
                                contactCount = state.activeContacts.size,
                                otherContactsCount = state.otherContacts.size,
                                syncConfig = state.syncConfig,
                                isSyncing = state.isSyncing,
                                onBack = { secondaryScreen = SecondaryScreen.NONE },
                                onToggleDarkMode = { viewModel.toggleDarkMode(isDark) },
                                onToggleDynamicColor = viewModel::setDynamicColor,
                                onSetCompactDensity = viewModel::setCompactDensity,
                                onSaveSyncConfig = viewModel::saveSyncConfigAndSync,
                                onSyncNow = { viewModel.syncNow(showToast = true) },
                                onDisconnectSync = viewModel::disconnectSync,
                                onOpenCallingCard = { secondaryScreen = SecondaryScreen.CALLING_CARD },
                                onOpenImport = { importExportTab = "import" },
                                onOpenExport = { importExportTab = "export" },
                                onAddMember = viewModel::addMember,
                            )
                            key.startsWith("detail_") && selectedContact != null -> ContactDetailScreen(
                                contact = selectedContact,
                                labels = state.labels,
                                interactions = state.interactions.filter { it.contactId == selectedContact.id },
                                reminders = state.reminders.filter { it.contactId == selectedContact.id },
                                isSplitPane = false,
                                onBack = { viewModel.selectContact(null) },
                                onEdit = {
                                    editingContact = selectedContact
                                    showEditor = true
                                },
                                onToggleStar = { viewModel.toggleStar(selectedContact) },
                                onToggleLabel = { labelId -> viewModel.toggleLabelOnContact(selectedContact, labelId) },
                                onTrash = { viewModel.moveToTrash(selectedContact) },
                                onAddInteraction = { type, summary ->
                                    viewModel.addInteraction(selectedContact.id, type, summary)
                                },
                                onDeleteInteraction = viewModel::deleteInteraction,
                                onAddReminder = { title, date, rec ->
                                    viewModel.addReminder(selectedContact.id, title, date, rec)
                                },
                                onToggleReminder = viewModel::toggleReminder,
                                onNotify = viewModel::showToast,
                            )
                            else -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier
                                            .weight(if (isExpanded && selectedContact != null) 0.44f else 1f)
                                            .fillMaxHeight(),
                                    ) {
                                        // Top floating M3 search pill bar for Contacts & Favorites
                                        if (state.activeTab == MainDestination.CONTACTS || state.activeTab == MainDestination.FAVORITES) {
                                            TopSearchPillBar(
                                                query = state.searchQuery,
                                                darkMode = isDark,
                                                onQueryChange = viewModel::setSearchQuery,
                                                onToggleTheme = { viewModel.toggleDarkMode(isDark) },
                                            )
                                            if (state.isSyncing) {
                                                LinearProgressIndicator(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 24.dp)
                                                        .height(2.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                )
                                            }
                                        }

                                        when (state.activeTab) {
                                            MainDestination.CONTACTS, MainDestination.FAVORITES -> ContactDirectoryScreen(
                                                title = directoryTitle,
                                                contacts = filteredContacts,
                                                labels = state.labels,
                                                searchQuery = state.searchQuery,
                                                sortKey = state.sortKey,
                                                activeLabel = state.activeLabel,
                                                selectedContactId = state.selectedContactId,
                                                showHighlights = state.activeTab == MainDestination.CONTACTS && !isExpanded,
                                                compactDensity = state.compactDensity,
                                                isSyncing = state.isSyncing,
                                                onRefresh = viewModel::refreshContacts,
                                                onSortChange = viewModel::setSortKey,
                                                onClearLabelFilter = { viewModel.openLabel(null) },
                                                onOpenContact = { viewModel.selectContact(it.id) },
                                                onCreateContact = {
                                                    editingContact = null
                                                    showEditor = true
                                                },
                                                onToggleStar = viewModel::toggleStar,
                                                onBulkAction = viewModel::bulkAction,
                                                onOpenImport = { importExportTab = "import" },
                                                onOpenCalendar = { viewModel.setActiveTab(MainDestination.CALENDAR) },
                                                onNotify = viewModel::showToast,
                                                modifier = Modifier.weight(1f),
                                            )
                                            MainDestination.CALENDAR -> CalendarScreen(
                                                contacts = state.activeContacts,
                                                reminders = state.reminders,
                                                onOpenContact = {
                                                    viewModel.setActiveTab(MainDestination.CONTACTS)
                                                    viewModel.selectContact(it.id)
                                                },
                                                onNotify = viewModel::showToast,
                                                modifier = Modifier.weight(1f),
                                            )
                                            MainDestination.ORGANIZE -> OrganizeScreen(
                                                duplicateCount = state.duplicateGroups.size,
                                                labelCount = state.labels.size,
                                                sharedLabelCount = state.sharedLabelCount,
                                                pendingReminderCount = state.pendingReminderCount,
                                                otherContactsCount = state.otherContacts.size,
                                                trashCount = state.trashedContacts.size,
                                                contactCount = state.activeContacts.size,
                                                onOpenCallingCard = { secondaryScreen = SecondaryScreen.CALLING_CARD },
                                                onOpenOtherContacts = { secondaryScreen = SecondaryScreen.OTHER_CONTACTS },
                                                onOpenMerge = { secondaryScreen = SecondaryScreen.MERGE },
                                                onOpenLabels = { secondaryScreen = SecondaryScreen.LABELS },
                                                onOpenReminders = { secondaryScreen = SecondaryScreen.REMINDERS },
                                                onOpenImport = { importExportTab = "import" },
                                                onOpenExport = { importExportTab = "export" },
                                                onOpenTrash = { secondaryScreen = SecondaryScreen.TRASH },
                                                onOpenSettings = { secondaryScreen = SecondaryScreen.SETTINGS },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    // Expanded split-pane detail panel on tablets
                                    if (isExpanded && selectedContact != null &&
                                        (state.activeTab == MainDestination.CONTACTS || state.activeTab == MainDestination.FAVORITES)
                                    ) {
                                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        ContactDetailScreen(
                                            contact = selectedContact,
                                            labels = state.labels,
                                            interactions = state.interactions.filter { it.contactId == selectedContact.id },
                                            reminders = state.reminders.filter { it.contactId == selectedContact.id },
                                            isSplitPane = true,
                                            onBack = { viewModel.selectContact(null) },
                                            onEdit = {
                                                editingContact = selectedContact
                                                showEditor = true
                                            },
                                            onToggleStar = { viewModel.toggleStar(selectedContact) },
                                            onToggleLabel = { labelId -> viewModel.toggleLabelOnContact(selectedContact, labelId) },
                                            onTrash = { viewModel.moveToTrash(selectedContact) },
                                            onAddInteraction = { type, summary ->
                                                viewModel.addInteraction(selectedContact.id, type, summary)
                                            },
                                            onDeleteInteraction = viewModel::deleteInteraction,
                                            onAddReminder = { title, date, rec ->
                                                viewModel.addReminder(selectedContact.id, title, date, rec)
                                            },
                                            onToggleReminder = viewModel::toggleReminder,
                                            onNotify = viewModel::showToast,
                                            modifier = Modifier.weight(0.56f).fillMaxHeight(),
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

        if (showEditor) {
            ContactEditorSheet(
                initial = editingContact,
                labels = state.labels,
                defaultLabelId = state.activeLabelId,
                onDismiss = {
                    showEditor = false
                    editingContact = null
                },
                onSave = viewModel::saveContact,
            )
        }

        importExportTab?.let { initialTab ->
            ImportExportSheet(
                initialTab = initialTab,
                contacts = state.activeContacts,
                labels = state.labels,
                onDismiss = { importExportTab = null },
                onImportContacts = viewModel::importContacts,
                onNotify = viewModel::showToast,
            )
        }
    }
}

@Composable
private fun TopSearchPillBar(
    query: String,
    darkMode: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleTheme: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search Kinbook",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Normal,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().testTag("search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_btn"),
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (darkMode) "Switch to light mode" else "Switch to dark mode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
