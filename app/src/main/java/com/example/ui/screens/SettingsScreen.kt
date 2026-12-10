package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AccentColor
import com.example.data.local.AppLanguage
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentMonoDark
import com.example.ui.theme.AccentMonoLight
import com.example.ui.theme.CarbonBackground
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrispLightBackground
import com.example.ui.theme.CrispLightOutline
import com.example.ui.theme.CrispLightSurface
import com.example.ui.theme.GraphiteBackground
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.OledBackground
import com.example.ui.theme.OledOutline
import com.example.ui.theme.OledSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  preferences: UserPreferences,
  storesCount: Int,
  catalogMessage: String?,
  onThemeModeChange: (ThemeMode) -> Unit,
  onAccentColorChange: (AccentColor) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onCheckForUpdates: () -> Unit,
  onSyncRemoteStores: (String) -> Unit,
  onResetDefaultStores: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var remoteUrlInput by
    remember(preferences.remoteStoresUrl) { mutableStateOf(preferences.remoteStoresUrl) }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = strings.settingsTitle,
        style = MaterialTheme.typography.headlineMedium,
      )
      Spacer(modifier = Modifier.height(10.dp))

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 104.dp),
      ) {
        // Multi-Black Theme & Accent Engine
        item {
          SettingsSectionCard(title = strings.appearanceSection) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
              Text(strings.baseThemeLabel, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(10.dp))

            val themeOptions =
              listOf(
                Triple(ThemeMode.PURE_OLED, strings.themePureOled, Triple(OledBackground, OledSurface, OledOutline)),
                Triple(ThemeMode.CARBON_MATTE, strings.themeCarbonMatte, Triple(CarbonBackground, CarbonSurface, CarbonOutline)),
                Triple(ThemeMode.GRAPHITE_DARK, strings.themeGraphiteDark, Triple(GraphiteBackground, GraphiteSurface, GraphiteOutline)),
                Triple(ThemeMode.CRISP_LIGHT, strings.themeCrispLight, Triple(CrispLightBackground, CrispLightSurface, CrispLightOutline)),
              )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              themeOptions.chunked(2).forEach { rowItems ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  rowItems.forEach { (mode, label, swatchColors) ->
                    val selected = preferences.themeMode == mode
                    val (bgCol, cardCol, borderCol) = swatchColors
                    Surface(
                      onClick = { onThemeModeChange(mode) },
                      shape = RoundedCornerShape(14.dp),
                      color = bgCol,
                      border =
                        BorderStroke(
                          width = if (selected) 2.dp else 1.dp,
                          color = if (selected) MaterialTheme.colorScheme.primary else borderCol,
                        ),
                      modifier =
                        Modifier.weight(1f)
                          .minimumInteractiveComponentSize()
                          .testTag("theme_btn_${mode.name.lowercase()}"),
                    ) {
                      Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier =
                              Modifier.size(width = 36.dp, height = 18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(cardCol)
                                .border(1.dp, borderCol, RoundedCornerShape(5.dp))
                          )
                          if (selected) {
                            Box(
                              modifier =
                                Modifier.size(18.dp)
                                  .clip(CircleShape)
                                  .background(MaterialTheme.colorScheme.primary),
                              contentAlignment = Alignment.Center,
                            ) {
                              Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp),
                              )
                            }
                          }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                          text = label,
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                          color = if (mode.isDark) Color.White else Color(0xFF111113),
                        )
                      }
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(strings.accentColorLabel, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))

            val accentOptions =
              listOf(
                Triple(
                  AccentColor.MONOCHROME,
                  strings.accentMonochrome,
                  if (preferences.themeMode.isDark) AccentMonoDark else AccentMonoLight,
                ),
                Triple(AccentColor.EMERALD, strings.accentEmerald, AccentEmerald),
                Triple(AccentColor.AMBER, strings.accentAmber, AccentAmber),
                Triple(AccentColor.CRIMSON, strings.accentCrimson, AccentCrimson),
              )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              accentOptions.forEach { (accent, label, swatch) ->
                val selected = preferences.accentColor == accent
                Surface(
                  onClick = { onAccentColorChange(accent) },
                  shape = RoundedCornerShape(999.dp),
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                  border =
                    BorderStroke(
                      width = if (selected) 1.5.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                    ),
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .testTag("accent_btn_${accent.name.lowercase()}"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(16.dp)
                          .clip(CircleShape)
                          .background(swatch)
                          .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (selected) {
                        Icon(
                          imageVector = Icons.Filled.Check,
                          contentDescription = null,
                          tint =
                            if (accent == AccentColor.MONOCHROME && preferences.themeMode.isDark)
                              Color.Black
                            else Color.White,
                          modifier = Modifier.size(11.dp),
                        )
                      }
                    }
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge,
                      color =
                        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                    )
                  }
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

        // Simplified In-App Auto-Updater (Hardcoded repo + Always Auto-Check on Startup)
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

            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = onCheckForUpdates,
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("check_updates_btn"),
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
              shape = RoundedCornerShape(12.dp),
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
                shape = RoundedCornerShape(12.dp),
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("sync_stores_btn"),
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
                shape = RoundedCornerShape(12.dp),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("reset_stores_btn"),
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
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
