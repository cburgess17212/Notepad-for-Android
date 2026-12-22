package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EditorFontFamily
import com.example.data.model.EditorFontSize
import com.example.data.model.NotesViewMode
import com.example.data.model.SortOrder
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "folio_notes_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val EDITOR_FONT_SIZE = stringPreferencesKey("editor_font_size")
        val EDITOR_FONT_FAMILY = stringPreferencesKey("editor_font_family")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }

    val userPreferences: Flow<UserPreferences> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = prefs[Keys.THEME_MODE]?.let { enumValueOrNull<ThemeMode>(it) }
                    ?: ThemeMode.SYSTEM,
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                editorFontSize = prefs[Keys.EDITOR_FONT_SIZE]?.let { enumValueOrNull<EditorFontSize>(it) }
                    ?: EditorFontSize.MEDIUM,
                editorFontFamily = prefs[Keys.EDITOR_FONT_FAMILY]?.let { enumValueOrNull<EditorFontFamily>(it) }
                    ?: EditorFontFamily.SANS_SERIF,
                viewMode = prefs[Keys.VIEW_MODE]?.let { enumValueOrNull<NotesViewMode>(it) }
                    ?: NotesViewMode.LIST,
                sortOrder = prefs[Keys.SORT_ORDER]?.let { enumValueOrNull<SortOrder>(it) }
                    ?: SortOrder.MODIFIED_DESC
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setEditorFontSize(size: EditorFontSize) {
        context.settingsDataStore.edit { it[Keys.EDITOR_FONT_SIZE] = size.name }
    }

    suspend fun setEditorFontFamily(family: EditorFontFamily) {
        context.settingsDataStore.edit { it[Keys.EDITOR_FONT_FAMILY] = family.name }
    }

    suspend fun setViewMode(mode: NotesViewMode) {
        context.settingsDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.settingsDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? {
        return try {
            enumValueOf<T>(name)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
