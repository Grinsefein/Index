package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.seed.SeedData
import com.example.domain.FormatUtils
import com.example.domain.VCardCsvCodec
import com.example.ui.util.ActionIntents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportExportSheet(
    initialTab: String,
    contacts: List<Contact>,
    labels: List<ContactLabel>,
    onDismiss: () -> Unit,
    onImportContacts: (List<Contact>, String?) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var tab by remember { mutableStateOf(initialTab) } // "import" | "export"
    var preview by remember { mutableStateOf<List<Contact>>(emptyList()) }
    var fileName by remember { mutableStateOf("") }
    var targetLabelId by remember { mutableStateOf<String?>(null) }
    var exportLabelId by remember { mutableStateOf<String?>(null) }
    var exportFormat by remember { mutableStateOf("vcf") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var importLabelMenuOpen by remember { mutableStateOf(false) }
    var exportLabelMenuOpen by remember { mutableStateOf(false) }

    val exportFiltered = remember(contacts, exportLabelId) {
        if (exportLabelId == null) contacts else contacts.filter { exportLabelId in it.labelIds }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        errorMsg = null
        runCatching {
            val resolvedName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            } ?: "contacts"
            fileName = resolvedName
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val parsed = if (resolvedName.lowercase().endsWith(".csv")) {
                VCardCsvCodec.parseCsvContacts(text, SeedData.OWNER_ID)
            } else {
                VCardCsvCodec.parseVCard(text, SeedData.OWNER_ID)
            }
            if (parsed.isEmpty()) {
                errorMsg = "No valid contacts were found in that file."
                preview = emptyList()
            } else {
                preview = parsed
            }
        }.onFailure {
            errorMsg = "Could not read the selected file."
            preview = emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Import & Export", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            // Segmented tabs
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("import" to "Import", "export" to "Export").forEach { (key, title) ->
                        val active = tab == key
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shape = CircleShape,
                            shadowElevation = if (active) 1.dp else 0.dp,
                            modifier = Modifier.weight(1f).clickable { tab = key },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (key == "import") Icons.Filled.Upload else Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (tab == "import") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                            .clickable {
                                openDocLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "text/csv", "text/plain", "*/*"))
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = fileName.ifEmpty { "Choose a vCard (.vcf) or CSV file" },
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Compatible with Google Contacts, Apple Contacts, and CardDAV exports",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Target label picker
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Assign imported contacts to label (optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val selectedLabel = labels.firstOrNull { it.id == targetLabelId }
                        OutlinedButton(
                            onClick = { importLabelMenuOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(selectedLabel?.name ?: "No extra label")
                        }
                        DropdownMenu(expanded = importLabelMenuOpen, onDismissRequest = { importLabelMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("No extra label") },
                                onClick = {
                                    targetLabelId = null
                                    importLabelMenuOpen = false
                                },
                            )
                            labels.forEach { l ->
                                DropdownMenuItem(
                                    text = { Text(if (l.isShared) "${l.name} (Shared)" else l.name) },
                                    onClick = {
                                        targetLabelId = l.id
                                        importLabelMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    if (preview.isNotEmpty()) {
                        Text(
                            "Ready to import ${preview.size} contact${if (preview.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                        ) {
                            LazyColumn {
                                items(preview.take(20)) { c ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(FormatUtils.getDisplayName(c), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            c.emails.firstOrNull()?.value ?: c.phones.firstOrNull()?.value ?: c.organization,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }

                    errorMsg?.let {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(it, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                } else {
                    // Export label filter
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Contacts to export", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val selectedLabel = labels.firstOrNull { it.id == exportLabelId }
                        OutlinedButton(
                            onClick = { exportLabelMenuOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(selectedLabel?.let { "${it.name} (${exportFiltered.size})" } ?: "All active contacts (${contacts.size})")
                        }
                        DropdownMenu(expanded = exportLabelMenuOpen, onDismissRequest = { exportLabelMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("All active contacts (${contacts.size})") },
                                onClick = {
                                    exportLabelId = null
                                    exportLabelMenuOpen = false
                                },
                            )
                            labels.forEach { l ->
                                val cCount = contacts.count { l.id in it.labelIds }
                                DropdownMenuItem(
                                    text = { Text("${l.name} ($cCount)") },
                                    onClick = {
                                        exportLabelId = l.id
                                        exportLabelMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    // Format selection
                    ExportFormatTile(
                        title = "vCard (.vcf)",
                        subtitle = "Best for Android, iOS, Apple Contacts, and CardDAV",
                        icon = Icons.Filled.Description,
                        selected = exportFormat == "vcf",
                        onClick = { exportFormat = "vcf" },
                    )
                    ExportFormatTile(
                        title = "Spreadsheet (.csv)",
                        subtitle = "Best for Google Contacts, Excel, and backups",
                        icon = Icons.Filled.TableChart,
                        selected = exportFormat == "csv",
                        onClick = { exportFormat = "csv" },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                if (tab == "import") {
                    Button(
                        onClick = {
                            onImportContacts(preview, targetLabelId)
                            onDismiss()
                        },
                        enabled = preview.isNotEmpty(),
                    ) {
                        Text(if (preview.isEmpty()) "Import" else "Import ${preview.size}")
                    }
                } else {
                    Button(
                        onClick = {
                            val slug = labels.firstOrNull { it.id == exportLabelId }?.name
                                ?.lowercase()
                                ?.replace(Regex("[^a-z0-9]+"), "-")
                                ?.trim('-') ?: "all"
                            val (filename, content, mime) = if (exportFormat == "vcf") {
                                Triple(
                                    "kinbook-contacts-$slug.vcf",
                                    VCardCsvCodec.exportContactsToVCard(exportFiltered, labels.associateBy { it.id }),
                                    "text/vcard",
                                )
                            } else {
                                Triple(
                                    "kinbook-contacts-$slug.csv",
                                    VCardCsvCodec.exportContactsToCsv(exportFiltered),
                                    "text/csv",
                                )
                            }
                            if (!ActionIntents.shareTextFile(context, filename, content, mime)) {
                                onNotify("Could not open share sheet.")
                            }
                            onDismiss()
                        },
                        enabled = exportFiltered.isNotEmpty(),
                    ) {
                        Text("Export ${exportFiltered.size}")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportFormatTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
