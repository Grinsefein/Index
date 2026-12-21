package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KinbookDao {
    // Members
    @Query("SELECT * FROM workspace_members ORDER BY createdAt ASC")
    fun observeMembers(): Flow<List<WorkspaceMemberEntity>>

    @Query("SELECT COUNT(*) FROM workspace_members")
    suspend fun memberCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: WorkspaceMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<WorkspaceMemberEntity>)

    // Contacts
    @Query("SELECT * FROM contacts")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts")
    suspend fun getAllContacts(): List<ContactEntity>

    @Query("SELECT COUNT(*) FROM contacts")
    suspend fun contactCount(): Int

    @Query("SELECT * FROM contacts WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: String): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(contact: ContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContacts(contacts: List<ContactEntity>)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteContactById(id: String)

    @Query("DELETE FROM contacts WHERE trashedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM contacts WHERE id IN (:ids)")
    suspend fun deleteContactsByIds(ids: List<String>)

    // Labels
    @Query("SELECT * FROM contact_labels ORDER BY name ASC")
    fun observeLabels(): Flow<List<ContactLabelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLabel(label: ContactLabelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLabels(labels: List<ContactLabelEntity>)

    @Query("DELETE FROM contact_labels WHERE id = :id")
    suspend fun deleteLabelById(id: String)

    // Interactions
    @Query("SELECT * FROM interactions ORDER BY occurredAt DESC")
    fun observeInteractions(): Flow<List<InteractionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInteraction(interaction: InteractionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInteractions(interactions: List<InteractionEntity>)

    @Query("DELETE FROM interactions WHERE id = :id")
    suspend fun deleteInteractionById(id: String)

    @Query("UPDATE interactions SET contactId = :targetId WHERE contactId IN (:sourceIds)")
    suspend fun reassignInteractions(sourceIds: List<String>, targetId: String)

    @Query("DELETE FROM interactions WHERE contactId IN (:contactIds)")
    suspend fun deleteInteractionsForContacts(contactIds: List<String>)

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY dueDate ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminders(reminders: List<ReminderEntity>)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: String)

    @Query("UPDATE reminders SET contactId = :targetId WHERE contactId IN (:sourceIds)")
    suspend fun reassignReminders(sourceIds: List<String>, targetId: String)

    @Query("DELETE FROM reminders WHERE contactId IN (:contactIds)")
    suspend fun deleteRemindersForContacts(contactIds: List<String>)

    // Dismissed duplicates
    @Query("SELECT `key` FROM dismissed_duplicates")
    fun observeDismissedDuplicateKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDismissedDuplicateKey(entity: DismissedDuplicateEntity)
}
