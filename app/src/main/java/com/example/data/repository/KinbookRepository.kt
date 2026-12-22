package com.example.data.repository

import com.example.data.db.ContactEntity
import com.example.data.db.ContactLabelEntity
import com.example.data.db.DismissedDuplicateEntity
import com.example.data.db.InteractionEntity
import com.example.data.db.KinbookDao
import com.example.data.db.ReminderEntity
import com.example.data.db.WorkspaceMemberEntity
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.Interaction
import com.example.data.model.InteractionType
import com.example.data.model.Reminder
import com.example.data.model.ReminderRecurrence
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceMember
import com.example.data.seed.SeedData
import com.example.domain.FormatUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID

class KinbookRepository(private val dao: KinbookDao) {
    val members: Flow<List<WorkspaceMember>> = dao.observeMembers().map { list -> list.map { it.toModel() } }
    val contacts: Flow<List<Contact>> = dao.observeContacts().map { list -> list.map { it.toModel() } }
    val labels: Flow<List<ContactLabel>> = dao.observeLabels().map { list -> list.map { it.toModel() } }
    val interactions: Flow<List<Interaction>> = dao.observeInteractions().map { list -> list.map { it.toModel() } }
    val reminders: Flow<List<Reminder>> = dao.observeReminders().map { list -> list.map { it.toModel() } }
    val dismissedDuplicateKeys: Flow<List<String>> = dao.observeDismissedDuplicateKeys()

    private fun newEtag(): String = "v-${UUID.randomUUID().toString().take(8)}"

    suspend fun ensureSeeded() {
        if (dao.memberCount() == 0 && dao.contactCount() == 0) {
            val bundle = SeedData.build()
            dao.upsertMembers(bundle.members.map(WorkspaceMemberEntity::fromModel))
            dao.upsertLabels(bundle.labels.map(ContactLabelEntity::fromModel))
            dao.upsertContacts(bundle.contacts.map(ContactEntity::fromModel))
            dao.upsertInteractions(bundle.interactions.map(InteractionEntity::fromModel))
            dao.upsertReminders(bundle.reminders.map(ReminderEntity::fromModel))
        }
        purgeExpiredTrash()
    }

    suspend fun purgeExpiredTrash(): Int {
        val all = dao.getAllContacts()
        val expiredIds = all.filter { entity ->
            val trashed = entity.trashedAt
            !trashed.isNullOrEmpty() && FormatUtils.daysRemainingInTrash(trashed) == 0
        }.map { it.id }
        if (expiredIds.isNotEmpty()) {
            dao.deleteInteractionsForContacts(expiredIds)
            dao.deleteRemindersForContacts(expiredIds)
            dao.deleteContactsByIds(expiredIds)
        }
        return expiredIds.size
    }

    suspend fun getAllContactsModel(): List<Contact> = dao.getAllContacts().map { it.toModel() }

    suspend fun applyRemoteContacts(items: List<Contact>) {
        if (items.isEmpty()) return
        dao.upsertContacts(items.map(ContactEntity::fromModel))
    }

    suspend fun saveContact(contact: Contact): Contact {
        val now = Instant.now().toString()
        val updated = contact.copy(
            id = contact.id.ifEmpty { UUID.randomUUID().toString() },
            ownerId = contact.ownerId.ifEmpty { SeedData.OWNER_ID },
            etag = newEtag(),
            createdAt = contact.createdAt.ifEmpty { now },
            updatedAt = now,
        )
        dao.upsertContact(ContactEntity.fromModel(updated))
        return updated
    }

    suspend fun promoteOtherContact(contactId: String) {
        val existing = dao.getContactById(contactId)?.toModel() ?: return
        saveContact(existing.copy(isOtherContact = false))
    }

    suspend fun toggleStar(contact: Contact) {
        saveContact(contact.copy(starred = !contact.starred))
    }

    suspend fun moveToTrash(contact: Contact) {
        saveContact(contact.copy(trashedAt = Instant.now().toString()))
    }

    suspend fun restoreFromTrash(contactId: String) {
        val existing = dao.getContactById(contactId)?.toModel() ?: return
        saveContact(existing.copy(trashedAt = null))
    }

    suspend fun permanentDelete(contactId: String) {
        dao.deleteInteractionsForContacts(listOf(contactId))
        dao.deleteRemindersForContacts(listOf(contactId))
        dao.deleteContactById(contactId)
    }

    suspend fun emptyTrash(trashedIds: List<String>) {
        if (trashedIds.isNotEmpty()) {
            dao.deleteInteractionsForContacts(trashedIds)
            dao.deleteRemindersForContacts(trashedIds)
        }
        dao.emptyTrash()
    }

    suspend fun bulkStar(ids: List<String>) {
        val now = Instant.now().toString()
        for (id in ids) {
            val existing = dao.getContactById(id)?.toModel() ?: continue
            dao.upsertContact(ContactEntity.fromModel(existing.copy(starred = true, updatedAt = now)))
        }
    }

    suspend fun bulkTrash(ids: List<String>) {
        val now = Instant.now().toString()
        for (id in ids) {
            val existing = dao.getContactById(id)?.toModel() ?: continue
            dao.upsertContact(ContactEntity.fromModel(existing.copy(trashedAt = now, updatedAt = now)))
        }
    }

    suspend fun bulkAddLabel(ids: List<String>, labelId: String) {
        val now = Instant.now().toString()
        for (id in ids) {
            val existing = dao.getContactById(id)?.toModel() ?: continue
            val nextLabels = (existing.labelIds + labelId).distinct()
            dao.upsertContact(ContactEntity.fromModel(existing.copy(labelIds = nextLabels, updatedAt = now)))
        }
    }

