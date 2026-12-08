package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ReferenceEntity
import com.example.data.model.ImportQueueItem
import com.example.data.model.ReferenceStatus
import com.example.ui.components.AiSampleModeBanner
import com.example.ui.components.EditorialEmptyState
import java.io.File

@Composable
fun ScreenshotInboxScreen(
    inboxReferences: List<ReferenceEntity>,
    importQueue: List<ImportQueueItem>,
    isLiveGeminiConnected: Boolean,
    onUploadImages: () -> Unit,
    onImportScreenshots: () -> Unit,
    onPasteImage: () -> Unit,
    onOpenDocumentPicker: () -> Unit,
    onRetryQueueItem: (ImportQueueItem) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onReviewReference: (String) -> Unit,
    onOpenExistingReference: (String) -> Unit,
    onCancelDuplicateReference: (String) -> Unit,
    onBulkApprove: (List<String>) -> Unit,
    onReanalyze: (String) -> Unit
) {
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Prominent Drop Zone & 3 Primary Import Actions
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Import & Screenshot Inbox", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Multi-select JPG, PNG, or WEBP references, paste from clipboard, or use Android Share from Instagram, Pinterest, or Chrome.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onUploadImages,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("inbox_upload_images")
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Images", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onImportScreenshots,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("inbox_import_screenshots")
                        ) {
                            Icon(Icons.Outlined.Screenshot, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Shots", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPasteImage,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("inbox_paste_image")
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Paste Image")
                        }
                        OutlinedButton(
                            onClick = onOpenDocumentPicker,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("inbox_browse_files")
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Files Picker")
                        }
                    }
                }
            }
        }

        item {
            AiSampleModeBanner(isLiveGeminiConnected = isLiveGeminiConnected)
        }

        // Active Batch Processing Queue
        if (importQueue.isNotEmpty()) {
            item {
                Text(
                    "PROCESSING QUEUE (${importQueue.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(importQueue, key = { it.id }) { item ->
                QueueItemCard(
                    item = item,
                    onRetry = { onRetryQueueItem(item) },
                    onRemove = { onRemoveQueueItem(item.id) },
                    onReview = { item.referenceId?.let(onReviewReference) },
                    onOpenExisting = { item.duplicateMatch?.existingReferenceId?.let(onOpenExistingReference) },
                    onCancelDuplicate = {
                        item.referenceId?.let(onCancelDuplicateReference)
                        onRemoveQueueItem(item.id)
                    }
                )
            }
        }

        // Unreviewed Screenshots / Inbox
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AWAITING REVIEW (${inboxReferences.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (inboxReferences.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                selectedIds = if (selectedIds.size == inboxReferences.size) emptySet()
                                else inboxReferences.map { it.id }.toSet()
                            }
                        ) {
                            Text(if (selectedIds.size == inboxReferences.size) "Deselect All" else "Select All")
                        }
                        val approveList = if (selectedIds.isNotEmpty()) selectedIds.toList() else inboxReferences.map { it.id }
                        Button(
                            onClick = {
                                onBulkApprove(approveList)
                                selectedIds = emptySet()
                            },
                            modifier = Modifier.testTag("bulk_approve_button")
                        ) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Approve (${approveList.size})")
                        }
                    }
                }
            }
        }

        if (inboxReferences.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = "Inbox is clear",
                    subtitle = "New screenshots and unreviewed uploads land here for category review and multi-garment splitting.",
                    actionLabel = "Import Screenshots",
                    onAction = onImportScreenshots
                )
            }
        } else {
            items(inboxReferences, key = { it.id }) { ref ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onReviewReference(ref.id) }
                        .testTag("inbox_item_${ref.id}"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Checkbox(
                            checked = ref.id in selectedIds,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) selectedIds + ref.id else selectedIds - ref.id
                            }
                        )
                        AsyncImage(
                            model = File(ref.thumbnailPath),
                            contentDescription = ref.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ref.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${ref.mainCategory ?: "Pending category"} · ${ref.status.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                "${ref.imageWidth}×${ref.imageHeight}px · ${ref.originalFileName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (ref.status == ReferenceStatus.FAILED) {
                            IconButton(onClick = { onReanalyze(ref.id) }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Retry analysis")
                            }
                        } else {
                            TextButton(onClick = { onReviewReference(ref.id) }) {
                                Text("Review")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueItemCard(
    item: ImportQueueItem,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onReview: () -> Unit,
    onOpenExisting: () -> Unit,
    onCancelDuplicate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (item.duplicateMatch != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (item.thumbnailPath != null && File(item.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(item.thumbnailPath),
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.small)
                    )
                } else {
                    Box(
                        modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        item.status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.status == ReferenceStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                    if (!item.errorMessage.isNullOrBlank()) {
                        Text(item.errorMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
                if (item.status == ReferenceStatus.READY_FOR_REVIEW) {
                    TextButton(onClick = onReview) { Text("Review") }
                } else if (item.status == ReferenceStatus.SAVED) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = "Saved", tint = MaterialTheme.colorScheme.tertiary)
                } else if (item.status == ReferenceStatus.FAILED) {
                    IconButton(onClick = onRetry) { Icon(Icons.Outlined.Refresh, contentDescription = "Retry upload") }
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove from queue")
                }
            }

            // Duplicate Warning (Section 13)
            if (item.duplicateMatch != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text(
                                "${item.duplicateMatch.matchType.label} (${item.duplicateMatch.similarityPercent}% match): ${item.duplicateMatch.existingTitle}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onReview) { Text("Save Anyway") }
                            TextButton(onClick = onOpenExisting) { Text("Open Existing") }
                            TextButton(onClick = onCancelDuplicate) { Text("Cancel Import") }
                        }
                    }
                }
            }
        }
    }
}
