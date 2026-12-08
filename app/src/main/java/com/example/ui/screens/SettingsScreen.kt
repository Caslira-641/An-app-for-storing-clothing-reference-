package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.CategoryGroup
import com.example.data.model.GalleryLayoutMode
import com.example.data.repository.CloudSyncState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    categories: List<CategoryEntity>,
    cloudSyncState: CloudSyncState,
    storageStats: Pair<Long, Int>,
    onThemeChange: (AppThemeMode) -> Unit,
    onAutoAnalyzeChange: (Boolean) -> Unit,
    onSendToInboxChange: (Boolean) -> Unit,
    onLayoutChange: (GalleryLayoutMode) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onDupThresholdChange: (Int) -> Unit,
    onCreateCategory: (String, CategoryGroup) -> Unit,
    onRenameCategory: (CategoryEntity, String) -> Unit,
    onMoveCategory: (CategoryEntity, Int) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportFullZip: () -> Unit,
    onRestoreZip: () -> Unit
) {
    var selectedCatGroup by remember { mutableStateOf(CategoryGroup.TOPWEAR) }
    var renameTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateCat by remember { mutableStateOf(false) }

    val formattedSizeMb = remember(storageStats.first) {
        String.format(Locale.US, "%.2f MB", storageStats.first / (1024f * 1024f))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings & Archive Management", style = MaterialTheme.typography.headlineMedium)
        }

        // Storage Usage
        item {
            SettingsSectionCard("LOCAL STORAGE") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Images & Thumbnails Stored", style = MaterialTheme.typography.bodyLarge)
                    Text("${storageStats.second} files · $formattedSizeMb", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Text(
                    "All original image files, thumbnails, and metadata are stored locally on-device for offline reliability.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme & Gallery Layout
        item {
            SettingsSectionCard("APPEARANCE & LAYOUT") {
                Text("Theme", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Default Gallery Layout", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GalleryLayoutMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.galleryLayoutMode == mode,
                            onClick = { onLayoutChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                    listOf(2, 3, 4).forEach { cols ->
                        FilterChip(
                            selected = preferences.gridColumns == cols,
                            onClick = { onGridColumnsChange(cols) },
                            label = { Text("$cols Cols") }
                        )
                    }
                }
            }
        }

        // Import & AI Preferences
        item {
            SettingsSectionCard("IMPORT & ANALYSIS PREFERENCES") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Analyze on Import", style = MaterialTheme.typography.titleMedium)
                        Text("Run image classification & palette extraction immediately", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.autoAnalyzeOnImport, onCheckedChange = onAutoAnalyzeChange)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Send Uploads to Screenshot Inbox", style = MaterialTheme.typography.titleMedium)
                        Text("Review tags & categories before archiving", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.sendUploadsToInbox, onCheckedChange = onSendToInboxChange)
                }
                Text("Duplicate Warning Threshold: ${preferences.duplicateWarnThresholdPercent}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = preferences.duplicateWarnThresholdPercent.toFloat(),
                    onValueChange = { onDupThresholdChange(it.toInt()) },
                    valueRange = 70f..98f
                )
            }
        }

        // Backup & Export (Section 16)
        item {
            SettingsSectionCard("BACKUP, EXPORT & RESTORE") {
                Button(
                    onClick = onExportFullZip,
                    modifier = Modifier.fillMaxWidth().testTag("export_zip_backup_btn")
                ) {
                    Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Full Backup Archive (.ZIP)")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f).testTag("export_json_btn")) {
                        Text("Export JSON")
                    }
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f).testTag("export_csv_btn")) {
                        Text("Export CSV")
                    }
                }
                OutlinedButton(
                    onClick = onRestoreZip,
                    modifier = Modifier.fillMaxWidth().testTag("restore_zip_btn")
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Restore from Backup (.ZIP)")
                }
            }
        }

        // Editable Hierarchical Category Manager (Section 4 & 16)
        item {
            SettingsSectionCard("CATEGORY TAXONOMY MANAGER") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryGroup.entries.forEach { grp ->
                        FilterChip(
                            selected = selectedCatGroup == grp,
                            onClick = { selectedCatGroup = grp },
                            label = { Text(grp.label) }
                        )
                    }
                }

                val groupCats = categories.filter { it.group == selectedCatGroup }.sortedBy { it.sortOrder }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    groupCats.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { onMoveCategory(cat, -1) }) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveCategory(cat, 1) }) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { renameTarget = cat }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Rename category", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteCategory(cat) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete category", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }

                OutlinedButton(onClick = { showCreateCat = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Category to ${selectedCatGroup.label}")
                }
            }
        }

        // Cloud Sync Future-Ready Section (Section 15 & 16)
        item {
            SettingsSectionCard("CLOUD SYNCHRONIZATION (PHASE 4 READY)") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (cloudSyncState.isConfigured) "Cloud Sync Connected" else "Local-First Storage Active",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            cloudSyncState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCreateCat) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCat = false },
            title = { Text("New ${selectedCatGroup.label} Category") },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Category Name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        onCreateCategory(newName, selectedCatGroup)
                        showCreateCat = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCat = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var renamed by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Category") },
            text = {
                OutlinedTextField(value = renamed, onValueChange = { renamed = it }, label = { Text("New Name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renamed.isNotBlank()) {
                        onRenameCategory(target, renamed)
                        renameTarget = null
                    }
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            content()
        }
    }
}
