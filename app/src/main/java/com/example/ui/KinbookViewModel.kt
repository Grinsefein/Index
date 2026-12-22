package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.DuplicateGroup
import com.example.data.model.Interaction
import com.example.data.model.InteractionType
import com.example.data.model.MainDestination
import com.example.data.model.Reminder
import com.example.data.model.ReminderRecurrence
import com.example.data.model.SortKey
import com.example.data.model.WorkspaceMember
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.KinbookRepository
import com.example.data.seed.SeedData
import com.example.data.sync.CardDavSyncClient
import com.example.data.sync.SelfHostedSyncConfig
import com.example.data.sync.SyncMode
import com.example.data.sync.SyncResult
import com.example.domain.DuplicateDetector
import com.example.domain.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KinbookUiState(
    val isLoading: Boolean = true,
    val currentUser: WorkspaceMember? = null,
    val members: List<WorkspaceMember> = emptyList(),
    val contacts: List<Contact> = emptyList(),
    val labels: List<ContactLabel> = emptyList(),
    val interactions: List<Interaction> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val dismissedDuplicateKeys: List<String> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val darkModeOverride: Boolean? = null,
    val dynamicColor: Boolean = false,
    val compactDensity: Boolean = false,
    val syncConfig: SelfHostedSyncConfig = SelfHostedSyncConfig(),
    val isSyncing: Boolean = false,
    val activeTab: MainDestination = MainDestination.CONTACTS,
    val activeLabelId: String? = null,
    val searchQuery: String = "",
    val sortKey: SortKey = SortKey.FIRST_NAME,
    val selectedContactId: String? = null,
    val toastMessage: String? = null,
) {
    val activeContacts: List<Contact>
        get() = contacts.filter { it.trashedAt == null && !it.isOtherContact && !it.isSelfProfile }
    val otherContacts: List<Contact>
        get() = contacts.filter { it.trashedAt == null && it.isOtherContact && !it.isSelfProfile }
    val selfProfile: Contact?
        get() = contacts.firstOrNull { it.isSelfProfile && it.trashedAt == null }
    val trashedContacts: List<Contact>
        get() = contacts.filter { it.trashedAt != null }
    val favoriteContacts: List<Contact>
        get() = activeContacts.filter { it.starred }
    val activeLabel: ContactLabel? get() = labels.firstOrNull { it.id == activeLabelId }
    val pendingReminderCount: Int get() = reminders.count { !it.completed }
    val sharedLabelCount: Int get() = labels.count { it.isShared }
}

private data class FilterState(
    val tab: MainDestination = MainDestination.CONTACTS,
    val activeLabelId: String? = null,
    val searchQuery: String = "",
    val sortKey: SortKey = SortKey.FIRST_NAME,
    val selectedContactId: String? = null,
)

private data class RepoSnapshot(
    val members: List<WorkspaceMember>,
    val contacts: List<Contact>,
    val labels: List<ContactLabel>,
    val interactions: List<Interaction>,
    val reminders: List<Reminder>,
    val dismissedKeys: List<String>,
)

private data class PrefsSnapshot(
    val darkModeOverride: Boolean?,
    val dynamicColor: Boolean,
    val compactDensity: Boolean,
    val syncConfig: SelfHostedSyncConfig,
)

