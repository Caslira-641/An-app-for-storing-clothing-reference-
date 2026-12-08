package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ReferenceEntity
import com.example.ui.components.AiSampleModeBanner
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.ReferenceCard
import com.example.ui.viewmodel.SearchUiState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSearchScreen(
    searchState: SearchUiState,
    allReferences: List<ReferenceEntity>,
    isLiveGeminiConnected: Boolean,
    onQueryChange: (String) -> Unit,
    onRunSearch: (String, String?) -> Unit,
    onOpenReference: (String) -> Unit,
    onToggleFavorite: (ReferenceEntity) -> Unit
) {
    val exampleQueries = listOf(
        "Black oversized T-shirts with back graphics",
        "Beige relaxed-fit trousers",
        "Polo shirts with contrast collars",
        "Minimal typography for clothing",
        "Vintage washed T-shirt designs",
        "Pajama sets with checkered patterns",
        "Minimalist embroidery",
        "Graphic designs suitable for front chest"
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        item(span = { GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Natural-Language & Visual Search", style = MaterialTheme.typography.headlineMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchState.query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Describe garment, fit, print, or color...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "Clear query")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("smart_search_input")
                    )
                    Button(
                        onClick = { onRunSearch(searchState.query, searchState.similarAnchorId) },
                        modifier = Modifier.height(54.dp).testTag("smart_search_submit")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            AiSampleModeBanner(isLiveGeminiConnected = isLiveGeminiConnected)
        }

        // Visual Similarity Anchor Picker (Real on-device dHash + Color Histogram!)
        if (allReferences.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "VISUAL SIMILARITY ANCHOR (PERCEPTUAL HASH + COLOR HISTOGRAM)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = searchState.similarAnchorId == null,
                                onClick = { onRunSearch(searchState.query, null) },
                                label = { Text("Text Only") }
                            )
                        }
                        items(allReferences.take(12), key = { "anchor_${it.id}" }) { ref ->
                            val selected = searchState.similarAnchorId == ref.id
                            Surface(
                                modifier = Modifier
                                    .clickable {
                                        val nextAnchor = if (selected) null else ref.id
                                        onRunSearch(searchState.query, nextAnchor)
                                    },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AsyncImage(
                                        model = File(ref.thumbnailPath),
                                        contentDescription = ref.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(32.dp).clip(MaterialTheme.shapes.extraSmall)
                                    )
                                    Text(ref.title.take(16), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(end = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Example Prompt Chips
        item(span = { GridItemSpan(2) }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("EXAMPLE QUERIES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    exampleQueries.forEach { sample ->
                        Surface(
                            modifier = Modifier.clickable {
                                onQueryChange(sample)
                                onRunSearch(sample, searchState.similarAnchorId)
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (searchState.isSearching) {
            item(span = { GridItemSpan(2) }) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (searchState.hasRunSearch && searchState.results.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EditorialEmptyState(
                    title = "No matching references",
                    subtitle = "Try broader keywords, select a visual similarity anchor, or import new references."
                )
            }
        } else if (searchState.results.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Text(
                    "RESULTS (${searchState.results.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(searchState.results, key = { "res_${it.first.id}" }) { (ref, score) ->
                ReferenceCard(
                    reference = ref,
                    similarityScore = score,
                    onClick = { onOpenReference(ref.id) },
                    onToggleFavorite = { onToggleFavorite(ref) },
                    useNaturalAspect = false
                )
            }
        }
    }
}
