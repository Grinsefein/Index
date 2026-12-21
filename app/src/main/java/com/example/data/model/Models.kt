package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class UserRole {
    ADMIN,
    MEMBER,
}

@Serializable
data class WorkspaceMember(
    val id: String,
    val name: String,
    val email: String,
    val role: UserRole,
    val avatarColor: String,
    val createdAt: String,
)

@Serializable
data class LabeledValue(
    val id: String,
    val label: String,
    val value: String,
)

@Serializable
data class AddressValue(
    val id: String,
    val label: String,
    val street: String = "",
    val city: String = "",
    val region: String = "",
    val postalCode: String = "",
    val country: String = "",
)

@Serializable
data class AnniversaryValue(
    val id: String,
    val label: String,
    val date: String, // YYYY-MM-DD or --MM-DD
)

@Serializable
data class Contact(
    val id: String,
    val ownerId: String,
    val firstName: String = "",
    val lastName: String = "",
    val phoneticFirstName: String = "",
    val phoneticLastName: String = "",
    val nickname: String = "",
    val organization: String = "",
    val department: String = "",
    val jobTitle: String = "",
    val phones: List<LabeledValue> = emptyList(),
    val emails: List<LabeledValue> = emptyList(),
    val addresses: List<AddressValue> = emptyList(),
    val websites: List<LabeledValue> = emptyList(),
    val birthday: String = "", // YYYY-MM-DD or --MM-DD or ""
    val anniversaries: List<AnniversaryValue> = emptyList(),
    val relationships: List<LabeledValue> = emptyList(), // e.g. Partner, Parent, Assistant
    val customFields: List<LabeledValue> = emptyList(), // Key/label + value separated from notes
    val notes: String = "",
    val labelIds: List<String> = emptyList(),
    val starred: Boolean = false,
    val photoUrl: String = "", // "res:avatar_elena_rostova", content URI, or ""
    val avatarColor: String = "#0B57D0",
    val isOtherContact: Boolean = false, // Separated "Other Contacts" bucket
    val isSelfProfile: Boolean = false, // "Your info" / Calling Card
    val etag: String = "", // CardDAV-style revision token updated on every write
    val trashedAt: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class ContactLabel(
    val id: String,
    val name: String,
    val color: String,
    val ownerId: String,
    val isShared: Boolean,
    val memberIds: List<String>,
    val updatedAt: String,
)

@Serializable
enum class InteractionType(val displayName: String) {
    CALL("Call"),
    EMAIL("Email"),
    MESSAGE("Message"),
    MEETING("Meeting"),
    NOTE("Note"),
}

@Serializable
data class Interaction(
    val id: String,
    val contactId: String,
    val authorId: String,
    val authorName: String,
    val type: InteractionType,
    val summary: String,
    val occurredAt: String,
)

@Serializable
enum class ReminderRecurrence(val displayName: String) {
    NONE("One-time"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly"),
}

@Serializable
data class Reminder(
    val id: String,
    val contactId: String,
    val ownerId: String,
    val title: String,
    val dueDate: String, // YYYY-MM-DD
    val completed: Boolean,
    val recurrence: ReminderRecurrence,
    val createdAt: String,
    val updatedAt: String,
)

enum class SortKey(val label: String) {
    FIRST_NAME("First name"),
    LAST_NAME("Last name"),
    UPDATED_AT("Recently updated"),
}

enum class MainDestination {
    CONTACTS,
    FAVORITES,
    CALENDAR,
    ORGANIZE,
}

data class DuplicateGroup(
    val key: String,
    val reason: String,
    val contacts: List<Contact>,
)

data class CleanupSuggestion(
    val id: String,
    val contact: Contact,
    val issue: String,
    val recommendation: String,
)
