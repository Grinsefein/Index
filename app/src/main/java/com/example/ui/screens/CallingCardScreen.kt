package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Contact
import com.example.domain.FormatUtils
import com.example.domain.VCardCsvCodec
import com.example.ui.components.AvatarShape
import com.example.ui.components.ContactAvatar
import com.example.ui.util.ActionIntents

@Composable
fun CallingCardScreen(
    selfProfile: Contact?,
    onBack: () -> Unit,
    onEditProfile: (Contact?) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val includeName = remember(selfProfile?.id) { mutableStateMapOf("org" to true, "bday" to false) }
    val selectedPhones = remember(selfProfile?.id, selfProfile?.phones) {
        mutableStateMapOf<String, Boolean>().apply {
            selfProfile?.phones?.forEachIndexed { idx, p -> put(p.id, idx == 0) }
        }
    }
    val selectedEmails = remember(selfProfile?.id, selfProfile?.emails) {
        mutableStateMapOf<String, Boolean>().apply {
            selfProfile?.emails?.forEachIndexed { idx, e -> put(e.id, idx == 0) }
        }
    }
    val selectedAddresses = remember(selfProfile?.id, selfProfile?.addresses) {
        mutableStateMapOf<String, Boolean>().apply {
            selfProfile?.addresses?.forEach { a -> put(a.id, false) }
        }
    }
    val selectedWebsites = remember(selfProfile?.id, selfProfile?.websites) {
        mutableStateMapOf<String, Boolean>().apply {
            selfProfile?.websites?.forEach { w -> put(w.id, true) }
        }
    }
    val selectedCustom = remember(selfProfile?.id, selfProfile?.customFields) {
        mutableStateMapOf<String, Boolean>().apply {
            selfProfile?.customFields?.forEach { c -> put(c.id, true) }
        }
    }

    fun filteredContact(profile: Contact): Contact {
        val incOrg = includeName["org"] == true
        val incBday = includeName["bday"] == true
        return profile.copy(
            organization = if (incOrg) profile.organization else "",
            department = if (incOrg) profile.department else "",
            jobTitle = if (incOrg) profile.jobTitle else "",
            birthday = if (incBday) profile.birthday else "",
            phones = profile.phones.filter { selectedPhones[it.id] == true },
            emails = profile.emails.filter { selectedEmails[it.id] == true },
            addresses = profile.addresses.filter { selectedAddresses[it.id] == true },
            websites = profile.websites.filter { selectedWebsites[it.id] == true },
            customFields = profile.customFields.filter { selectedCustom[it.id] == true },
            notes = "",
        )
    }

    fun buildPlainTextSummary(c: Contact): String = buildString {
        appendLine(FormatUtils.getDisplayName(c))
        val roleOrg = listOf(c.jobTitle, c.department, c.organization).filter { it.isNotBlank() }.joinToString(" · ")
        if (roleOrg.isNotEmpty()) appendLine(roleOrg)
        c.phones.forEach { appendLine("${it.label}: ${it.value}") }
        c.emails.forEach { appendLine("${it.label}: ${it.value}") }
        c.websites.forEach { appendLine("${it.label}: ${it.value}") }
        c.addresses.forEach { a ->
            val fmt = listOf(a.street, a.city, a.region, a.postalCode, a.country).filter { it.isNotBlank() }.joinToString(", ")
            if (fmt.isNotEmpty()) appendLine("${a.label}: $fmt")
        }
        if (c.birthday.isNotBlank()) appendLine("Birthday: ${FormatUtils.formatShortDate(c.birthday)}")
        c.customFields.forEach { appendLine("${it.label}: ${it.value}") }
    }.trim()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("calling_card_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Your info", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Calling card with selective field sharing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selfProfile != null) {
                IconButton(
                    onClick = { onEditProfile(selfProfile) },
                    modifier = Modifier.testTag("calling_card_edit"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit calling card")
                }
            }
        }

        if (selfProfile == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Create your calling card", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Set up your own contact card so you can choose which details to share as a .vcf file or plain text.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = { onEditProfile(null) }) {
                    Text("Set up your info")
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero preview
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ContactAvatar(
                            contact = selfProfile,
                            size = 92.dp,
                            avatarShape = AvatarShape.SQUIRCLE,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = FormatUtils.getDisplayName(selfProfile),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                        val subtitle = listOf(selfProfile.jobTitle, selfProfile.department, selfProfile.organization)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (subtitle.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Field selection toggles
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Filled.VpnKey,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text("Choose fields to share", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Unchecked details are stripped from the shared .vcf and text.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))

                        if (selfProfile.organization.isNotBlank() || selfProfile.jobTitle.isNotBlank()) {
                            val label = listOf(selfProfile.jobTitle, selfProfile.department, selfProfile.organization)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            ToggleFieldRow(
                                title = "Work & role",
                                value = label,
                                checked = includeName["org"] == true,
                                onToggle = { includeName["org"] = !(includeName["org"] ?: false) },
                            )
                        }
                        selfProfile.phones.forEach { p ->
                            ToggleFieldRow(
                                title = "${p.label} phone",
                                value = p.value,
                                checked = selectedPhones[p.id] == true,
                                onToggle = { selectedPhones[p.id] = !(selectedPhones[p.id] ?: false) },
                            )
                        }
                        selfProfile.emails.forEach { e ->
                            ToggleFieldRow(
                                title = "${e.label} email",
                                value = e.value,
                                checked = selectedEmails[e.id] == true,
                                onToggle = { selectedEmails[e.id] = !(selectedEmails[e.id] ?: false) },
                            )
                        }
                        selfProfile.addresses.forEach { a ->
                            val fmt = listOf(a.street, a.city, a.postalCode, a.country).filter { it.isNotBlank() }.joinToString(", ")
                            ToggleFieldRow(
                                title = "${a.label} address",
                                value = fmt,
                                checked = selectedAddresses[a.id] == true,
                                onToggle = { selectedAddresses[a.id] = !(selectedAddresses[a.id] ?: false) },
                            )
                        }
                        selfProfile.websites.forEach { w ->
                            ToggleFieldRow(
                                title = w.label,
                                value = w.value,
                                checked = selectedWebsites[w.id] == true,
                                onToggle = { selectedWebsites[w.id] = !(selectedWebsites[w.id] ?: false) },
                            )
                        }
                        if (selfProfile.birthday.isNotBlank()) {
                            ToggleFieldRow(
                                title = "Birthday",
                                value = FormatUtils.formatShortDate(selfProfile.birthday),
                                checked = includeName["bday"] == true,
                                onToggle = { includeName["bday"] = !(includeName["bday"] ?: false) },
                            )
                        }
                        selfProfile.customFields.forEach { c ->
                            ToggleFieldRow(
                                title = c.label,
                                value = c.value,
                                checked = selectedCustom[c.id] == true,
                                onToggle = { selectedCustom[c.id] = !(selectedCustom[c.id] ?: false) },
                            )
                        }
                    }
                }
            }

            // Share actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val filtered = filteredContact(selfProfile)
                            val vcf = VCardCsvCodec.exportContactsToVCard(listOf(filtered))
                            val slug = FormatUtils.getDisplayName(selfProfile)
                                .lowercase()
                                .replace(Regex("[^a-z0-9]+"), "-")
                                .trim('-')
                                .ifEmpty { "calling-card" }
                            if (!ActionIntents.shareTextFile(context, "$slug.vcf", vcf, "text/vcard")) {
                                onNotify("Could not open share sheet.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("calling_card_share_vcf"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share .vcf")
                    }
                    FilledTonalButton(
                        onClick = {
                            val filtered = filteredContact(selfProfile)
                            val text = buildPlainTextSummary(filtered)
                            if (!ActionIntents.sharePlainText(context, FormatUtils.getDisplayName(selfProfile), text)) {
                                onNotify("Could not open share sheet.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("calling_card_share_text"),
                    ) {
                        Text("Share as text")
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ToggleFieldRow(
    title: String,
    value: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