class KinbookViewModel(
    private val repository: KinbookRepository,
    private val themePreferences: ThemePreferences,
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val toastFlow = MutableStateFlow<String?>(null)
    private val seededFlow = MutableStateFlow(false)
    private val syncingFlow = MutableStateFlow(false)

    private val prefsFlow = combine(
        themePreferences.darkModeOverride,
        themePreferences.dynamicColorEnabled,
        themePreferences.compactDensity,
        themePreferences.syncConfig,
    ) { dark, dynamic, compact, syncCfg ->
        PrefsSnapshot(dark, dynamic, compact, syncCfg)
    }

    private val repoFlow = combine(
        repository.members,
        repository.contacts,
        repository.labels,
        repository.interactions,
        repository.reminders,
    ) { members, contacts, labels, interactions, reminders ->
        RepoSnapshot(members, contacts, labels, interactions, reminders, emptyList())
    }.combine(repository.dismissedDuplicateKeys) { snap, dismissed ->
        snap.copy(dismissedKeys = dismissed)
    }

    val uiState: StateFlow<KinbookUiState> = combine(
        repoFlow,
        prefsFlow,
        filterState,
        toastFlow,
        combine(seededFlow, syncingFlow) { s, sync -> s to sync },
    ) { snap, prefs, filter, toast, (seeded, syncing) ->
        val dups = DuplicateDetector.findDuplicateGroups(snap.contacts, snap.dismissedKeys)
        val owner = snap.members.firstOrNull { it.id == SeedData.OWNER_ID } ?: snap.members.firstOrNull()
        KinbookUiState(
            isLoading = !seeded && snap.contacts.isEmpty(),
            currentUser = owner,
            members = snap.members,
            contacts = snap.contacts,
            labels = snap.labels,
            interactions = snap.interactions,
            reminders = snap.reminders,
            dismissedDuplicateKeys = snap.dismissedKeys,
            duplicateGroups = dups,
            darkModeOverride = prefs.darkModeOverride,
            dynamicColor = prefs.dynamicColor,
            compactDensity = prefs.compactDensity,
            syncConfig = prefs.syncConfig,
            isSyncing = syncing,
            activeTab = filter.tab,
            activeLabelId = filter.activeLabelId,
            searchQuery = filter.searchQuery,
            sortKey = filter.sortKey,
            selectedContactId = filter.selectedContactId,
            toastMessage = toast,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KinbookUiState(isLoading = true),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            seededFlow.value = true
        }
    }

    fun refreshContacts() {
        val cfg = uiState.value.syncConfig
        if (cfg.isConfigured) {
            syncNow(showToast = true)
            return
        }
        if (syncingFlow.value) return
        viewModelScope.launch {
            syncingFlow.value = true
            val purged = repository.purgeExpiredTrash()
            syncingFlow.value = false
            showToast(
                if (purged > 0) "Cleaned $purged expired trash item${if (purged == 1) "" else "s"}."
                else "Local contacts up to date.",
            )
        }
    }

    fun saveSyncConfigAndSync(mode: SyncMode, url: String, username: String, secret: String) {
        viewModelScope.launch {
            if (mode == SyncMode.LOCAL_ONLY) {
                themePreferences.saveSyncConfig(SyncMode.LOCAL_ONLY, "", "", "")
                showToast("Switched to local-only mode.")
                return@launch
            }
            themePreferences.saveSyncConfig(mode, url, username, secret)
            val cfg = SelfHostedSyncConfig(
                mode = mode,
                serverUrl = url.trim(),
                username = username.trim(),
                secret = secret,
            )
            runSyncInternal(cfg, showToast = true)
        }
    }

    fun syncNow(showToast: Boolean = true) {
        val cfg = uiState.value.syncConfig
        if (!cfg.isConfigured) {
            if (showToast) showToast("Configure a self-hosted server in Settings first.")
            return
        }
        viewModelScope.launch {
            runSyncInternal(cfg, showToast = showToast)
        }
    }

    fun disconnectSync() {
        viewModelScope.launch {
            themePreferences.clearSyncConfig()
            showToast("Disconnected self-hosted sync.")
        }
    }

    private suspend fun runSyncInternal(config: SelfHostedSyncConfig, showToast: Boolean) {
        if (syncingFlow.value) return
        syncingFlow.value = true
        val purged = repository.purgeExpiredTrash()
        val localContacts = repository.getAllContactsModel()
        val labelsById = uiState.value.labels.associateBy { it.id }

        val result = CardDavSyncClient.sync(
            config = config,
            localContacts = localContacts,
            labelsById = labelsById,
            onApplyRemote = repository::applyRemoteContacts,
        )
        syncingFlow.value = false

        when (result) {
            is SyncResult.Success -> {
                val summary = "${result.pulled} pulled · ${result.pushed} pushed · ${result.unchanged} unchanged"
                themePreferences.updateSyncStatus(
                    lastSyncAt = result.timestampIso,
                    summary = summary,
                    error = "",
                )
                if (showToast) {
                    val trashNote = if (purged > 0) " · $purged purged" else ""
                    showToast("Synced ($summary)$trashNote")
                }
            }
            is SyncResult.Error -> {
                themePreferences.updateSyncStatus(
                    lastSyncAt = "",
                    summary = "",
                    error = result.message,
                )
                if (showToast) {
                    showToast("Sync error: ${result.message}")
                }
            }
        }
    }

    fun showToast(message: String) {
        toastFlow.value = message
    }

    fun clearToast() {
        toastFlow.value = null
    }

    fun setActiveTab(tab: MainDestination) {
        filterState.value = filterState.value.copy(
            tab = tab,
            activeLabelId = if (tab != MainDestination.CONTACTS) null else filterState.value.activeLabelId,
        )
    }

    fun openLabel(labelId: String?) {
        filterState.value = filterState.value.copy(
            tab = MainDestination.CONTACTS,
            activeLabelId = labelId,
        )
    }

    fun setSearchQuery(query: String) {
        filterState.value = filterState.value.copy(searchQuery = query)
    }

    fun setSortKey(key: SortKey) {
        filterState.value = filterState.value.copy(sortKey = key)
    }

    fun selectContact(id: String?) {
        filterState.value = filterState.value.copy(selectedContactId = id)
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            themePreferences.setDarkMode(!currentlyDark)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDynamicColor(enabled)
        }
    }

    fun setCompactDensity(compact: Boolean) {
        viewModelScope.launch {
            themePreferences.setCompactDensity(compact)
        }
    }

    fun toggleLabelOnContact(contact: Contact, labelId: String) {
        viewModelScope.launch {
            val nextLabels = if (labelId in contact.labelIds) {
                contact.labelIds.filterNot { it == labelId }
            } else {
                (contact.labelIds + labelId).distinct()
            }
            repository.saveContact(contact.copy(labelIds = nextLabels))
            val labelName = uiState.value.labels.firstOrNull { it.id == labelId }?.name ?: "Label"
            showToast(if (labelId in contact.labelIds) "Removed $labelName." else "Added $labelName.")
        }
    }

    fun bulkRestoreFromTrash(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { repository.restoreFromTrash(it) }
            showToast("Restored ${ids.size} contact${if (ids.size == 1) "" else "s"}.")
        }
    }

    fun bulkPermanentDelete(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { repository.permanentDelete(it) }
            showToast("Permanently deleted ${ids.size} contact${if (ids.size == 1) "" else "s"}.")
        }
    }

    fun saveContact(contact: Contact) {
        viewModelScope.launch {
            val isNew = uiState.value.contacts.none { it.id == contact.id }
            val saved = repository.saveContact(contact)
            val msg = when {
                contact.isSelfProfile -> "Calling card updated."
                isNew -> "Contact created."
                else -> "Contact updated."
            }
            showToast(msg)

            val cfg = uiState.value.syncConfig
            if (cfg.isConfigured && !saved.isSelfProfile && !saved.isOtherContact) {
                val labelsById = uiState.value.labels.associateBy { it.id }
                val remoteEtag = CardDavSyncClient.pushSingleContact(cfg, saved, labelsById)
                if (!remoteEtag.isNullOrEmpty() && remoteEtag != saved.etag) {
                    repository.applyRemoteContacts(listOf(saved.copy(etag = remoteEtag)))
                }
            }
        }
    }

    fun promoteOtherContact(contactId: String) {
        viewModelScope.launch {
            repository.promoteOtherContact(contactId)
            showToast("Added to your contacts.")
        }
    }

    fun toggleStar(contact: Contact) {
        viewModelScope.launch {
            repository.toggleStar(contact)
            showToast(if (!contact.starred) "Added to Favorites." else "Removed from Favorites.")
        }
    }

    fun moveToTrash(contact: Contact) {
        viewModelScope.launch {
            repository.moveToTrash(contact)
            if (filterState.value.selectedContactId == contact.id) {
                filterState.value = filterState.value.copy(selectedContactId = null)
            }
            showToast("Moved ${FormatUtils.getDisplayName(contact)} to Trash.")
        }
    }

    fun restoreFromTrash(contactId: String) {
        viewModelScope.launch {
            repository.restoreFromTrash(contactId)
            showToast("Contact restored.")
        }
    }

    fun permanentDelete(contactId: String) {
        viewModelScope.launch {
            repository.permanentDelete(contactId)
            showToast("Contact permanently deleted.")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val ids = uiState.value.trashedContacts.map { it.id }
            repository.emptyTrash(ids)
            showToast("Trash emptied.")
        }
    }

    fun bulkAction(ids: List<String>, action: String, labelId: String? = null) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            when (action) {
                "star" -> {
                    repository.bulkStar(ids)
                    showToast("Starred ${ids.size} contact${if (ids.size == 1) "" else "s"}.")
                }
                "trash" -> {
                    repository.bulkTrash(ids)
                    showToast("Moved ${ids.size} contact${if (ids.size == 1) "" else "s"} to Trash.")
                }
                "addLabel" -> if (labelId != null) {
                    repository.bulkAddLabel(ids, labelId)
                    showToast("Updated labels for ${ids.size} contact${if (ids.size == 1) "" else "s"}.")
                }
            }
        }
    }

    fun mergeDuplicates(primaryId: String, duplicateIds: List<String>, merged: Contact) {
        viewModelScope.launch {
            repository.mergeContacts(primaryId, duplicateIds, merged)
            showToast("Merged duplicate contacts.")
        }
    }

    fun dismissDuplicateGroup(key: String) {
        viewModelScope.launch {
            repository.dismissDuplicateGroup(key)
            showToast("Suggestion dismissed.")
        }
    }

    fun importContacts(items: List<Contact>, targetLabelId: String?) {
        viewModelScope.launch {
            repository.importContacts(items, targetLabelId)
            showToast("Imported ${items.size} contact${if (items.size == 1) "" else "s"}.")
        }
    }

    fun addInteraction(contactId: String, type: InteractionType, summary: String) {
        val author = uiState.value.currentUser?.name ?: "You"
        viewModelScope.launch {
            repository.addInteraction(contactId, author, type, summary)
            showToast("Activity logged.")
        }
    }

    fun deleteInteraction(id: String) {
        viewModelScope.launch {
            repository.deleteInteraction(id)
            showToast("Entry removed.")
        }
    }

    fun addReminder(contactId: String, title: String, dueDate: String, recurrence: ReminderRecurrence) {
        viewModelScope.launch {
            repository.addReminder(contactId, title, dueDate, recurrence)
            showToast("Follow-up scheduled.")
        }
    }

    fun toggleReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.toggleReminder(reminder)
            if (!reminder.completed && reminder.recurrence != ReminderRecurrence.NONE) {
                showToast("Completed! Next ${reminder.recurrence.displayName.lowercase()} check-in scheduled.")
            }
        }
    }

    fun snoozeReminder(reminder: Reminder, newDate: String) {
        viewModelScope.launch {
            repository.snoozeReminder(reminder, newDate)
            showToast("Snoozed to ${FormatUtils.formatShortDate(newDate)}.")
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            showToast("Reminder deleted.")
        }
    }

    fun createLabel(name: String, color: String, isShared: Boolean, memberIds: List<String>) {
        viewModelScope.launch {
            repository.createLabel(name, color, isShared, memberIds)
            showToast("Label \"$name\" created.")
        }
    }

    fun updateLabel(label: ContactLabel) {
        viewModelScope.launch {
            repository.updateLabel(label)
        }
    }

    fun deleteLabel(labelId: String) {
        val all = uiState.value.contacts
        viewModelScope.launch {
            repository.deleteLabel(labelId, all)
            if (filterState.value.activeLabelId == labelId) {
                filterState.value = filterState.value.copy(activeLabelId = null)
            }
            showToast("Label deleted.")
        }
    }

    fun addMember(name: String, email: String) {
        viewModelScope.launch {
            repository.addMember(name, email)
            showToast("Added member $name.")
        }
    }

    class Factory(
        private val repository: KinbookRepository,
        private val themePreferences: ThemePreferences,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            KinbookViewModel(repository, themePreferences) as T
    }
}
