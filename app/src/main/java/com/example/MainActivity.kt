package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppLanguage
import com.example.data.local.ThemeMode
import com.example.ui.ElectroViewModel
import com.example.ui.components.UpdateDialogHost
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.BomRoute
import com.example.ui.navigation.CompareRoute
import com.example.ui.navigation.DirectoryRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.BomScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ElectroHuntTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { ElectroHuntApp() }
  }
}

private data class NavTabItem(
  val route: Any,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val badgeCount: Int = 0,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElectroHuntApp(viewModel: ElectroViewModel = viewModel()) {
  val preferences by viewModel.preferences.collectAsStateWithLifecycle()
  val compareState by viewModel.compareState.collectAsStateWithLifecycle()
  val stores by viewModel.stores.collectAsStateWithLifecycle()
  val bomItems by viewModel.bomItems.collectAsStateWithLifecycle()
  val bomIds by viewModel.bomIds.collectAsStateWithLifecycle()
  val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
  val updateDialogState by viewModel.updateDialogState.collectAsStateWithLifecycle()
  val catalogMessage by viewModel.catalogMessage.collectAsStateWithLifecycle()

  val isArabic = preferences.language == AppLanguage.ARABIC
  val strings = if (isArabic) ArabicStrings else EnglishStrings
  val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalAppStrings provides strings,
    LocalLayoutDirection provides layoutDir,
  ) {
    ElectroHuntTheme(themeMode = preferences.themeMode, isArabic = isArabic) {
      val navController = rememberNavController()
      val backStackEntry by navController.currentBackStackEntryAsState()
      val currentDestination = backStackEntry?.destination

      val tabs =
        listOf(
          NavTabItem(
            route = CompareRoute,
            label = strings.navCompare,
            selectedIcon = Icons.Filled.Search,
            unselectedIcon = Icons.Outlined.Search,
            testTag = "nav_compare",
          ),
          NavTabItem(
            route = BomRoute,
            label = strings.navBom,
            selectedIcon = Icons.Filled.Bookmark,
            unselectedIcon = Icons.Outlined.BookmarkBorder,
            testTag = "nav_bom",
            badgeCount = bomItems.sumOf { it.quantity },
          ),
          NavTabItem(
            route = DirectoryRoute,
            label = strings.navDirectory,
            selectedIcon = Icons.Filled.Store,
            unselectedIcon = Icons.Outlined.Store,
            testTag = "nav_directory",
          ),
          NavTabItem(
            route = SettingsRoute,
            label = strings.navSettings,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings",
          ),
        )

      fun navigateTo(route: Any) {
        navController.navigate(route) {
          popUpTo(navController.graph.findStartDestination().id) { saveState = true }
          launchSingleTop = true
          restoreState = true
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets.safeDrawing,
          topBar = {
            TopAppBar(
              title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
              },
              actions = {
                // Quick language chip
                Surface(
                  onClick = {
                    viewModel.setLanguage(
                      if (isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                    )
                  },
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.testTag("topbar_lang_toggle"),
                ) {
                  Text(
                    text = if (isArabic) "EN" else "عربي",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                  onClick = {
                    val next =
                      if (preferences.themeMode == ThemeMode.DARK) ThemeMode.LIGHT
                      else ThemeMode.DARK
                    viewModel.setThemeMode(next)
                  },
                  modifier = Modifier.testTag("topbar_theme_toggle"),
                ) {
                  Icon(
                    imageVector =
                      if (preferences.themeMode == ThemeMode.DARK) Icons.Filled.LightMode
                      else Icons.Filled.DarkMode,
                    contentDescription = strings.themeLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.background
                ),
            )
          },
          bottomBar = {
            if (!useRail) {
              NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEach { tab ->
                  val selected =
                    when (tab.route) {
                      CompareRoute -> currentDestination?.hasRoute<CompareRoute>() == true
                      BomRoute -> currentDestination?.hasRoute<BomRoute>() == true
                      DirectoryRoute -> currentDestination?.hasRoute<DirectoryRoute>() == true
                      SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                      else -> false
                    }
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateTo(tab.route) },
                    icon = {
                      TabIcon(
                        selected = selected,
                        tab = tab,
                      )
                    },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag(tab.testTag),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useRail) {
              NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEach { tab ->
                  val selected =
                    when (tab.route) {
                      CompareRoute -> currentDestination?.hasRoute<CompareRoute>() == true
                      BomRoute -> currentDestination?.hasRoute<BomRoute>() == true
                      DirectoryRoute -> currentDestination?.hasRoute<DirectoryRoute>() == true
                      SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                      else -> false
                    }
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateTo(tab.route) },
                    icon = { TabIcon(selected = selected, tab = tab) },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag(tab.testTag),
                  )
                }
              }
            }

            NavHost(
              navController = navController,
              startDestination = CompareRoute,
              modifier = Modifier.weight(1f),
            ) {
              composable<CompareRoute> {
                CompareScreen(
                  state = compareState,
                  stores = stores,
                  bomIds = bomIds,
                  searchHistory = searchHistory,
                  themeMode = preferences.themeMode,
                  isGridView = preferences.isGridView,
                  onQueryChange = viewModel::updateQuery,
                  onSearch = viewModel::search,
                  onToggleInStockOnly = viewModel::toggleInStockOnly,
                  onToggleSortLowestPrice = viewModel::toggleSortLowestPrice,
                  onToggleGridView = viewModel::toggleGridView,
                  onToggleStoreFilter = viewModel::toggleStoreFilter,
                  onClearStoreFilters = viewModel::clearStoreFilters,
                  onToggleBomItem = viewModel::toggleBomItem,
                  onDeleteHistory = viewModel::deleteSearchHistory,
                  onClearHistory = viewModel::clearSearchHistory,
                )
              }
              composable<BomRoute> {
                BomScreen(
                  bomItems = bomItems,
                  onUpdateQuantity = viewModel::updateBomQuantity,
                  onRemoveItem = viewModel::removeBomItem,
                  onClearBom = viewModel::clearBom,
                )
              }
              composable<DirectoryRoute> { DirectoryScreen(stores = stores) }
              composable<SettingsRoute> {
                SettingsScreen(
                  preferences = preferences,
                  storesCount = stores.size,
                  catalogMessage = catalogMessage,
                  onThemeModeChange = viewModel::setThemeMode,
                  onLanguageChange = viewModel::setLanguage,
                  onSaveGithubRepo = viewModel::saveGithubRepo,
                  onAutoCheckUpdatesChange = viewModel::setAutoCheckUpdates,
                  onCheckForUpdates = { owner, repo ->
                    viewModel.checkForUpdates(manual = true, overrideOwner = owner, overrideRepo = repo)
                  },
                  onSyncRemoteStores = viewModel::syncRemoteStores,
                  onResetDefaultStores = viewModel::resetStoresToDefault,
                )
              }
            }
          }
        }
      }

      UpdateDialogHost(
        state = updateDialogState,
        onDownload = viewModel::startUpdateDownload,
        onInstall = viewModel::installDownloadedApk,
        onDismiss = viewModel::dismissUpdateDialog,
      )
    }
  }
}

@Composable
private fun TabIcon(selected: Boolean, tab: NavTabItem) {
  val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
  if (tab.badgeCount > 0) {
    BadgedBox(badge = { Badge { Text(tab.badgeCount.toString()) } }) {
      Icon(imageVector = icon, contentDescription = tab.label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = tab.label)
  }
}