    suspend fun mergeContacts(primaryId: String, duplicateIds: List<String>, merged: Contact) {
        val now = Instant.now().toString()
        dao.upsertContact(
            ContactEntity.fromModel(
                merged.copy(
                    id = primaryId,
                    isOtherContact = false,
                    etag = newEtag(),
                    updatedAt = now,
                    trashedAt = null,
                ),
            ),
        )
        if (duplicateIds.isNotEmpty()) {
            dao.reassignInteractions(duplicateIds, primaryId)
            dao.reassignReminders(duplicateIds, primaryId)
            dao.deleteContactsByIds(duplicateIds)
        }
    }

    suspend fun dismissDuplicateGroup(key: String) {
        dao.insertDismissedDuplicateKey(DismissedDuplicateEntity(key))
    }

    suspend fun importContacts(items: List<Contact>, targetLabelId: String?) {
        val now = Instant.now().toString()
        val entities = items.map { c ->
            val labels = if (targetLabelId != null && targetLabelId.isNotEmpty()) {
                (c.labelIds + targetLabelId).distinct()
            } else {
                c.labelIds
            }
            ContactEntity.fromModel(
                c.copy(
                    id = c.id.ifEmpty { UUID.randomUUID().toString() },
                    ownerId = SeedData.OWNER_ID,
                    labelIds = labels,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
        dao.upsertContacts(entities)
    }

    suspend fun addInteraction(contactId: String, authorName: String, type: InteractionType, summary: String) {
        val interaction = Interaction(
            id = UUID.randomUUID().toString(),
            contactId = contactId,
            authorId = SeedData.OWNER_ID,
            authorName = authorName,
            type = type,
            summary = summary.trim(),
            occurredAt = Instant.now().toString(),
        )
        dao.upsertInteraction(InteractionEntity.fromModel(interaction))
    }

    suspend fun deleteInteraction(id: String) {
        dao.deleteInteractionById(id)
    }

    suspend fun addReminder(contactId: String, title: String, dueDate: String, recurrence: ReminderRecurrence) {
        val now = Instant.now().toString()
        val reminder = Reminder(
            id = UUID.randomUUID().toString(),
            contactId = contactId,
            ownerId = SeedData.OWNER_ID,
            title = title.trim(),
            dueDate = dueDate,
            completed = false,
            recurrence = recurrence,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertReminder(ReminderEntity.fromModel(reminder))
    }

    suspend fun toggleReminder(reminder: Reminder) {
        val now = Instant.now().toString()
        if (!reminder.completed && reminder.recurrence != ReminderRecurrence.NONE) {
            // Complete current occurrence and schedule next recurrence
            dao.upsertReminder(ReminderEntity.fromModel(reminder.copy(completed = true, updatedAt = now)))
            val months = when (reminder.recurrence) {
                ReminderRecurrence.MONTHLY -> 1L
                ReminderRecurrence.QUARTERLY -> 3L
                ReminderRecurrence.YEARLY -> 12L
                ReminderRecurrence.NONE -> 0L
            }
            val nextDue = FormatUtils.advanceByRecurrence(reminder.dueDate, months)
            dao.upsertReminder(
                ReminderEntity.fromModel(
                    reminder.copy(
                        id = UUID.randomUUID().toString(),
                        dueDate = nextDue,
                        completed = false,
                        createdAt = now,
                        updatedAt = now,
                    ),
                ),
            )
        } else {
            dao.upsertReminder(ReminderEntity.fromModel(reminder.copy(completed = !reminder.completed, updatedAt = now)))
        }
    }

    suspend fun snoozeReminder(reminder: Reminder, newDate: String) {
        val now = Instant.now().toString()
        dao.upsertReminder(ReminderEntity.fromModel(reminder.copy(dueDate = newDate, updatedAt = now)))
    }

    suspend fun deleteReminder(id: String) {
        dao.deleteReminderById(id)
    }

    suspend fun createLabel(name: String, color: String, isShared: Boolean, memberIds: List<String>) {
        val now = Instant.now().toString()
        val label = ContactLabel(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            color = color,
            ownerId = SeedData.OWNER_ID,
            isShared = isShared,
            memberIds = if (isShared) (memberIds + SeedData.OWNER_ID).distinct() else listOf(SeedData.OWNER_ID),
            updatedAt = now,
        )
        dao.upsertLabel(ContactLabelEntity.fromModel(label))
    }

    suspend fun updateLabel(label: ContactLabel) {
        dao.upsertLabel(ContactLabelEntity.fromModel(label.copy(updatedAt = Instant.now().toString())))
    }

    suspend fun deleteLabel(labelId: String, allContacts: List<Contact>) {
        dao.deleteLabelById(labelId)
        val now = Instant.now().toString()
        for (c in allContacts) {
            if (labelId in c.labelIds) {
                dao.upsertContact(
                    ContactEntity.fromModel(
                        c.copy(labelIds = c.labelIds.filterNot { it == labelId }, updatedAt = now),
                    ),
                )
            }
        }
    }

    suspend fun addMember(name: String, email: String) {
        val colors = listOf("#0B57D0", "#0F766E", "#146C2E", "#B06000", "#6D28D9", "#BE185D")
        val member = WorkspaceMember(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            email = email.trim().lowercase(),
            role = UserRole.MEMBER,
            avatarColor = colors.random(),
            createdAt = Instant.now().toString(),
        )
        dao.upsertMember(WorkspaceMemberEntity.fromModel(member))
    }
}
