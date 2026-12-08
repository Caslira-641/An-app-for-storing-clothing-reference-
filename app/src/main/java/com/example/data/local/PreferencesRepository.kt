package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.GalleryLayoutMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "threadvault_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val autoAnalyzeOnImport: Boolean = true,
    val sendUploadsToInbox: Boolean = true,
    val gridColumns: Int = 2,
    val galleryLayoutMode: GalleryLayoutMode = GalleryLayoutMode.MASONRY,
    val duplicateWarnThresholdPercent: Int = 82
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_ANALYZE = booleanPreferencesKey("auto_analyze_on_import")
        val SEND_TO_INBOX = booleanPreferencesKey("send_uploads_to_inbox")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GALLERY_LAYOUT = stringPreferencesKey("gallery_layout_mode")
        val DUP_THRESHOLD = intPreferencesKey("duplicate_threshold")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name
        val layoutStr = prefs[Keys.GALLERY_LAYOUT] ?: GalleryLayoutMode.MASONRY.name
        UserPreferences(
            themeMode = AppThemeMode.entries.firstOrNull { it.name == themeStr } ?: AppThemeMode.LIGHT,
            autoAnalyzeOnImport = prefs[Keys.AUTO_ANALYZE] ?: true,
            sendUploadsToInbox = prefs[Keys.SEND_TO_INBOX] ?: true,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 2).coerceIn(2, 4),
            galleryLayoutMode = GalleryLayoutMode.entries.firstOrNull { it.name == layoutStr }
                ?: GalleryLayoutMode.MASONRY,
            duplicateWarnThresholdPercent = (prefs[Keys.DUP_THRESHOLD] ?: 82).coerceIn(70, 99)
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoAnalyze(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ANALYZE] = enabled }
    }

    suspend fun setSendToInbox(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEND_TO_INBOX] = enabled }
    }

    suspend fun setGridColumns(cols: Int) {
        context.dataStore.edit { it[Keys.GRID_COLUMNS] = cols.coerceIn(2, 4) }
    }

    suspend fun setGalleryLayout(mode: GalleryLayoutMode) {
        context.dataStore.edit { it[Keys.GALLERY_LAYOUT] = mode.name }
    }

    suspend fun setDuplicateThreshold(percent: Int) {
        context.dataStore.edit { it[Keys.DUP_THRESHOLD] = percent.coerceIn(70, 99) }
    }
}
