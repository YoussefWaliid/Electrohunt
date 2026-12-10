package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by
  preferencesDataStore(name = "electro_compare_prefs")

enum class ThemeMode(val isDark: Boolean) {
  PURE_OLED(true),
  CARBON_MATTE(true),
  GRAPHITE_DARK(true),
  CRISP_LIGHT(false),
}

enum class AccentColor {
  MONOCHROME,
  EMERALD,
  AMBER,
  CRIMSON,
}

enum class AppLanguage {
  ENGLISH,
  ARABIC,
}

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.PURE_OLED,
  val accentColor: AccentColor = AccentColor.MONOCHROME,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val remoteStoresUrl: String = "",
  val isGridView: Boolean = false,
  val activeBomProjectId: String = DEFAULT_BOM_PROJECT_ID,
) {
  companion object {
    const val DEFAULT_BOM_PROJECT_ID = "project_general"
  }
}

class PreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_COLOR = stringPreferencesKey("accent_color")
    val LANGUAGE = stringPreferencesKey("language")
    val REMOTE_STORES_URL = stringPreferencesKey("remote_stores_url")
    val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
    val ACTIVE_BOM_PROJECT_ID = stringPreferencesKey("active_bom_project_id")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      UserPreferences(
        themeMode = parseThemeMode(prefs[Keys.THEME_MODE]),
        accentColor =
          prefs[Keys.ACCENT_COLOR]?.let { runCatching { AccentColor.valueOf(it) }.getOrNull() }
            ?: AccentColor.MONOCHROME,
        language =
          prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.ENGLISH,
        remoteStoresUrl = prefs[Keys.REMOTE_STORES_URL] ?: "",
        isGridView = prefs[Keys.IS_GRID_VIEW] ?: false,
        activeBomProjectId =
          prefs[Keys.ACTIVE_BOM_PROJECT_ID]?.ifBlank { UserPreferences.DEFAULT_BOM_PROJECT_ID }
            ?: UserPreferences.DEFAULT_BOM_PROJECT_ID,
      )
    }

  private fun parseThemeMode(raw: String?): ThemeMode {
    if (raw == null) return ThemeMode.PURE_OLED
    return when (raw) {
      "LIGHT" -> ThemeMode.CRISP_LIGHT
      "DARK",
      "SYSTEM" -> ThemeMode.PURE_OLED
      else -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() ?: ThemeMode.PURE_OLED
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAccentColor(accent: AccentColor) {
    context.dataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setRemoteStoresUrl(url: String) {
    context.dataStore.edit { it[Keys.REMOTE_STORES_URL] = url.trim() }
  }

  suspend fun setGridView(isGrid: Boolean) {
    context.dataStore.edit { it[Keys.IS_GRID_VIEW] = isGrid }
  }

  suspend fun setActiveBomProjectId(projectId: String) {
    context.dataStore.edit { it[Keys.ACTIVE_BOM_PROJECT_ID] = projectId }
  }
}
