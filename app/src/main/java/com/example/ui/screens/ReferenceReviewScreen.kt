package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CategoryEntity
import com.example.data.local.JsonCodec
import com.example.data.local.ReferenceEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.DetectedGarmentItem
import com.example.ui.components.AiSampleModeBanner
import com.example.ui.components.ColorPaletteStrip
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReferenceReviewScreen(
    reference: ReferenceEntity,
    categories: List<CategoryEntity>,
    isLiveGeminiConnected: Boolean,
    onBack: () -> Unit,
    onReanalyze: () -> Unit,
    onSaveReference: (ReferenceEntity) -> Unit,
    onSplitMultiGarment: (ReferenceEntity, List<DetectedGarmentItem>, Boolean) -> Unit
) {
    var title by remember(reference.id, reference.title) { mutableStateOf(reference.title) }
    var description by remember(reference.id, reference.description) { mutableStateOf(reference.description) }
    var selectedMainCat by remember(reference.id, reference.mainCategory) { mutableStateOf(reference.mainCategory) }
    val selectedSubs = remember(reference.id, reference.subcategoriesJson) {
        mutableStateListOf<String>().apply { addAll(JsonCodec.decodeStringList(reference.subcategoriesJson)) }
    }
    val selectedDesigns = remember(reference.id, reference.designCategoriesJson) {
        mutableStateListOf<String>().apply { addAll(JsonCodec.decodeStringList(reference.designCategoriesJson)) }
    }
    val tags = remember(reference.id, reference.tagsJson) {
        mutableStateListOf<String>().apply { addAll(JsonCodec.decodeStringList(reference.tagsJson)) }
    }
    var personalNotes by remember(reference.id, reference.personalNotes) { mutableStateOf(reference.personalNotes) }
    var customTagInput by remember { mutableStateOf("") }

    val detectedItems = remember(reference.id, reference.detectedItemsJson) {
        mutableStateListOf<DetectedGarmentItem>().apply {
            addAll(JsonCodec.decodeDetectedItems(reference.detectedItemsJson))
        }
    }
    var editingCropIndex by remember { mutableStateOf<Int?>(null) }

    val uncertainFields = remember(reference.uncertainFieldsJson) {
        JsonCodec.decodeStringList(reference.uncertainFieldsJson)
    }
    val palette = remember(reference.colorPaletteJson) {
        JsonCodec.decodeStringList(reference.colorPaletteJson)
    }

    val garmentCategories = remember(categories) {
        categories.filter { it.group != CategoryGroup.DESIGN_LIBRARY }
    }
    val designCategories = remember(categories) {
        categories.filter { it.group == CategoryGroup.DESIGN_LIBRARY }
    }

    fun buildEditedEntity(): ReferenceEntity = reference.copy(
        title = title.trim().ifBlank { reference.originalFileName },
        description = description.trim(),
        mainCategory = selectedMainCat,
        subcategoriesJson = JsonCodec.encodeStringList(selectedSubs.distinct()),
        designCategoriesJson = JsonCodec.encodeStringList(selectedDesigns.distinct()),
        tagsJson = JsonCodec.encodeStringList(tags.distinct()),
        detectedItemsJson = JsonCodec.encodeDetectedItems(detectedItems),
        personalNotes = personalNotes.trim()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review Categorization") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onReanalyze, modifier = Modifier.testTag("reanalyze_button")) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Re-analyze image")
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
            item {
                AiSampleModeBanner(isLiveGeminiConnected = isLiveGeminiConnected)
            }

            // Image preview + Multi-garment bounding boxes
            item {
                val aspect = (reference.imageWidth.toFloat() / reference.imageHeight.coerceAtLeast(1)).coerceIn(0.6f, 1.5f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    AsyncImage(
                        model = File(reference.imagePath),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (detectedItems.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            detectedItems.forEachIndexed { idx, item ->
                                val isActive = editingCropIndex == idx
                                val color = if (isActive) Color(0xFFD47B55) else Color(0xFFF6F4EF)
                                drawRect(
                                    color = color,
                                    topLeft = Offset(item.cropLeft * size.width, item.cropTop * size.height),
                                    size = Size(
                                        (item.cropRight - item.cropLeft).coerceAtLeast(0.05f) * size.width,
                                        (item.cropBottom - item.cropTop).coerceAtLeast(0.05f) * size.height
                                    ),
                                    style = Stroke(width = if (isActive) 6f else 3f)
                                )
                            }
                        }
                    }
                }
            }

            // Confidence & Uncertain fields disclosure (Section 7)
            if (uncertainFields.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "CONFIDENCE: ${(reference.confidenceScore * 100).toInt()}% · VERIFY UNCERTAIN FIELDS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                uncertainFields.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Palette & Subject
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "TYPE: ${reference.subjectType.label.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ColorPaletteStrip(hexColors = palette)
                }
            }

            // Title & Description
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Reference Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("review_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Main Garment Category
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MAIN GARMENT CATEGORY", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        garmentCategories.take(24).forEach { cat ->
                            FilterChip(
                                selected = selectedMainCat == cat.name,
                                onClick = {
                                    selectedMainCat = if (selectedMainCat == cat.name) null else cat.name
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            // Subcategories (multi-select)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SUBCATEGORIES (MULTI-LINK)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        garmentCategories.forEach { cat ->
                            val isSelected = cat.name in selectedSubs
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedSubs.remove(cat.name) else selectedSubs.add(cat.name)
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            // Design Library Categories (multi-link without duplicating file!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DESIGN LIBRARY LINKS", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        designCategories.forEach { cat ->
                            val isSelected = cat.name in selectedDesigns
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) selectedDesigns.remove(cat.name) else selectedDesigns.add(cat.name)
                                },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            // Editable Tags
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SEARCH TAGS", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { tags.remove(tag) },
                                label = { Text(tag) },
                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove tag", modifier = Modifier.size(14.dp)) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customTagInput,
                            onValueChange = { customTagInput = it },
                            label = { Text("Add custom tag") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("review_add_tag_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = customTagInput.trim()
                                if (clean.isNotEmpty() && clean !in tags) {
                                    tags.add(clean)
                                    customTagInput = ""
                                }
                            },
                            modifier = Modifier.height(52.dp).testTag("review_add_tag_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
            }

            // Multi-Garment Detection & Crop Splitting (Section 8)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MULTI-GARMENT DETECTION", style = MaterialTheme.typography.labelMedium)
                            TextButton(
                                onClick = {
                                    detectedItems.add(
                                        DetectedGarmentItem(
                                            label = "Garment Item ${detectedItems.size + 1}",
                                            categoryName = selectedMainCat ?: "T-shirts"
                                        )
                                    )
                                    editingCropIndex = detectedItems.lastIndex
                                }
                            ) {
                                Icon(Icons.Outlined.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Crop")
                            }
                        }

                        if (detectedItems.isEmpty()) {
                            Text(
                                "Single garment or graphic detected. Add a manual crop region if this image contains multiple items.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            detectedItems.forEachIndexed { idx, item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${item.label} · ${item.categoryName}", style = MaterialTheme.typography.titleMedium)
                                            Row {
                                                TextButton(onClick = {
                                                    editingCropIndex = if (editingCropIndex == idx) null else idx
                                                }) { Text(if (editingCropIndex == idx) "Done Crop" else "Adjust Crop") }
                                                IconButton(onClick = {
                                                    detectedItems.removeAt(idx)
                                                    if (editingCropIndex == idx) editingCropIndex = null
                                                }) {
                                                    Icon(Icons.Outlined.Close, contentDescription = "Remove detected garment")
                                                }
                                            }
                                        }
                                        if (editingCropIndex == idx) {
                                            Text("Left / Right Crop Bounds", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = item.cropLeft,
                                                onValueChange = { v ->
                                                    detectedItems[idx] = item.copy(cropLeft = v.coerceAtMost(item.cropRight - 0.1f))
                                                },
                                                valueRange = 0f..0.85f
                                            )
                                            Slider(
                                                value = item.cropRight,
                                                onValueChange = { v ->
                                                    detectedItems[idx] = item.copy(cropRight = v.coerceAtLeast(item.cropLeft + 0.1f))
                                                },
                                                valueRange = 0.15f..1f
                                            )
                                            Text("Top / Bottom Crop Bounds", style = MaterialTheme.typography.labelSmall)
                                            Slider(
                                                value = item.cropTop,
                                                onValueChange = { v ->
                                                    detectedItems[idx] = item.copy(cropTop = v.coerceAtMost(item.cropBottom - 0.1f))
                                                },
                                                valueRange = 0f..0.85f
                                            )
                                            Slider(
                                                value = item.cropBottom,
                                                onValueChange = { v ->
                                                    detectedItems[idx] = item.copy(cropBottom = v.coerceAtLeast(item.cropTop + 0.1f))
                                                },
                                                valueRange = 0.15f..1f
                                            )
                                        }
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onSplitMultiGarment(buildEditedEntity(), detectedItems.toList(), false) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Split Items Only")
                                }
                                Button(
                                    onClick = { onSplitMultiGarment(buildEditedEntity(), detectedItems.toList(), true) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Save Outfit + Items")
                                }
                            }
                        }
                    }
                }
            }

            // Personal Notes
            item {
                OutlinedTextField(
                    value = personalNotes,
                    onValueChange = { personalNotes = it },
                    label = { Text("Personal Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Save Action
            item {
                Button(
                    onClick = { onSaveReference(buildEditedEntity()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("review_accept_save_button")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Accept & Save to Archive")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
