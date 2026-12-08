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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.JsonCodec
import com.example.data.local.ReferenceEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.GalleryLayoutMode
import com.example.data.model.ReferenceStatus
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.ReferenceCard
import com.example.ui.viewmodel.GalleryFilterState

enum class LibraryViewMode { ALL, GARMENTS, DESIGN_LIBRARY, FAVORITES }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReferenceGalleryScreen(
    mode: LibraryViewMode,
    references: List<ReferenceEntity>,
    categories: List<CategoryEntity>,
    filterState: GalleryFilterState,
    layoutMode: GalleryLayoutMode,
    gridColumns: Int,
    onLayoutChange: (GalleryLayoutMode) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onUpdateFilter: ((GalleryFilterState) -> GalleryFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onCreateCategory: (String, CategoryGroup) -> Unit,
    onOpenReference: (String) -> Unit,
    onReviewReference: (String) -> Unit,
    onToggleFavorite: (ReferenceEntity) -> Unit,
    onImportClick: () -> Unit
) {
    var selectedGroup by remember(mode) {
        mutableStateOf(
            if (mode == LibraryViewMode.DESIGN_LIBRARY) CategoryGroup.DESIGN_LIBRARY else CategoryGroup.TOPWEAR
        )
    }
    var selectedCategoryName by remember { mutableStateOf<String?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    val displayedRefs = remember(references, mode, selectedCategoryName) {
        val base = when (mode) {
            LibraryViewMode.ALL -> references
            LibraryViewMode.GARMENTS -> references.filter { !it.mainCategory.isNullOrBlank() }
            LibraryViewMode.DESIGN_LIBRARY -> references.filter {
                JsonCodec.decodeStringList(it.designCategoriesJson).isNotEmpty()
            }
            LibraryViewMode.FAVORITES -> references.filter { it.isFavorite }
        }
        if (selectedCategoryName == null) base
        else base.filter { ref ->
            val subs = JsonCodec.decodeStringList(ref.subcategoriesJson)
            val designs = JsonCodec.decodeStringList(ref.designCategoriesJson)
            ref.mainCategory.equals(selectedCategoryName, true) ||
                subs.any { it.equals(selectedCategoryName, true) } ||
                designs.any { it.equals(selectedCategoryName, true) }
        }
    }

    val visibleCategories = remember(categories, mode, selectedGroup) {
        when (mode) {
            LibraryViewMode.DESIGN_LIBRARY -> categories.filter { it.group == CategoryGroup.DESIGN_LIBRARY }
            LibraryViewMode.GARMENTS -> categories.filter { it.group == selectedGroup }
            else -> emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Toolbar Row
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${displayedRefs.size} REFERENCES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Thumbnail size stepper (2, 3, 4 columns)
                    TextButton(
                        onClick = { onColumnsChange(if (gridColumns >= 4) 2 else gridColumns + 1) },
                        modifier = Modifier.testTag("thumbnail_size_button")
                    ) {
                        Text("${gridColumns}COL", style = MaterialTheme.typography.labelMedium)
                    }

                    IconButton(
                        onClick = {
                            onLayoutChange(
                                if (layoutMode == GalleryLayoutMode.MASONRY) GalleryLayoutMode.GRID
                                else GalleryLayoutMode.MASONRY
                            )
                        },
                        modifier = Modifier.testTag("toggle_layout_mode")
                    ) {
                        Icon(
                            imageVector = if (layoutMode == GalleryLayoutMode.MASONRY) Icons.Outlined.ViewQuilt else Icons.Outlined.GridView,
                            contentDescription = "Switch grid or masonry layout"
                        )
                    }

                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.testTag("open_filters_button")
                    ) {
                        Box {
                            Icon(Icons.Outlined.FilterList, contentDescription = "Filter references")
                            if (filterState.activeCount > 0) {
                                Surface(
                                    modifier = Modifier.align(Alignment.TopEnd).size(8.dp),
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondary
                                ) {}
                            }
                        }
                    }
                }
            }
        }

        // Category Group Tabs for Garments
        if (mode == LibraryViewMode.GARMENTS) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val garmentGroups = listOf(
                    CategoryGroup.TOPWEAR,
                    CategoryGroup.BOTTOMWEAR,
                    CategoryGroup.OUTERWEAR,
                    CategoryGroup.OTHER
                )
                items(garmentGroups) { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = {
                            selectedGroup = grp
                            selectedCategoryName = null
                        },
                        label = { Text(grp.label) }
                    )
                }
            }
        }

        // Design Library Header Art
        if (mode == LibraryViewMode.DESIGN_LIBRARY) {
            Surface(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_design_atelier_1796713445912),
                        contentDescription = "Design Library Atelier",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Design Inspiration Library", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Typography, print placements, neck labels, embroidery & color studies linked without duplicating image files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Subcategory Chips for Garments or Design Library
        if (visibleCategories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryName == null,
                        onClick = { selectedCategoryName = null },
                        label = { Text("All") }
                    )
                }
                items(visibleCategories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryName == cat.name,
                        onClick = {
                            selectedCategoryName = if (selectedCategoryName == cat.name) null else cat.name
                        },
                        label = { Text(cat.name) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { showAddCategoryDialog = true },
                        label = { Text("New") },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        if (displayedRefs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EditorialEmptyState(
                    title = when (mode) {
                        LibraryViewMode.FAVORITES -> "No favorites yet"
                        LibraryViewMode.DESIGN_LIBRARY -> "No design references matched"
                        LibraryViewMode.GARMENTS -> "No garment references matched"
                        LibraryViewMode.ALL -> "No references in archive"
                    },
                    subtitle = if (filterState.activeCount > 0 || selectedCategoryName != null) {
                        "Clear active filters or import new references."
                    } else {
                        "Import clothing photos, screenshots, or graphic design studies to build your library."
                    },
                    actionLabel = if (filterState.activeCount > 0 || selectedCategoryName != null) "Clear Filters" else "Import Images",
                    onAction = {
                        if (filterState.activeCount > 0 || selectedCategoryName != null) {
                            selectedCategoryName = null
                            onClearFilters()
                        } else {
                            onImportClick()
                        }
                    }
                )
            }
        } else if (layoutMode == GalleryLayoutMode.MASONRY) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedRefs, key = { it.id }) { ref ->
                    ReferenceCard(
                        reference = ref,
                        onClick = {
                            if (ref.status != ReferenceStatus.SAVED) onReviewReference(ref.id)
                            else onOpenReference(ref.id)
                        },
                        onToggleFavorite = { onToggleFavorite(ref) },
                        useNaturalAspect = true
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedRefs, key = { it.id }) { ref ->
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

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            FilterSheetContent(
                filterState = filterState,
                onUpdateFilter = onUpdateFilter,
                onClear = onClearFilters,
                onDismiss = { showFilterSheet = false }
            )
        }
    }

    if (showAddCategoryDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Create Category in ${selectedGroup.label}") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateCategory(name, selectedGroup)
                            showAddCategoryDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheetContent(
    filterState: GalleryFilterState,
    onUpdateFilter: ((GalleryFilterState) -> GalleryFilterState) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Filter Archive", style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = { onClear(); onDismiss() }) { Text("Reset All") }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Favorites Only", style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = filterState.favoritesOnly,
                onCheckedChange = { checked -> onUpdateFilter { it.copy(favoritesOnly = checked) } }
            )
        }

        FilterChipGroup("FIT / SILHOUETTE", listOf("Oversized", "Boxy", "Relaxed", "Regular", "Baggy", "Slim"), filterState.fit) { v ->
            onUpdateFilter { it.copy(fit = if (it.fit == v) null else v) }
        }

        FilterChipGroup("COLOR", listOf("Black", "White", "Ivory", "Grey", "Navy", "Beige", "Olive", "Terracotta"), filterState.color) { v ->
            onUpdateFilter { it.copy(color = if (it.color == v) null else v) }
        }

        FilterChipGroup("DESIGN STYLE", listOf("Graphic Prints", "Typography", "Back Prints", "Front Chest Prints", "Embroidery", "Patterns"), filterState.designStyle) { v ->
            onUpdateFilter { it.copy(designStyle = if (it.designStyle == v) null else v) }
        }

        FilterChipGroup("PATTERN / NECKLINE", listOf("Checkered", "Striped", "Crewneck", "Polo", "Cuban Collar", "Distressed"), filterState.pattern) { v ->
            onUpdateFilter { it.copy(pattern = if (it.pattern == v) null else v) }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterChipGroup(
    title: String,
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}
