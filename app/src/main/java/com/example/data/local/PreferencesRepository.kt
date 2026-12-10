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

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class AppLanguage {
  ENGLISH,
  ARABIC,
}

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val githubOwner: String = DEFAULT_GITHUB_OWNER,
  val githubRepo: String = DEFAULT_GITHUB_REPO,
  val autoCheckUpdates: Boolean = true,
  val remoteStoresUrl: String = "",
  val isGridView: Boolean = false,
) {
  companion object {
    const val DEFAULT_GITHUB_OWNER = "YoussefWaliid"
    const val DEFAULT_GITHUB_REPO = "Electrohunt"
  }
}

class PreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LANGUAGE = stringPreferencesKey("language")
    val GITHUB_OWNER = stringPreferencesKey("github_owner")
    val GITHUB_REPO = stringPreferencesKey("github_repo")
    val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    val REMOTE_STORES_URL = stringPreferencesKey("remote_stores_url")
    val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.dataStore.data.map { prefs ->
      UserPreferences(
        themeMode =
          prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM,
        language =
          prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.ENGLISH,
        githubOwner =
          prefs[Keys.GITHUB_OWNER]?.ifBlank { UserPreferences.DEFAULT_GITHUB_OWNER }
            ?: UserPreferences.DEFAULT_GITHUB_OWNER,
        githubRepo =
          prefs[Keys.GITHUB_REPO]?.ifBlank { UserPreferences.DEFAULT_GITHUB_REPO }
            ?: UserPreferences.DEFAULT_GITHUB_REPO,
        autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
        remoteStoresUrl = prefs[Keys.REMOTE_STORES_URL] ?: "",
        isGridView = prefs[Keys.IS_GRID_VIEW] ?: false,
      )
    }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setGithubRepoConfig(owner: String, repo: String) {
    context.dataStore.edit {
      it[Keys.GITHUB_OWNER] = owner.trim().trim('/')
      it[Keys.GITHUB_REPO] = repo.trim().trim('/')
    }
  }

  suspend fun setAutoCheckUpdates(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
  }

  suspend fun setRemoteStoresUrl(url: String) {
    context.dataStore.edit { it[Keys.REMOTE_STORES_URL] = url.trim() }
  }

  suspend fun setGridView(isGrid: Boolean) {
    context.dataStore.edit { it[Keys.IS_GRID_VIEW] = isGrid }
  }
}
