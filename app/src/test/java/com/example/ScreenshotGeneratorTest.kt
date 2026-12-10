package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BomItemEntity
import com.example.data.local.BomProjectEntity
import com.example.data.local.ThemeMode
import com.example.data.model.EgyptianStore
import com.example.data.model.ProductResult
import com.example.data.model.StoreFetchState
import com.example.data.model.StoreSearchStatus
import com.example.data.remote.StoreCatalogLoader
import com.example.ui.CompareUiState
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.BomScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.theme.ElectroHuntTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotGeneratorTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun outputDir(): File {
    val root =
      if (File("docs").exists() || File("settings.gradle.kts").exists()) File(".") else File("..")
    return File(root, "docs/screenshots").apply { mkdirs() }
  }

  private fun loadStores(): List<EgyptianStore> {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return runBlocking { StoreCatalogLoader(context).loadStores() }
  }

  private fun sampleProducts(stores: List<EgyptianStore>): List<ProductResult> {
    val byId = stores.associateBy { it.id }
    val s1 = byId["microohm"] ?: stores[0]
    val s2 = byId["makers"] ?: stores[0]
    val s3 = byId["ram"] ?: stores[0]
    val s4 = byId["future"] ?: stores[0]
    val s5 = byId["uge"] ?: stores[0]
    val s6 = byId["hdelectronics"] ?: stores[0]
    return listOf(
      ProductResult("p1", "ESP32 DevKit V1 WiFi + Bluetooth 30-Pin", 245.0, "245", null, s1.websiteUrl, true, "instock", s1, "API"),
      ProductResult("p2", "ESP32-WROOM-32 Development Board Type-C", 265.0, "265", null, s2.websiteUrl, true, "instock", s2, "API"),
      ProductResult("p3", "ESP32-S3-DevKitC-1 Dual Core N16R8", 390.0, "390", null, s5.websiteUrl, true, "instock", s5, "API"),
      ProductResult("p4", "ESP32-CAM WiFi + Bluetooth OV2640", 320.0, "320", null, s4.websiteUrl, true, "instock", s4, "API"),
      ProductResult("p5", "ESP32 NodeMCU 38-Pin CH340", 280.0, "280", null, s6.websiteUrl, false, "outofstock", s6, "API"),
      ProductResult("p6", "ESP32 Shield Expansion Breakout Board", 110.0, "110", null, s3.websiteUrl, true, "instock", s3, "API"),
    ).sortedBy { it.priceEgp }
  }

  private fun saveCapture(filename: String) {
    composeTestRule.waitForIdle()
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    val decorView = composeTestRule.activity.window.decorView
    val width = decorView.width.coerceAtLeast(1080)
    val height = decorView.height.coerceAtLeast(2200)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    composeTestRule.runOnUiThread {
      val canvas = Canvas(bitmap)
      decorView.draw(canvas)
    }
    val outFile = File(outputDir(), filename)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
  }

  @Test
  fun generateSearchListScreenshot() {
    val stores = loadStores()
    val products = sampleProducts(stores)
    val state =
      CompareUiState(
        query = "ESP32",
        inStockOnly = false,
        sortLowestPriceFirst = true,
        allResults = products,
        filteredResults = products,
        storeStatuses = stores.map { StoreSearchStatus(it, StoreFetchState.SUCCESS, 1, 320) },
        isSearching = false,
        hasSearched = true,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
        ElectroHuntTheme(themeMode = ThemeMode.PURE_OLED) {
          Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
              CompareScreen(
                state = state,
                stores = stores,
                bomIds = setOf("p1", "p6"),
                searchHistory = emptyList(),
                themeMode = ThemeMode.PURE_OLED,
                isGridView = false,
                onQueryChange = {},
                onSearch = {},
                onToggleInStockOnly = {},
                onSelectSortMode = {},
                onToggleGridView = {},
                onToggleStoreFilter = {},
                onClearStoreFilters = {},
                onToggleBomItem = {},
                onDeleteHistory = {},
                onClearHistory = {},
              )
            }
          }
        }
      }
    }
    saveCapture("search_list.png")
  }

  @Test
  fun generateSearchGridScreenshot() {
    val stores = loadStores()
    val products = sampleProducts(stores)
    val state =
      CompareUiState(
        query = "ESP32",
        inStockOnly = false,
        sortLowestPriceFirst = true,
        allResults = products,
        filteredResults = products,
        storeStatuses = stores.map { StoreSearchStatus(it, StoreFetchState.SUCCESS, 1, 320) },
        isSearching = false,
        hasSearched = true,
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
        ElectroHuntTheme(themeMode = ThemeMode.PURE_OLED) {
          Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
              CompareScreen(
                state = state,
                stores = stores,
                bomIds = setOf("p1"),
                searchHistory = emptyList(),
                themeMode = ThemeMode.PURE_OLED,
                isGridView = true,
                onQueryChange = {},
                onSearch = {},
                onToggleInStockOnly = {},
                onSelectSortMode = {},
                onToggleGridView = {},
                onToggleStoreFilter = {},
                onClearStoreFilters = {},
                onToggleBomItem = {},
                onDeleteHistory = {},
                onClearHistory = {},
              )
            }
          }
        }
      }
    }
    saveCapture("search_grid.png")
  }

  @Test
  fun generateBomCalculatorScreenshot() {
    val stores = loadStores()
    val products = sampleProducts(stores)
    val project = BomProjectEntity("project_general", "Graduation Project")
    val bomItems =
      listOf(
        BomItemEntity.fromProduct(products[1], project.id).copy(quantity = 2),
        BomItemEntity.fromProduct(products[0], project.id).copy(quantity = 1, isPurchased = true),
        BomItemEntity.fromProduct(products[2], project.id).copy(quantity = 1),
      )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
        ElectroHuntTheme(themeMode = ThemeMode.CRISP_LIGHT) {
          Surface(modifier = Modifier.fillMaxSize()) {
            BomScreen(
              projects = listOf(project),
              activeProjectId = project.id,
              allBomItems = bomItems,
              bomItems = bomItems,
              onUpdateQuantity = { _, _ -> },
              onRemoveItem = {},
              onClearBom = {},
            )
          }
        }
      }
    }
    saveCapture("bom_calculator.png")
  }

  @Test
  fun generateStoresDirectoryScreenshot() {
    val stores = loadStores()
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
        ElectroHuntTheme(themeMode = ThemeMode.CRISP_LIGHT) {
          Surface(modifier = Modifier.fillMaxSize()) {
            DirectoryScreen(stores = stores)
          }
        }
      }
    }
    saveCapture("stores_directory.png")
  }
}
