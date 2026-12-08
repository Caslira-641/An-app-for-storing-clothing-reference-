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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionReferenceCrossRef
import com.example.data.local.ReferenceEntity
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.ReferenceCard
import java.io.File

@Composable
fun CollectionsScreen(
    collections: List<CollectionEntity>,
    allReferences: List<ReferenceEntity>,
    crossRefs: List<CollectionReferenceCrossRef>,
    onCreateCollection: (String, String, String) -> Unit,
    onOpenCollection: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(collections, search) {
        if (search.isBlank()) collections
        else collections.filter {
            it.name.contains(search, true) ||
                it.description.contains(search, true) ||
                it.notes.contains(search, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search collections...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.height(54.dp).testTag("create_collection_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EditorialEmptyState(
                    title = "No collections yet",
                    subtitle = "Create moodboards like Summer 2027, Oversized Fits, Polo Inspiration, or Vintage Graphics.",
                    actionLabel = "Create Collection",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { col ->
                val itemCount = crossRefs.count { it.collectionId == col.id }
                val coverPath = allReferences.firstOrNull { it.id == col.coverReferenceId }?.thumbnailPath
                    ?: crossRefs.firstOrNull { it.collectionId == col.id }?.let { cr ->
                        allReferences.firstOrNull { it.id == cr.referenceId }?.thumbnailPath
                    }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCollection(col.id) }
                        .testTag("collection_card_${col.id}"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (coverPath != null && File(coverPath).exists()) {
                            AsyncImage(
                                model = File(coverPath),
                                contentDescription = col.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(84.dp).clip(MaterialTheme.shapes.small)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(col.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (col.description.isNotBlank()) {
                                Text(col.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Text("$itemCount REFERENCE(S)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Personal Direction Notes") }, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreateCollection(name, desc, notes)
                        showCreateDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    collection: CollectionEntity,
    references: List<ReferenceEntity>,
    onBack: () -> Unit,
    onUpdateCollection: (CollectionEntity) -> Unit,
    onDeleteCollection: () -> Unit,
    onOpenReference: (String) -> Unit,
    onRemoveReference: (String) -> Unit,
    onToggleFavorite: (ReferenceEntity) -> Unit
) {
    var notes by remember(collection.id, collection.notes) { mutableStateOf(collection.notes) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(collection.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onDeleteCollection) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete collection", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (collection.description.isNotBlank()) {
                        Text(collection.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Collection Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onUpdateCollection(collection.copy(notes = notes)) }) {
                            Text("Save Notes")
                        }
                    }
                }
            }

            if (references.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EditorialEmptyState(
                        title = "Collection is empty",
                        subtitle = "Open any reference in your archive and tap Collections to pin it here."
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(references, key = { it.id }) { ref ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ReferenceCard(
                                reference = ref,
                                onClick = { onOpenReference(ref.id) },
                                onToggleFavorite = { onToggleFavorite(ref) },
                                useNaturalAspect = false
                            )
                            TextButton(onClick = { onRemoveReference(ref.id) }) {
                                Text("Remove from board", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
