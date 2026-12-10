package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.ui.i18n.LocalAppStrings

@Composable
fun SettingsScreen(
  preferences: UserPreferences,
  storesCount: Int,
  catalogMessage: String?,
  onThemeModeChange: (ThemeMode) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onSaveGithubRepo: (String, String) -> Unit,
  onAutoCheckUpdatesChange: (Boolean) -> Unit,
  onCheckForUpdates: () -> Unit,
  onSyncRemoteStores: (String) -> Unit,
  onResetDefaultStores: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var ownerInput by remember(preferences.githubOwner) { mutableStateOf(preferences.githubOwner) }
  var repoInput by remember(preferences.githubRepo) { mutableStateOf(preferences.githubRepo) }
  var remoteUrlInput by
    remember(preferences.remoteStoresUrl) { mutableStateOf(preferences.remoteStoresUrl) }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = strings.settingsTitle,
        style = MaterialTheme.typography.headlineMedium,
      )
      Spacer(modifier = Modifier.height(10.dp))

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
      ) {
        // Appearance & Language
        item {
          SettingsSectionCard(title = strings.appearanceSection) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
              Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              val modes =
                listOf(
                  ThemeMode.SYSTEM to strings.themeSystem,
                  ThemeMode.LIGHT to strings.themeLight,
                  ThemeMode.DARK to strings.themeDark,
                )
              modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                  selected = preferences.themeMode == mode,
                  onClick = { onThemeModeChange(mode) },
                  shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                  modifier = Modifier.testTag("theme_btn_${mode.name.lowercase()}"),
                ) {
                  Text(label)
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
              Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              val langs = listOf(AppLanguage.ENGLISH to "English", AppLanguage.ARABIC to "العربية")
              langs.forEachIndexed { index, (lang, label) ->
                SegmentedButton(
                  selected = preferences.language == lang,
                  onClick = { onLanguageChange(lang) },
                  shape = SegmentedButtonDefaults.itemShape(index = index, count = langs.size),
                  modifier = Modifier.testTag("lang_btn_${lang.name.lowercase()}"),
                ) {
                  Text(label)
                }
              }
            }
          }
        }

        // In-App Auto-Updater (GitHub Releases)
        item {
          SettingsSectionCard(title = strings.updatesSection) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.currentVersionLabel, style = MaterialTheme.typography.bodyMedium)
              Text(
                text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.autoCheckUpdatesLabel,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
              )
              Switch(
                checked = preferences.autoCheckUpdates,
                onCheckedChange = onAutoCheckUpdatesChange,
                modifier = Modifier.testTag("auto_update_switch"),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = ownerInput,
              onValueChange = { ownerInput = it },
              label = { Text(strings.githubOwnerLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("github_owner_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = repoInput,
              onValueChange = { repoInput = it },
              label = { Text(strings.githubRepoLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("github_repo_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  onSaveGithubRepo(ownerInput, repoInput)
                  onCheckForUpdates()
                },
                modifier = Modifier.weight(1f).testTag("check_updates_btn"),
              ) {
                Icon(
                  Icons.Filled.SystemUpdate,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.checkUpdatesNow)
              }
            }
          }
        }

        // Store Catalog JSON
        item {
          SettingsSectionCard(title = strings.storeCatalogSection) {
            Text(
              text = "$storesCount ${strings.loadedStoresCount}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            if (!catalogMessage.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = catalogMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = remoteUrlInput,
              onValueChange = { remoteUrlInput = it },
              label = { Text(strings.remoteStoresUrlLabel) },
              placeholder = { Text("https://raw.githubusercontent.com/.../stores.json") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("remote_stores_url_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { if (remoteUrlInput.isNotBlank()) onSyncRemoteStores(remoteUrlInput) },
                enabled = remoteUrlInput.isNotBlank(),
                modifier = Modifier.weight(1f).testTag("sync_stores_btn"),
              ) {
                Icon(
                  Icons.Filled.CloudSync,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.syncStoresJson)
              }
              OutlinedButton(
                onClick = onResetDefaultStores,
                modifier = Modifier.testTag("reset_stores_btn"),
              ) {
                Icon(
                  Icons.Filled.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.resetDefaultStores)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))
      content()
    }
  }
}
