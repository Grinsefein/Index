package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AddressValue
import com.example.data.model.AnniversaryValue
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.Interaction
import com.example.data.model.InteractionType
import com.example.data.model.LabeledValue
import com.example.data.model.Reminder
import com.example.data.model.ReminderRecurrence
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceMember
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

@Entity(tableName = "workspace_members")
data class WorkspaceMemberEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val role: String,
    val avatarColor: String,
    val createdAt: String,
) {
    fun toModel(): WorkspaceMember = WorkspaceMember(
        id = id,
        name = name,
        email = email,
        role = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.MEMBER),
        avatarColor = avatarColor,
        createdAt = createdAt,
    )

    companion object {
        fun fromModel(m: WorkspaceMember): WorkspaceMemberEntity = WorkspaceMemberEntity(
            id = m.id,
            name = m.name,
            email = m.email,
            role = m.role.name,
            avatarColor = m.avatarColor,
            createdAt = m.createdAt,
        )
    }
}

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val firstName: String,
    val lastName: String,
    val phoneticFirstName: String = "",
    val phoneticLastName: String = "",
    val nickname: String,
    val organization: String,
    val department: String = "",
    val jobTitle: String,
    val phonesJson: String,
    val emailsJson: String,
    val addressesJson: String,
    val websitesJson: String,
    val birthday: String,
    val anniversariesJson: String,
    val relationshipsJson: String = "[]",
    val customFieldsJson: String = "[]",
    val notes: String,
    val labelIdsJson: String,
    val starred: Boolean,
    val photoUrl: String,
    val avatarColor: String,
    val isOtherContact: Boolean = false,
    val isSelfProfile: Boolean = false,
    val etag: String = "",
    val trashedAt: String?,
    val createdAt: String,
    val updatedAt: String,
) {
    fun toModel(): Contact = Contact(
        id = id,
        ownerId = ownerId,
        firstName = firstName,
        lastName = lastName,
        phoneticFirstName = phoneticFirstName,
        phoneticLastName = phoneticLastName,
        nickname = nickname,
        organization = organization,
        department = department,
        jobTitle = jobTitle,
        phones = runCatching { json.decodeFromString<List<LabeledValue>>(phonesJson) }.getOrDefault(emptyList()),
        emails = runCatching { json.decodeFromString<List<LabeledValue>>(emailsJson) }.getOrDefault(emptyList()),
        addresses = runCatching { json.decodeFromString<List<AddressValue>>(addressesJson) }.getOrDefault(emptyList()),
        websites = runCatching { json.decodeFromString<List<LabeledValue>>(websitesJson) }.getOrDefault(emptyList()),
        birthday = birthday,
        anniversaries = runCatching { json.decodeFromString<List<AnniversaryValue>>(anniversariesJson) }.getOrDefault(emptyList()),
        relationships = runCatching { json.decodeFromString<List<LabeledValue>>(relationshipsJson) }.getOrDefault(emptyList()),
        customFields = runCatching { json.decodeFromString<List<LabeledValue>>(customFieldsJson) }.getOrDefault(emptyList()),
        notes = notes,
        labelIds = runCatching { json.decodeFromString<List<String>>(labelIdsJson) }.getOrDefault(emptyList()),
        starred = starred,
        photoUrl = photoUrl,
        avatarColor = avatarColor,
        isOtherContact = isOtherContact,
        isSelfProfile = isSelfProfile,
        etag = etag,
        trashedAt = trashedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromModel(c: Contact): ContactEntity = ContactEntity(
            id = c.id,
            ownerId = c.ownerId,
            firstName = c.firstName,
            lastName = c.lastName,
            phoneticFirstName = c.phoneticFirstName,
            phoneticLastName = c.phoneticLastName,
            nickname = c.nickname,
            organization = c.organization,
            department = c.department,
            jobTitle = c.jobTitle,
            phonesJson = json.encodeToString(c.phones),
            emailsJson = json.encodeToString(c.emails),
            addressesJson = json.encodeToString(c.addresses),
            websitesJson = json.encodeToString(c.websites),
            birthday = c.birthday,
            anniversariesJson = json.encodeToString(c.anniversaries),
            relationshipsJson = json.encodeToString(c.relationships),
            customFieldsJson = json.encodeToString(c.customFields),
            notes = c.notes,
            labelIdsJson = json.encodeToString(c.labelIds),
            starred = c.starred,
            photoUrl = c.photoUrl,
            avatarColor = c.avatarColor,
            isOtherContact = c.isOtherContact,
            isSelfProfile = c.isSelfProfile,
            etag = c.etag,
            trashedAt = c.trashedAt,
            createdAt = c.createdAt,
            updatedAt = c.updatedAt,
        )
    }
}

@Entity(tableName = "contact_labels")
data class ContactLabelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: String,
    val ownerId: String,
    val isShared: Boolean,
    val memberIdsJson: String,
    val updatedAt: String,
) {
    fun toModel(): ContactLabel = ContactLabel(
        id = id,
        name = name,
        color = color,
        ownerId = ownerId,
        isShared = isShared,
        memberIds = runCatching { json.decodeFromString<List<String>>(memberIdsJson) }.getOrDefault(emptyList()),
        updatedAt = updatedAt,
    )

    companion object {
        fun fromModel(l: ContactLabel): ContactLabelEntity = ContactLabelEntity(
            id = l.id,
            name = l.name,
            color = l.color,
            ownerId = l.ownerId,
            isShared = l.isShared,
            memberIdsJson = json.encodeToString(l.memberIds),
            updatedAt = l.updatedAt,
        )
    }
}

@Entity(tableName = "interactions")
data class InteractionEntity(
    @PrimaryKey val id: String,
    val contactId: String,
    val authorId: String,
    val authorName: String,
    val type: String,
    val summary: String,
    val occurredAt: String,
) {
    fun toModel(): Interaction = Interaction(
        id = id,
        contactId = contactId,
        authorId = authorId,
        authorName = authorName,
        type = runCatching { InteractionType.valueOf(type) }.getOrDefault(InteractionType.NOTE),
        summary = summary,
        occurredAt = occurredAt,
    )

    companion object {
        fun fromModel(i: Interaction): InteractionEntity = InteractionEntity(
            id = i.id,
            contactId = i.contactId,
            authorId = i.authorId,
            authorName = i.authorName,
            type = i.type.name,
            summary = i.summary,
            occurredAt = i.occurredAt,
        )
    }
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val contactId: String,
    val ownerId: String,
    val title: String,
    val dueDate: String,
    val completed: Boolean,
    val recurrence: String,
    val createdAt: String,
    val updatedAt: String,
) {
    fun toModel(): Reminder = Reminder(
        id = id,
        contactId = contactId,
        ownerId = ownerId,
        title = title,
        dueDate = dueDate,
        completed = completed,
        recurrence = runCatching { ReminderRecurrence.valueOf(recurrence) }.getOrDefault(ReminderRecurrence.NONE),
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromModel(r: Reminder): ReminderEntity = ReminderEntity(
            id = r.id,
            contactId = r.contactId,
            ownerId = r.ownerId,
            title = r.title,
            dueDate = r.dueDate,
            completed = r.completed,
            recurrence = r.recurrence.name,
            createdAt = r.createdAt,
            updatedAt = r.updatedAt,
        )
    }
}

@Entity(tableName = "dismissed_duplicates")
data class DismissedDuplicateEntity(
    @PrimaryKey val key: String,
)
