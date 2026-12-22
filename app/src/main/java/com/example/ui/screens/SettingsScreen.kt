package com.example.ui.screens

import android.os.Build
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceMember
import com.example.data.sync.SelfHostedSyncConfig
import com.example.data.sync.SyncMode
import com.example.domain.FormatUtils
import com.example.ui.components.AvatarView

@Composable
fun SettingsScreen(
    currentUser: WorkspaceMember?,
    members: List<WorkspaceMember>,
    darkMode: Boolean,
    dynamicColor: Boolean = false,
    compactDensity: Boolean = false,
    contactCount: Int,
    otherContactsCount: Int,
    syncConfig: SelfHostedSyncConfig = SelfHostedSyncConfig(),
    isSyncing: Boolean = false,
    onBack: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit = {},
    onSetCompactDensity: (Boolean) -> Unit = {},
    onSaveSyncConfig: (SyncMode, String, String, String) -> Unit = { _, _, _, _ -> },
    onSyncNow: () -> Unit = {},
    onDisconnectSync: () -> Unit = {},
    onOpenCallingCard: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenExport: () -> Unit,
    onAddMember: (String, String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var mName by remember { mutableStateOf("") }
    var mEmail by remember { mutableStateOf("") }

    var selectedSyncMode by remember { mutableStateOf(syncConfig.mode) }
    var syncUrl by remember { mutableStateOf(syncConfig.serverUrl) }
    var syncUser by remember { mutableStateOf(syncConfig.username) }
    var syncSecret by remember { mutableStateOf(syncConfig.secret) }
    var showSecret by remember { mutableStateOf(false) }

    LaunchedEffect(syncConfig.mode, syncConfig.serverUrl, syncConfig.username, syncConfig.secret) {
        selectedSyncMode = syncConfig.mode
        syncUrl = syncConfig.serverUrl
        syncUser = syncConfig.username
        syncSecret = syncConfig.secret
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Manage appearance, backups, and workspace members.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Current profile card
            if (currentUser != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarView(
                                name = currentUser.name,
                                initials = FormatUtils.initialsFromName(currentUser.name),
                                colorHex = currentUser.avatarColor,
                                size = 54.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentUser.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${currentUser.email} · ${if (currentUser.role == UserRole.ADMIN) "Admin" else "Member"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(onClick = onOpenCallingCard) {
                                Text("Card", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Theme & Local Database Status
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    if (darkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Dark mode", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Switch between light and dark Material 3 surfaces",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(checked = darkMode, onCheckedChange = { onToggleDarkMode() })
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Filled.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("Dynamic color", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Adapt accent colors from your device wallpaper",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(checked = dynamicColor, onCheckedChange = onToggleDynamicColor)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Filled.ViewAgenda,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("List density", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (compactDensity) "Compact rows show more contacts" else "Comfort spacing for easy scanning",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(false to "Comfort", true to "Compact").forEach { (isCompact, label) ->
                                    val selected = compactDensity == isCompact
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = CircleShape,
                                        modifier = Modifier.clickable { onSetCompactDensity(isCompact) },
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Offline-first CardDAV storage", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$contactCount contacts · $otherContactsCount other contacts stored locally in Room SQLite with ETag revisions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "vCard 3.0 export preserves REV, CATEGORIES, RELATED, phonetic names, and custom fields.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Self-hosted sync (CardDAV / REST JSON)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (syncConfig.isConfigured) Icons.Filled.CloudSync else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (syncConfig.lastSyncError.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Self-hosted sync", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Connect your own CardDAV server or REST endpoint. No Firebase or third-party cloud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SyncMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedSyncMode == mode,
                                    onClick = { selectedSyncMode = mode },
                                    label = { Text(mode.displayName, style = MaterialTheme.typography.labelMedium) },
                                    modifier = Modifier.testTag("sync_mode_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        if (selectedSyncMode != SyncMode.LOCAL_ONLY) {
                            val isPlainHttp = syncUrl.trim().lowercase().startsWith("http://")
                            val urlLabel = if (selectedSyncMode == SyncMode.CARDDAV) {
                                "CardDAV addressbook URL"
                            } else {
                                "REST server base URL"
                            }
                            val urlPlaceholder = if (selectedSyncMode == SyncMode.CARDDAV) {
                                "https://dav.example.com/radicale/user/contacts/"
                            } else {
                                "https://kinbook.example.com"
                            }

                            OutlinedTextField(
                                value = syncUrl,
                                onValueChange = { syncUrl = it },
                                label = { Text(urlLabel) },
                                placeholder = { Text(urlPlaceholder) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("sync_url_input"),
                            )

                            if (isPlainHttp) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            "Unencrypted HTTP — prefer HTTPS, WireGuard, or Tailscale.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = syncUser,
                                onValueChange = { syncUser = it },
                                label = {
                                    Text(
                                        if (selectedSyncMode == SyncMode.CARDDAV) "Username"
                                        else "Username (optional for token)",
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("sync_username_input"),
                            )

                            OutlinedTextField(
                                value = syncSecret,
                                onValueChange = { syncSecret = it },
                                label = {
                                    Text(
                                        if (selectedSyncMode == SyncMode.CARDDAV) "App password"
                                        else "Bearer token or password",
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showSecret = !showSecret },
                                        modifier = Modifier.testTag("sync_secret_toggle"),
                                    ) {
                                        Icon(
                                            imageVector = if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showSecret) "Hide secret" else "Show secret",
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("sync_secret_input"),
                            )

                            if (syncConfig.lastSyncSummary.isNotEmpty() || syncConfig.lastSyncError.isNotEmpty() || syncConfig.lastSyncAt.isNotEmpty()) {
                                Surface(
                                    color = if (syncConfig.lastSyncError.isNotEmpty()) {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (syncConfig.lastSyncError.isNotEmpty()) {
                                            Text(
                                                syncConfig.lastSyncError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                        if (syncConfig.lastSyncSummary.isNotEmpty()) {
                                            Text(
                                                syncConfig.lastSyncSummary,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        if (syncConfig.lastSyncAt.isNotEmpty()) {
                                            val rel = FormatUtils.formatRelativeTimestamp(syncConfig.lastSyncAt)
                                            if (rel.isNotEmpty()) {
                                                Text(
                                                    "Last synced $rel",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (syncConfig.isConfigured) {
                                    TextButton(
                                        onClick = onDisconnectSync,
                                        enabled = !isSyncing,
                                        modifier = Modifier.testTag("sync_disconnect_btn"),
                                    ) {
                                        Text("Disconnect", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (syncConfig.isConfigured && selectedSyncMode == syncConfig.mode && syncUrl.trim() == syncConfig.serverUrl && syncUser.trim() == syncConfig.username && syncSecret == syncConfig.secret) {
                                    OutlinedButton(
                                        onClick = onSyncNow,
                                        enabled = !isSyncing,
                                        modifier = Modifier.testTag("sync_now_btn"),
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isSyncing) "Syncing…" else "Sync now")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onSaveSyncConfig(selectedSyncMode, syncUrl.trim(), syncUser.trim(), syncSecret)
                                        },
                                        enabled = !isSyncing && syncUrl.isNotBlank(),
                                        modifier = Modifier.testTag("sync_save_btn"),
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Syncing…")
                                        } else {
                                            Text("Save & Sync")
                                        }
                                    }
                                }
                            }
                        } else if (syncConfig.isConfigured) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                FilledTonalButton(
                                    onClick = onDisconnectSync,
                                    modifier = Modifier.testTag("sync_switch_local_btn"),
                                ) {
                                    Text("Switch to local only")
                                }
                            }
                        }
                    }
                }
            }

            // Portability & Backups
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Portability & backups", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(onClick = onOpenImport, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import")
                            }
                            FilledTonalButton(onClick = onOpenExport, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export")
                            }
                        }
                    }
                }
            }

            // Workspace Members
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("Workspace members", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "People who can be added to shared family or team labels",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        members.forEachIndexed { idx, m ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    AvatarView(m.name, FormatUtils.initialsFromName(m.name), m.avatarColor, size = 36.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(m.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                        Text(m.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    if (m.role == UserRole.ADMIN) "Admin" else "Member",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Add member", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedTextField(
                            value = mName,
                            onValueChange = { mName = it },
                            label = { Text("Full name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = mEmail,
                            onValueChange = { mEmail = it },
                            label = { Text("Email") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = {
                                    if (mName.isNotBlank() && mEmail.isNotBlank()) {
                                        onAddMember(mName.trim(), mEmail.trim())
                                        mName = ""
                                        mEmail = ""
                                    }
                                },
                                enabled = mName.isNotBlank() && mEmail.isNotBlank(),
                            ) {
                                Text("Add member")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}
