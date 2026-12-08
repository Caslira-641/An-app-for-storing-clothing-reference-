package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.CollectionEntity
import com.example.data.local.JsonCodec
import com.example.data.local.ReferenceEntity
import com.example.data.model.ManufacturingNotes
import com.example.data.model.ProductionStatus
import com.example.ui.components.AiSampleModeBanner
import com.example.ui.components.ColorPaletteStrip
import com.example.ui.components.ReferenceCard
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReferenceDetailScreen(
    reference: ReferenceEntity,
    allCollections: List<CollectionEntity>,
    assignedCollectionIds: List<String>,
    isLiveGeminiConnected: Boolean,
    loadRelated: suspend (ReferenceEntity) -> List<Pair<ReferenceEntity, Int>>,
    onBack: () -> Unit,
    onEditReview: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onUpdateCollections: (Set<String>) -> Unit,
    onSaveManufacturingNotes: (ManufacturingNotes, String) -> Unit,
    onFindSimilar: () -> Unit,
    onOpenRelated: (String) -> Unit
) {
    val context = LocalContext.current
    var showZoomDialog by remember { mutableStateOf(false) }
    var showCollectionDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var relatedRefs by remember(reference.id) { mutableStateOf<List<Pair<ReferenceEntity, Int>>>(emptyList()) }

    LaunchedEffect(reference.id, reference.updatedAt) {
        relatedRefs = loadRelated(reference)
    }

    val subcategories = remember(reference.subcategoriesJson) { JsonCodec.decodeStringList(reference.subcategoriesJson) }
    val designCats = remember(reference.designCategoriesJson) { JsonCodec.decodeStringList(reference.designCategoriesJson) }
    val tags = remember(reference.tagsJson) { JsonCodec.decodeStringList(reference.tagsJson) }
    val palette = remember(reference.colorPaletteJson) { JsonCodec.decodeStringList(reference.colorPaletteJson) }
    val chars = remember(reference.garmentCharacteristicsJson) { JsonCodec.decodeGarmentCharacteristics(reference.garmentCharacteristicsJson) }
    val ocr = remember(reference.ocrDataJson) { JsonCodec.decodeOcrData(reference.ocrDataJson) }

    val initialNotes = remember(reference.manufacturingNotesJson) {
        JsonCodec.decodeManufacturingNotes(reference.manufacturingNotesJson)
    }
    var fabricSpec by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.fabricSpec) }
    var gsm by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.gsm) }
    var supplier by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.supplier) }
    var estimatedCost by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.estimatedCost) }
    var modIdeas by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.modificationIdeas) }
    var prodStatus by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.productionStatus) }
    var freeformNotes by remember(reference.id, initialNotes) { mutableStateOf(initialNotes.freeformNotes) }
    var personalNotes by remember(reference.id, reference.personalNotes) { mutableStateOf(reference.personalNotes) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reference Archive") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_favorite_btn")) {
                        Icon(
                            imageVector = if (reference.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (reference.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onEditReview, modifier = Modifier.testTag("detail_edit_btn")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit categorization")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Large Image Preview with Zoom Trigger
            item {
                val aspect = (reference.imageWidth.toFloat() / reference.imageHeight.coerceAtLeast(1)).coerceIn(0.62f, 1.4f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { showZoomDialog = true }
                ) {
                    AsyncImage(
                        model = File(reference.imagePath),
                        contentDescription = reference.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Text("Pinch Zoom", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            // Title & Actions Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(reference.title, style = MaterialTheme.typography.headlineLarge)
                    if (reference.description.isNotBlank()) {
                        Text(reference.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AiSampleModeBanner(isLiveGeminiConnected = isLiveGeminiConnected)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showCollectionDialog = true }, modifier = Modifier.testTag("detail_collections_btn")) {
                            Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Collections (${assignedCollectionIds.size})")
                        }
                        OutlinedButton(onClick = onFindSimilar) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Visual Similar")
                        }
                        OutlinedButton(onClick = onDuplicate) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Duplicate")
                        }
                        OutlinedButton(onClick = {
                            val file = File(reference.imagePath)
                            if (file.exists()) {
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/*"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Original Image"))
                            }
                        }) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Original")
                        }
                        OutlinedButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Categories, Design Library & Tags
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("TAXONOMY & PALETTE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Primary Category: ${reference.mainCategory ?: "Uncategorized"}", style = MaterialTheme.typography.titleMedium)
                        if (subcategories.isNotEmpty()) {
                            Text("Subcategories: ${subcategories.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (designCats.isNotEmpty()) {
                            Text("Design Library: ${designCats.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (palette.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Palette:", style = MaterialTheme.typography.labelMedium)
                                ColorPaletteStrip(hexColors = palette)
                            }
                        }
                        if (tags.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tags.forEach { tag ->
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.extraSmall) {
                                        Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Garment Characteristics & Separate OCR Section
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("GARMENT CHARACTERISTICS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SpecRow("Garment Type", chars.garmentType)
                        SpecRow("Fit / Silhouette", chars.fitSilhouette)
                        SpecRow("Neckline / Collar", chars.neckline ?: chars.collarType)
                        SpecRow("Sleeve Style", chars.sleeveStyle)
                        SpecRow("Main Color", chars.mainColor)
                        SpecRow("Graphic Placement", chars.graphicPlacement)
                        SpecRow("Fabric Appearance", chars.estimatedFabricAppearance)

                        if (!ocr.visibleText.isNullOrBlank() || !ocr.productName.isNullOrBlank() || !ocr.platformOrWebsite.isNullOrBlank() || !ocr.sourceClues.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text("EXTRACTED SCREENSHOT OCR (SEPARATE FROM AI DESCRIPTION)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            SpecRow("Product Name", ocr.productName)
                            SpecRow("Brand", ocr.brandName)
                            SpecRow("Platform", ocr.platformOrWebsite)
                            SpecRow("Price", ocr.price)
                            SpecRow("Visible Text", ocr.visibleText)
                            SpecRow("Source Clues", ocr.sourceClues)
                        }
                    }
                }
            }

            // Manufacturing & Development Notes (Section 12)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("MANUFACTURING & DEVELOPMENT NOTES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProductionStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = prodStatus == st,
                                    onClick = { prodStatus = st },
                                    label = { Text(st.label) }
                                )
                            }
                        }
                        OutlinedTextField(value = fabricSpec, onValueChange = { fabricSpec = it }, label = { Text("Fabric Specification (e.g. 100% Combed Cotton)") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = gsm, onValueChange = { gsm = it }, label = { Text("GSM (e.g. 240 GSM)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = estimatedCost, onValueChange = { estimatedCost = it }, label = { Text("Est. Mfg Cost") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text("Supplier / Mill") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = modIdeas, onValueChange = { modIdeas = it }, label = { Text("Modification Ideas (e.g. increase collar rib, washed finish)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = freeformNotes, onValueChange = { freeformNotes = it }, label = { Text("Development Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = personalNotes, onValueChange = { personalNotes = it }, label = { Text("Personal Archive Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                        Button(
                            onClick = {
                                onSaveManufacturingNotes(
                                    ManufacturingNotes(
                                        fabricSpec = fabricSpec,
                                        gsm = gsm,
                                        supplier = supplier,
                                        estimatedCost = estimatedCost,
                                        modificationIdeas = modIdeas,
                                        productionStatus = prodStatus,
                                        freeformNotes = freeformNotes
                                    ),
                                    personalNotes
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_manufacturing_notes_btn")
                        ) {
                            Text("Save Development Notes")
                        }
                    }
                }
            }

            // Related Visual References
            if (relatedRefs.isNotEmpty()) {
                item {
                    Text("VISUALLY RELATED REFERENCES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(relatedRefs, key = { it.first.id }) { (rel, score) ->
                            Box(modifier = Modifier.width(172.dp)) {
                                ReferenceCard(
                                    reference = rel,
                                    similarityScore = score,
                                    onClick = { onOpenRelated(rel.id) },
                                    onToggleFavorite = {},
                                    useNaturalAspect = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showZoomDialog) {
        ZoomableImageDialog(imagePath = reference.imagePath, title = reference.title) {
            showZoomDialog = false
        }
    }

    if (showCollectionDialog) {
        var selected by remember(assignedCollectionIds) { mutableStateOf(assignedCollectionIds.toSet()) }
        AlertDialog(
            onDismissRequest = { showCollectionDialog = false },
            title = { Text("Assign to Collections") },
            text = {
                if (allCollections.isEmpty()) {
                    Text("No collections yet. Create a collection in the Collections tab first.")
                } else {
                    Column {
                        allCollections.forEach { col ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (col.id in selected) selected - col.id else selected + col.id
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = col.id in selected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) selected + col.id else selected - col.id
                                    }
                                )
                                Text(col.name, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateCollections(selected)
                    showCollectionDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCollectionDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Reference?") },
            text = { Text("This permanently removes \"${reference.title}\" and its local copy from ThreadVault.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.42f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.58f))
    }
}

@Composable
private fun ZoomableImageDialog(imagePath: String, title: String, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        scale = 1f
                        offset = Offset.Zero
                    })
                }
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
            ) {
                Text("Close", color = Color.White)
            }
        }
    }
}
