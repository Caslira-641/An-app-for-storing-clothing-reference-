package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CollectionEntity
import com.example.data.local.JsonCodec
import com.example.data.local.ReferenceEntity
import com.example.data.model.ReferenceStatus
import com.example.ui.components.AiSampleModeBanner
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.ReferenceCard
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    allReferences: List<ReferenceEntity>,
    inboxReferences: List<ReferenceEntity>,
    recentlyViewed: List<ReferenceEntity>,
    favorites: List<ReferenceEntity>,
    collections: List<CollectionEntity>,
    isLiveGeminiConnected: Boolean,
    onUploadImages: () -> Unit,
    onImportScreenshots: () -> Unit,
    onPasteImage: () -> Unit,
    onOpenInbox: () -> Unit,
    onBrowseGarments: () -> Unit,
    onBrowseDesignLibrary: () -> Unit,
    onOpenReference: (String) -> Unit,
    onReviewReference: (String) -> Unit,
    onToggleFavorite: (ReferenceEntity) -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenCategory: (String) -> Unit
) {
    val garmentCount = remember(allReferences) {
        allReferences.count { !it.mainCategory.isNullOrBlank() }
    }
    val designCount = remember(allReferences) {
        allReferences.count { JsonCodec.decodeStringList(it.designCategoriesJson).isNotEmpty() }
    }
    val topCategories = remember(allReferences) {
        allReferences.mapNotNull { it.mainCategory }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Editorial Archive Hero Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(205.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_editorial_banner_1796713443435),
                        contentDescription = "ThreadVault fashion atelier archive",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PERSONAL FASHION ARCHIVE",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE6DFD3)
                        )
                        Text(
                            text = "THREADVAULT",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Collect silhouettes, garment construction, graphics & manufacturing notes in one local-first database.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE8E4DC),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Three Prominent Import Actions (Section 2.C)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "QUICK IMPORT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onUploadImages,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_upload_images"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Images", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onImportScreenshots,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_import_screenshots"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.Screenshot, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Screenshots", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onPasteImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dashboard_paste_image"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Paste Image from Clipboard")
                }
            }
        }

        item {
            AiSampleModeBanner(isLiveGeminiConnected = isLiveGeminiConnected)
        }

        // Archive Telemetry Grid (Section 14)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile("TOTAL REFS", allReferences.size.toString(), Modifier.weight(1f))
                MetricTile("GARMENTS", garmentCount.toString(), Modifier.weight(1f))
                MetricTile("DESIGNS", designCount.toString(), Modifier.weight(1f))
                MetricTile("INBOX", inboxReferences.size.toString(), Modifier.weight(1f), highlight = inboxReferences.isNotEmpty())
            }
        }

        // Quick Navigation Actions (Section 14)
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip("Screenshot Inbox (${inboxReferences.size})", Icons.Outlined.Inbox, onOpenInbox)
                QuickActionChip("Browse Garments", Icons.Outlined.Checkroom, onBrowseGarments)
                QuickActionChip("Design Library", Icons.Outlined.Palette, onBrowseDesignLibrary)
            }
        }

        if (allReferences.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = "Your archive is ready",
                    subtitle = "Upload downloaded clothing references, import screenshots from your gallery, or share directly from Instagram, Pinterest, or Chrome.",
                    actionLabel = "Upload First Reference",
                    onAction = onUploadImages
                )
            }
        } else {
            // Recent Imports
            item {
                SectionHeader("RECENT IMPORTS", "${allReferences.size} saved")
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(allReferences.take(10), key = { it.id }) { ref ->
                        Box(modifier = Modifier.width(176.dp)) {
                            ReferenceCard(
                                reference = ref,
                                onClick = {
                                    if (ref.status != ReferenceStatus.SAVED) onReviewReference(ref.id)
                                    else onOpenReference(ref.id)
                                },
                                onToggleFavorite = { onToggleFavorite(ref) },
                                useNaturalAspect = false
                            )
                        }
                    }
                }
            }

            // Recently Viewed
            if (recentlyViewed.isNotEmpty()) {
                item { SectionHeader("RECENTLY VIEWED", "${recentlyViewed.size} items") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentlyViewed, key = { "rv_${it.id}" }) { ref ->
                            Box(modifier = Modifier.width(164.dp)) {
                                ReferenceCard(
                                    reference = ref,
                                    onClick = { onOpenReference(ref.id) },
                                    onToggleFavorite = { onToggleFavorite(ref) },
                                    useNaturalAspect = false
                                )
                            }
                        }
                    }
                }
            }

            // Favorites
            if (favorites.isNotEmpty()) {
                item { SectionHeader("FAVORITES", "${favorites.size} starred") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(favorites.take(8), key = { "fav_${it.id}" }) { ref ->
                            Box(modifier = Modifier.width(164.dp)) {
                                ReferenceCard(
                                    reference = ref,
                                    onClick = { onOpenReference(ref.id) },
                                    onToggleFavorite = { onToggleFavorite(ref) },
                                    useNaturalAspect = false
                                )
                            }
                        }
                    }
                }
            }

            // Most-used categories
            if (topCategories.isNotEmpty()) {
                item { SectionHeader("MOST-USED CATEGORIES", "Tap to filter") }
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topCategories.forEach { (cat, count) ->
                            Surface(
                                modifier = Modifier.clickable { onOpenCategory(cat) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "$cat · $count",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Collections
        if (collections.isNotEmpty()) {
            item { SectionHeader("COLLECTIONS", "${collections.size} boards") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(collections, key = { it.id }) { col ->
                        val coverPath = allReferences.firstOrNull { it.id == col.coverReferenceId }?.thumbnailPath
                        Surface(
                            modifier = Modifier
                                .width(190.dp)
                                .clickable { onOpenCollection(col.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (coverPath != null && File(coverPath).exists()) {
                                    AsyncImage(
                                        model = File(coverPath),
                                        contentDescription = col.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null)
                                    }
                                }
                                Text(col.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (col.description.isNotBlank()) {
                                    Text(col.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (highlight) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(trailing, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
