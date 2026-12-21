package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AddressValue
import com.example.data.model.AnniversaryValue
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.LabeledValue
import com.example.data.seed.SeedData
import com.example.domain.FormatUtils
import com.example.ui.components.AvatarShape
import com.example.ui.components.AvatarView
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.parseHexColor
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactEditorSheet(
    initial: Contact?,
    labels: List<ContactLabel>,
    defaultLabelId: String?,
    onDismiss: () -> Unit,
    onSave: (Contact) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var firstName by remember { mutableStateOf(initial?.firstName.orEmpty()) }
    var lastName by remember { mutableStateOf(initial?.lastName.orEmpty()) }
    var phoneticFirstName by remember { mutableStateOf(initial?.phoneticFirstName.orEmpty()) }
    var phoneticLastName by remember { mutableStateOf(initial?.phoneticLastName.orEmpty()) }
    var nickname by remember { mutableStateOf(initial?.nickname.orEmpty()) }
    var organization by remember { mutableStateOf(initial?.organization.orEmpty()) }
    var department by remember { mutableStateOf(initial?.department.orEmpty()) }
    var jobTitle by remember { mutableStateOf(initial?.jobTitle.orEmpty()) }
    var birthday by remember { mutableStateOf(initial?.birthday.orEmpty()) }
    var omitBirthdayYear by remember { mutableStateOf(initial?.birthday?.startsWith("--") == true) }
    var anniversaryDate by remember { mutableStateOf(initial?.anniversaries?.firstOrNull()?.date.orEmpty()) }
    var anniversaryLabel by remember { mutableStateOf(initial?.anniversaries?.firstOrNull()?.label ?: "Anniversary") }
    var street by remember { mutableStateOf(initial?.addresses?.firstOrNull()?.street.orEmpty()) }
    var city by remember { mutableStateOf(initial?.addresses?.firstOrNull()?.city.orEmpty()) }
    var postalCode by remember { mutableStateOf(initial?.addresses?.firstOrNull()?.postalCode.orEmpty()) }
    var country by remember { mutableStateOf(initial?.addresses?.firstOrNull()?.country.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var avatarColor by remember { mutableStateOf(initial?.avatarColor ?: AvatarPalette.first()) }
    var photoUrl by remember { mutableStateOf(initial?.photoUrl.orEmpty()) }
    var starred by remember { mutableStateOf(initial?.starred ?: false) }
    var selectedLabelIds by remember {
        mutableStateOf(
            initial?.labelIds?.toSet() ?: defaultLabelId?.let { setOf(it) } ?: emptySet(),
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val phones = remember {
        mutableStateListOf<LabeledValue>().apply {
            if (!initial?.phones.isNullOrEmpty()) addAll(initial.phones)
            else add(LabeledValue(UUID.randomUUID().toString(), "Mobile", ""))
        }
    }
    val emails = remember {
        mutableStateListOf<LabeledValue>().apply {
            if (!initial?.emails.isNullOrEmpty()) addAll(initial.emails)
            else add(LabeledValue(UUID.randomUUID().toString(), "Work", ""))
        }
    }
    val websites = remember {
        mutableStateListOf<LabeledValue>().apply {
            if (!initial?.websites.isNullOrEmpty()) addAll(initial.websites)
        }
    }
    val relationships = remember {
        mutableStateListOf<LabeledValue>().apply {
            if (!initial?.relationships.isNullOrEmpty()) addAll(initial.relationships)
        }
    }
    val customFields = remember {
        mutableStateListOf<LabeledValue>().apply {
            if (!initial?.customFields.isNullOrEmpty()) addAll(initial.customFields)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            photoUrl = uri.toString()
        }
    }

    var showDiscardDialog by remember { mutableStateOf(false) }

    fun hasChanges(): Boolean =
        firstName != initial?.firstName.orEmpty() ||
            lastName != initial?.lastName.orEmpty() ||
            phoneticFirstName != initial?.phoneticFirstName.orEmpty() ||
            phoneticLastName != initial?.phoneticLastName.orEmpty() ||
            nickname != initial?.nickname.orEmpty() ||
            organization != initial?.organization.orEmpty() ||
            department != initial?.department.orEmpty() ||
            jobTitle != initial?.jobTitle.orEmpty() ||
            birthday != initial?.birthday.orEmpty() ||
            notes != initial?.notes.orEmpty() ||
            street != initial?.addresses?.firstOrNull()?.street.orEmpty() ||
            city != initial?.addresses?.firstOrNull()?.city.orEmpty() ||
            phones.map { it.value.trim() }.filter { it.isNotEmpty() } != initial?.phones?.map { it.value.trim() }.orEmpty() ||
            emails.map { it.value.trim() }.filter { it.isNotEmpty() } != initial?.emails?.map { it.value.trim() }.orEmpty()

    fun requestDismiss() {
        if (hasChanges()) showDiscardDialog = true else onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = ::requestDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (initial != null) "Edit contact" else "Create contact",
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = ::requestDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close editor")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable fields
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Avatar picker + accent swatches
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .testTag("editor_pick_photo_btn"),
                    ) {
                        val previewName = "$firstName $lastName".trim().ifEmpty { organization.ifEmpty { "?" } }
                        AvatarView(
                            name = previewName,
                            initials = FormatUtils.initialsFromName(previewName),
                            colorHex = avatarColor,
                            photoUrl = photoUrl,
                            size = 64.dp,
                            avatarShape = AvatarShape.SQUIRCLE,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.AddAPhoto,
                                contentDescription = "Choose photo",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Avatar accent",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AvatarPalette.forEach { hex ->
                                val isSelected = hex.equals(avatarColor, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex))
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { avatarColor = hex },
                                )
                            }
                        }
                    }
                }

                // Name & Organization
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("First name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).testTag("editor_first_name"),
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Last name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).testTag("editor_last_name"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phoneticFirstName,
                        onValueChange = { phoneticFirstName = it },
                        label = { Text("Phonetic first") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = phoneticLastName,
                        onValueChange = { phoneticLastName = it },
                        label = { Text("Phonetic last") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = organization,
                        onValueChange = { organization = it },
                        label = { Text("Organization") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text("Department") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = jobTitle,
                        onValueChange = { jobTitle = it },
                        label = { Text("Job title") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("Nickname") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Phones
                SectionHeaderWithAdd(
                    title = "Phone numbers",
                    addLabel = "Add phone",
                    onAdd = { phones.add(LabeledValue(UUID.randomUUID().toString(), "Work", "")) },
                )
                phones.forEachIndexed { idx, phone ->
                    LabeledFieldRow(
                        value = phone.value,
                        label = phone.label,
                        placeholder = "+1 555 0100",
                        options = listOf("Mobile", "Work", "Home", "Other"),
                        canRemove = phones.size > 1,
                        onValueChange = { phones[idx] = phone.copy(value = it) },
                        onLabelChange = { phones[idx] = phone.copy(label = it) },
                        onRemove = { phones.removeAt(idx) },
                    )
                }

                // Emails
                SectionHeaderWithAdd(
                    title = "Email addresses",
                    addLabel = "Add email",
                    onAdd = { emails.add(LabeledValue(UUID.randomUUID().toString(), "Home", "")) },
                )
                emails.forEachIndexed { idx, email ->
                    LabeledFieldRow(
                        value = email.value,
                        label = email.label,
                        placeholder = "name@example.com",
                        options = listOf("Work", "Home", "Personal", "Other"),
                        canRemove = emails.size > 1,
                        onValueChange = { emails[idx] = email.copy(value = it) },
                        onLabelChange = { emails[idx] = email.copy(label = it) },
                        onRemove = { emails.removeAt(idx) },
                    )
                }

                // Dates
                Text("Significant dates", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val parsed = FormatUtils.parseMilestoneDate(birthday)
                            val yInit = parsed?.year ?: 1995
                            val mInit = (parsed?.month ?: 1) - 1
                            val dInit = parsed?.day ?: 1
                            DatePickerDialog(
                                context,
                                { _, y, m, day ->
                                    val mm = (m + 1).toString().padStart(2, '0')
                                    val dd = day.toString().padStart(2, '0')
                                    birthday = if (omitBirthdayYear) "--$mm-$dd" else "$y-$mm-$dd"
                                },
                                yInit,
                                mInit,
                                dInit,
                            ).show()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (birthday.isNotBlank()) "Bday: ${FormatUtils.formatShortDate(birthday)}" else "Set birthday")
                    }
                    OutlinedButton(
                        onClick = {
                            val d = runCatching { LocalDate.parse(anniversaryDate) }.getOrDefault(LocalDate.now())
                            DatePickerDialog(
                                context,
                                { _, y, m, day -> anniversaryDate = LocalDate.of(y, m + 1, day).toString() },
                                d.year,
                                d.monthValue - 1,
                                d.dayOfMonth,
                            ).show()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (anniversaryDate.isNotBlank()) FormatUtils.formatShortDate(anniversaryDate) else "Milestone date")
                    }
                }
                if (birthday.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = !omitBirthdayYear
                                omitBirthdayYear = next
                                val parsed = FormatUtils.parseMilestoneDate(birthday)
                                if (parsed != null) {
                                    val mm = parsed.month.toString().padStart(2, '0')
                                    val dd = parsed.day.toString().padStart(2, '0')
                                    birthday = if (next) "--$mm-$dd" else "${parsed.year ?: 1995}-$mm-$dd"
                                }
                            },
                    ) {
                        Checkbox(
                            checked = omitBirthdayYear,
                            onCheckedChange = { next ->
                                omitBirthdayYear = next
                                val parsed = FormatUtils.parseMilestoneDate(birthday)
                                if (parsed != null) {
                                    val mm = parsed.month.toString().padStart(2, '0')
                                    val dd = parsed.day.toString().padStart(2, '0')
                                    birthday = if (next) "--$mm-$dd" else "${parsed.year ?: 1995}-$mm-$dd"
                                }
                            },
                        )
                        Text("Omit birth year (store as --MM-DD)", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (anniversaryDate.isNotBlank()) {
                    OutlinedTextField(
                        value = anniversaryLabel,
                        onValueChange = { anniversaryLabel = it },
                        label = { Text("Milestone label") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Websites
                SectionHeaderWithAdd(
                    title = "Websites",
                    addLabel = "Add URL",
                    onAdd = { websites.add(LabeledValue(UUID.randomUUID().toString(), "Website", "")) },
                )
                websites.forEachIndexed { idx, w ->
                    LabeledFieldRow(
                        value = w.value,
                        label = w.label,
                        placeholder = "https://example.com",
                        options = listOf("Website", "Work", "Portfolio", "Blog", "Other"),
                        canRemove = true,
                        onValueChange = { websites[idx] = w.copy(value = it) },
                        onLabelChange = { websites[idx] = w.copy(label = it) },
                        onRemove = { websites.removeAt(idx) },
                    )
                }

                // Relationships
                SectionHeaderWithAdd(
                    title = "Relationships",
                    addLabel = "Add relation",
                    onAdd = { relationships.add(LabeledValue(UUID.randomUUID().toString(), "Partner", "")) },
                )
                relationships.forEachIndexed { idx, rel ->
                    LabeledFieldRow(
                        value = rel.value,
                        label = rel.label,
                        placeholder = "Person's name",
                        options = listOf("Partner", "Spouse", "Parent", "Child", "Sibling", "Assistant", "Manager", "Friend"),
                        canRemove = true,
                        onValueChange = { relationships[idx] = rel.copy(value = it) },
                        onLabelChange = { relationships[idx] = rel.copy(label = it) },
                        onRemove = { relationships.removeAt(idx) },
                    )
                }

                // Custom fields
                SectionHeaderWithAdd(
                    title = "Custom fields",
                    addLabel = "Add field",
                    onAdd = { customFields.add(LabeledValue(UUID.randomUUID().toString(), "", "")) },
                )
                customFields.forEachIndexed { idx, cf ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = cf.label,
                            onValueChange = { customFields[idx] = cf.copy(label = it) },
                            placeholder = { Text("Label") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(0.42f),
                        )
                        OutlinedTextField(
                            value = cf.value,
                            onValueChange = { customFields[idx] = cf.copy(value = it) },
                            placeholder = { Text("Value") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(0.58f),
                        )
                        IconButton(onClick = { customFields.removeAt(idx) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove custom field", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Address
                Text("Address", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it },
                    label = { Text("Street address") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = postalCode,
                        onValueChange = { postalCode = it },
                        label = { Text("Postal code") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Labels
                if (labels.isNotEmpty()) {
                    Text("Labels", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        labels.forEach { label ->
                            val active = label.id in selectedLabelIds
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        selectedLabelIds = if (active) selectedLabelIds - label.id else selectedLabelIds + label.id
                                    },
                            ) {
                                Text(
                                    text = if (label.isShared) "${label.name} (Shared)" else label.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    placeholder = { Text("Preferences, how you met, or upcoming topics…") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Pin to favorites
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { starred = !starred }
                        .padding(vertical = 4.dp),
                ) {
                    Checkbox(checked = starred, onCheckedChange = { starred = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Pin to Favorites", style = MaterialTheme.typography.bodyMedium)
                }

                errorMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            // Sticky footer actions
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = ::requestDismiss) {
                    Text("Cancel")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val cleanPhones = phones.filter { it.value.isNotBlank() }
                        val cleanEmails = emails.filter { it.value.isNotBlank() }
                        if (firstName.isBlank() && lastName.isBlank() && organization.isBlank() && cleanPhones.isEmpty() && cleanEmails.isEmpty()) {
                            errorMessage = "Enter at least a name, organization, phone number, or email."
                            return@Button
                        }
                        val addresses = if (street.isNotBlank() || city.isNotBlank() || postalCode.isNotBlank() || country.isNotBlank()) {
                            listOf(
                                AddressValue(
                                    id = initial?.addresses?.firstOrNull()?.id ?: UUID.randomUUID().toString(),
                                    label = initial?.addresses?.firstOrNull()?.label ?: "Home",
                                    street = street.trim(),
                                    city = city.trim(),
                                    region = initial?.addresses?.firstOrNull()?.region.orEmpty(),
                                    postalCode = postalCode.trim(),
                                    country = country.trim(),
                                ),
                            )
                        } else emptyList()

                        val anniversaries = if (anniversaryDate.isNotBlank()) {
                            listOf(
                                AnniversaryValue(
                                    id = initial?.anniversaries?.firstOrNull()?.id ?: UUID.randomUUID().toString(),
                                    label = anniversaryLabel.trim().ifEmpty { "Anniversary" },
                                    date = anniversaryDate.trim(),
                                ),
                            )
                        } else emptyList()

                        onSave(
                            Contact(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                ownerId = initial?.ownerId ?: SeedData.OWNER_ID,
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                phoneticFirstName = phoneticFirstName.trim(),
                                phoneticLastName = phoneticLastName.trim(),
                                nickname = nickname.trim(),
                                organization = organization.trim(),
                                department = department.trim(),
                                jobTitle = jobTitle.trim(),
                                phones = cleanPhones,
                                emails = cleanEmails,
                                addresses = addresses,
                                websites = websites.filter { it.value.isNotBlank() },
                                birthday = birthday.trim(),
                                anniversaries = anniversaries,
                                relationships = relationships.filter { it.value.isNotBlank() },
                                customFields = customFields.filter { it.value.isNotBlank() || it.label.isNotBlank() }
                                    .map { it.copy(label = it.label.trim().ifEmpty { "Custom" }, value = it.value.trim()) },
                                notes = notes.trim(),
                                labelIds = selectedLabelIds.toList(),
                                starred = starred,
                                isOtherContact = initial?.isOtherContact ?: false,
                                isSelfProfile = initial?.isSelfProfile ?: false,
                                photoUrl = photoUrl,
                                avatarColor = avatarColor,
                                etag = initial?.etag.orEmpty(),
                                trashedAt = initial?.trashedAt,
                                createdAt = initial?.createdAt.orEmpty(),
                                updatedAt = initial?.updatedAt.orEmpty(),
                            ),
                        )
                        onDismiss()
                    },
                    modifier = Modifier.testTag("editor_save_btn"),
                ) {
                    Text("Save contact")
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved edits for this contact. Do you want to discard them?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    },
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            },
        )
    }
}

@Composable
private fun SectionHeaderWithAdd(
    title: String,
    addLabel: String,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = onAdd, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(addLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun LabeledFieldRow(
    value: String,
    label: String,
    placeholder: String,
    options: List<String>,
    canRemove: Boolean,
    onValueChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onLabelChange(option)
                            expanded = false
                        },
                    )
                }
            }
        }
        if (canRemove) {
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Remove field",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
