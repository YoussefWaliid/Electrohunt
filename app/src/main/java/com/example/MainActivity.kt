package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
  val bomProjects by viewModel.bomProjects.collectAsStateWithLifecycle()
  val allBomItems by viewModel.allBomItems.collectAsStateWithLifecycle()
  val activeBomItems by viewModel.activeBomItems.collectAsStateWithLifecycle()
  val activeBomProductIds by viewModel.activeBomProductIds.collectAsStateWithLifecycle()
  val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
  val updateDialogState by viewModel.updateDialogState.collectAsStateWithLifecycle()
  val catalogMessage by viewModel.catalogMessage.collectAsStateWithLifecycle()

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val isArabic = preferences.language == AppLanguage.ARABIC
  val strings = if (isArabic) ArabicStrings else EnglishStrings
  val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalAppStrings provides strings,
    LocalLayoutDirection provides layoutDir,
  ) {
    ElectroHuntTheme(
      themeMode = preferences.themeMode,
      accentColor = preferences.accentColor,
      isArabic = isArabic,
    ) {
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
            badgeCount = activeBomItems.sumOf { it.quantity },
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

        Box(modifier = Modifier.fillMaxSize()) {
          Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
              TopAppBar(
                title = {
                  Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                },
                actions = {
                  Surface(
                    onClick = {
                      viewModel.setLanguage(
                        if (isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC
                      )
                    },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                      val modes = ThemeMode.entries
                      val next = modes[(modes.indexOf(preferences.themeMode) + 1) % modes.size]
                      viewModel.setThemeMode(next)
                    },
                    modifier = Modifier.testTag("topbar_theme_toggle"),
                  ) {
                    Icon(
                      imageVector =
                        if (preferences.themeMode.isDark) Icons.Filled.LightMode
                        else Icons.Filled.DarkMode,
                      contentDescription = strings.baseThemeLabel,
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
          ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              if (useRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                  tabs.forEach { tab ->
                    val selected = isRouteSelected(currentDestination, tab.route)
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
                    bomIds = activeBomProductIds,
                    bomProjects = bomProjects,
                    activeBomProjectId = preferences.activeBomProjectId,
                    searchHistory = searchHistory,
                    themeMode = preferences.themeMode,
                    isGridView = preferences.isGridView,
                    onQueryChange = viewModel::updateQuery,
                    onSearch = viewModel::search,
                    onToggleInStockOnly = viewModel::toggleInStockOnly,
                    onSelectSortMode = viewModel::toggleSortLowestPrice,
                    onToggleGridView = viewModel::toggleGridView,
                    onToggleStoreFilter = viewModel::toggleStoreFilter,
                    onClearStoreFilters = viewModel::clearStoreFilters,
                    onToggleBomItem = viewModel::toggleBomItem,
                    onAddProductToProject = viewModel::addProductToProject,
                    onCreateBomProject = { viewModel.createBomProject(it) },
                    onDeleteHistory = viewModel::deleteSearchHistory,
                    onClearHistory = viewModel::clearSearchHistory,
                  )
                }
                composable<BomRoute> {
                  BomScreen(
                    projects = bomProjects,
                    activeProjectId = preferences.activeBomProjectId,
                    allBomItems = allBomItems,
                    bomItems = activeBomItems,
                    onSelectProject = viewModel::selectBomProject,
                    onCreateProject = { viewModel.createBomProject(it) },
                    onRenameProject = viewModel::renameBomProject,
                    onDeleteProject = viewModel::deleteBomProject,
                    onTogglePurchased = viewModel::toggleItemPurchased,
                    onUpdateQuantity = viewModel::updateBomQuantity,
                    onRemoveItem = viewModel::removeBomItem,
                    onClearBom = viewModel::clearActiveBomProject,
                  )
                }
                composable<DirectoryRoute> { DirectoryScreen(stores = stores) }
                composable<SettingsRoute> {
                  SettingsScreen(
                    preferences = preferences,
                    storesCount = stores.size,
                    catalogMessage = catalogMessage,
                    onThemeModeChange = viewModel::setThemeMode,
                    onAccentColorChange = viewModel::setAccentColor,
                    onLanguageChange = viewModel::setLanguage,
                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                    onSyncRemoteStores = viewModel::syncRemoteStores,
                    onResetDefaultStores = viewModel::resetStoresToDefault,
                  )
                }
              }
            }
          }

          if (!useRail) {
            FloatingPillNavigationBar(
              tabs = tabs,
              currentDestination = currentDestination,
              onSelectTab = ::navigateTo,
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(horizontal = 20.dp, vertical = 12.dp),
            )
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

private fun isRouteSelected(
  destination: androidx.navigation.NavDestination?,
  route: Any,
): Boolean =
  when (route) {
    CompareRoute -> destination?.hasRoute<CompareRoute>() == true
    BomRoute -> destination?.hasRoute<BomRoute>() == true
    DirectoryRoute -> destination?.hasRoute<DirectoryRoute>() == true
    SettingsRoute -> destination?.hasRoute<SettingsRoute>() == true
    else -> false
  }

@Composable
private fun FloatingPillNavigationBar(
  tabs: List<NavTabItem>,
  currentDestination: androidx.navigation.NavDestination?,
  onSelectTab: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().widthIn(max = 480.dp),
    shape = RoundedCornerShape(32.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shadowElevation = 10.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val selected = isRouteSelected(currentDestination, tab.route)
        val containerColor by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
            label = "nav_pill_bg",
          )
        val contentColor by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            label = "nav_pill_fg",
          )

        Surface(
          onClick = { onSelectTab(tab.route) },
          shape = RoundedCornerShape(24.dp),
          color = containerColor,
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag(tab.testTag),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TabIcon(
              selected = selected,
              tab = tab,
              tint = contentColor,
            )
            if (selected) {
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TabIcon(
  selected: Boolean,
  tab: NavTabItem,
  tint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
) {
  val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
  val resolvedTint =
    if (tint == androidx.compose.ui.graphics.Color.Unspecified) {
      if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    } else tint

  if (tab.badgeCount > 0) {
    BadgedBox(badge = { Badge { Text(tab.badgeCount.toString()) } }) {
      Icon(
        imageVector = icon,
        contentDescription = tab.label,
        tint = resolvedTint,
        modifier = Modifier.size(20.dp),
      )
    }
  } else {
    Icon(
      imageVector = icon,
      contentDescription = tab.label,
      tint = resolvedTint,
      modifier = Modifier.size(20.dp),
    )
  }
}
