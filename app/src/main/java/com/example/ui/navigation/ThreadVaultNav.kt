package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopSection(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showInBottomBar: Boolean = false
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, true),
    ALL_REFERENCES("all_references", "All References", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, true),
    GARMENTS("garments", "Garments", Icons.Filled.Checkroom, Icons.Outlined.Checkroom, false),
    DESIGN_LIBRARY("design_library", "Design Library", Icons.Filled.Palette, Icons.Outlined.Palette, false),
    SCREENSHOT_INBOX("screenshot_inbox", "Screenshot Inbox", Icons.Filled.Inbox, Icons.Outlined.Inbox, true),
    COLLECTIONS("collections", "Collections", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, true),
    FAVORITES("favorites", "Favorites", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, false),
    AI_SEARCH("ai_search", "AI Search", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, true),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, false)
}

object DetailRoutes {
    const val REFERENCE_DETAIL = "reference_detail/{referenceId}"
    const val REFERENCE_REVIEW = "reference_review/{referenceId}"
    const val COLLECTION_DETAIL = "collection_detail/{collectionId}"
    const val IMPORT_HUB = "import_hub"

    fun referenceDetail(id: String) = "reference_detail/$id"
    fun referenceReview(id: String) = "reference_review/$id"
    fun collectionDetail(id: String) = "collection_detail/$id"
}
