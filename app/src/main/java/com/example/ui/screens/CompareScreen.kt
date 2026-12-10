package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BomProjectEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.ThemeMode
import com.example.data.model.EgyptianStore
import com.example.data.model.ProductResult
import com.example.data.model.StoreFetchState
import com.example.data.model.StoreSearchStatus
import com.example.ui.CompareUiState
import com.example.ui.components.ProductQuickViewSheet
import com.example.ui.components.ProductResultCard
import com.example.ui.components.ShimmerProductPlaceholder
import com.example.ui.i18n.LocalAppStrings

private val POPULAR_CHIPS =
  listOf("ESP32", "INMP441", "LM2596", "Arduino Uno", "HC-SR04", "DHT22", "STM32", "TP4056")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompareScreen(
  state: CompareUiState,
  stores: List<EgyptianStore>,
  bomIds: Set<String>,
  bomProjects: List<BomProjectEntity> = emptyList(),
  activeBomProjectId: String = "",
  searchHistory: List<SearchHistoryEntity>,
  themeMode: ThemeMode,
  isGridView: Boolean,
  onQueryChange: (String) -> Unit,
  onSearch: (String?) -> Unit,
  onToggleInStockOnly: () -> Unit,
  onSelectSortMode: (Boolean) -> Unit,
  onToggleGridView: () -> Unit,
  onToggleStoreFilter: (String) -> Unit,
  onClearStoreFilters: () -> Unit,
  onToggleBomItem: (ProductResult) -> Unit,
  onAddProductToProject: (ProductResult, String) -> Unit = { p, _ -> onToggleBomItem(p) },
  onCreateBomProject: (String) -> Unit = {},
  onDeleteHistory: (String) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val keyboardController = LocalSoftwareKeyboardController.current
  var showStoreStatusSheet by remember { mutableStateOf(false) }
  var showStoreFilterSheet by remember { mutableStateOf(false) }
  var quickViewProduct by remember { mutableStateOf<ProductResult?>(null) }

  val lowestInStockId =
    remember(state.filteredResults) {
      val inStockItems = state.filteredResults.filter { it.inStock && it.priceEgp != null }
      val coreItems = inStockItems.filter { !it.isAccessoryOrKit && it.relevanceScore >= 60 }
      (coreItems.ifEmpty { inStockItems })
        .minByOrNull { it.priceEgp ?: Double.MAX_VALUE }
        ?.id
    }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 700.dp
    val gridColumns =
      when {
        isGridView && isWide -> 3
        isGridView -> 2
        isWide -> 2
        else -> 1
      }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp)) {
        Spacer(modifier = Modifier.height(6.dp))

        // Modern Rounded Search Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = {
              Text(
                strings.searchPlaceholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            leadingIcon = {
              Icon(imageVector = Icons.Filled.Search, contentDescription = strings.searchButton)
            },
            trailingIcon = {
              if (state.query.isNotEmpty()) {
                IconButton(
                  onClick = { onQueryChange("") },
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_search_btn"),
                ) {
                  Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions =
              KeyboardActions(
                onSearch = {
                  keyboardController?.hide()
                  onSearch(null)
                }
              ),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
              ),
            modifier = Modifier.weight(1f).testTag("search_input"),
          )

          Button(
            onClick = {
              keyboardController?.hide()
              onSearch(null)
            },
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("search_submit_btn"),
          ) {
            Text(strings.searchButton)
          }
        }

        // Quick Recent Search Chips directly below Search Bar when searched
        if (state.hasSearched && searchHistory.isNotEmpty()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(top = 6.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            searchHistory.take(6).forEach { entry ->
              Surface(
                onClick = {
                  keyboardController?.hide()
                  onSearch(entry.query)
                },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.testTag("recent_chip_${entry.query}"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = entry.query,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        // Filter Bar + Grid/List View Toggle
        AnimatedVisibility(visible = state.hasSearched) {
          Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FilterChip(
                  selected = state.inStockOnly,
                  onClick = onToggleInStockOnly,
                  label = { Text(strings.inStockOnly) },
                  leadingIcon =
                    if (state.inStockOnly) {
                      {
                        Icon(
                          imageVector = Icons.Filled.Check,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    } else null,
                  modifier = Modifier.testTag("filter_in_stock_chip"),
                )

                FilterChip(
                  selected = state.sortLowestPriceFirst,
                  onClick = { onSelectSortMode(true) },
                  label = { Text(strings.sortLowestPrice) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.ArrowDownward,
                      contentDescription = null,
                      modifier = Modifier.size(15.dp),
                    )
                  },
                  modifier = Modifier.testTag("filter_lowest_price_chip"),
                )

                FilterChip(
                  selected = !state.sortLowestPriceFirst,
                  onClick = { onSelectSortMode(false) },
                  label = { Text(strings.sortBestMatch) },
                  leadingIcon =
                    if (!state.sortLowestPriceFirst) {
                      {
                        Icon(
                          imageVector = Icons.Filled.Check,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    } else null,
                  modifier = Modifier.testTag("filter_best_match_chip"),
                )

                FilterChip(
                  selected = state.selectedStoreIds.isNotEmpty(),
                  onClick = { showStoreFilterSheet = true },
                  label = {
                    val countLabel =
                      if (state.selectedStoreIds.isEmpty()) strings.allStores
                      else "${strings.filterByStore} (${state.selectedStoreIds.size})"
                    Text(countLabel)
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.FilterList,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  modifier = Modifier.testTag("filter_stores_chip"),
                )

                val respondedCount =
                  state.storeStatuses.count { it.state != StoreFetchState.LOADING }
                val totalCount = state.storeStatuses.size
                AssistChip(
                  onClick = { showStoreStatusSheet = true },
                  label = {
                    Text(
                      "$respondedCount/$totalCount ${strings.storesResponded} • ${state.filteredResults.size} ${strings.resultsFound}"
                    )
                  },
                  leadingIcon = {
                    if (state.isSearching) {
                      CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  },
                  modifier = Modifier.testTag("store_status_chip"),
                )
              }

              // Grid / List View Toggle Button
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                IconButton(
                  onClick = onToggleGridView,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("view_mode_toggle"),
                ) {
                  Icon(
                    imageVector =
                      if (isGridView) Icons.AutoMirrored.Filled.ViewList
                      else Icons.Filled.GridView,
                    contentDescription =
                      if (isGridView) strings.switchToListView else strings.switchToGridView,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            if (state.isSearching && state.storeStatuses.isNotEmpty()) {
              val progress =
                state.storeStatuses.count { it.state != StoreFetchState.LOADING }.toFloat() /
                  state.storeStatuses.size.toFloat()
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main Content Area
        if (!state.hasSearched) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 104.dp),
          ) {
            if (searchHistory.isNotEmpty()) {
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = strings.recentSearches,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  TextButton(onClick = onClearHistory) { Text(strings.clearHistory) }
                }
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  searchHistory.forEach { entry ->
                    AssistChip(
                      onClick = {
                        keyboardController?.hide()
                        onSearch(entry.query)
                      },
                      label = { Text(entry.query) },
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.Filled.History,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      },
                      trailingIcon = {
                        Icon(
                          imageVector = Icons.Filled.Close,
                          contentDescription = "Remove",
                          modifier =
                            Modifier.size(15.dp).clickable { onDeleteHistory(entry.query) },
                        )
                      },
                    )
                  }
                }
              }
            }

            item {
              HeroWorkbenchCard(
                title = strings.heroTitle,
                subtitle = strings.heroSubtitle,
              )
            }

            item {
              Text(
                text = strings.popularComponents,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Spacer(modifier = Modifier.height(8.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                POPULAR_CHIPS.forEach { chip ->
                  AssistChip(
                    onClick = {
                      keyboardController?.hide()
                      onSearch(chip)
                    },
                    label = { Text(chip) },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Filled.Sensors,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                    modifier = Modifier.testTag("quick_chip_$chip"),
                  )
                }
              }
            }
          }
        } else if (state.filteredResults.isEmpty() && !state.isSearching) {
          EmptySearchResultsView(
            title = strings.noResultsTitle,
            subtitle = strings.noResultsSubtitle,
          )
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 104.dp),
            modifier = Modifier.fillMaxSize().testTag("results_grid"),
          ) {
            if (state.isSearching && state.filteredResults.isEmpty()) {
              items(if (isGridView) 6 else 4) {
                ShimmerProductPlaceholder(isGrid = isGridView)
              }
            }

            itemsIndexed(
              items = state.filteredResults,
              key = { _, item -> item.id },
            ) { _, product ->
              ProductResultCard(
                product = product,
                searchedQuery = state.query,
                isGridView = isGridView,
                isLowestPrice = product.id == lowestInStockId,
                isSavedInBom = bomIds.contains(product.id),
                themeMode = themeMode,
                onToggleBom = { onToggleBomItem(product) },
                onCardClick = { quickViewProduct = product },
              )
            }
          }
        }
      }
    }
  }

  quickViewProduct?.let { selectedProduct ->
    ProductQuickViewSheet(
      product = selectedProduct,
      searchedQuery = state.query,
      allResults = state.allResults,
      bomProjects = bomProjects,
      activeBomProjectId = activeBomProjectId,
      themeMode = themeMode,
      onDismiss = { quickViewProduct = null },
      onSelectProduct = { quickViewProduct = it },
      onAddToProject = onAddProductToProject,
      onCreateProject = onCreateBomProject,
    )
  }

  if (showStoreStatusSheet) {
    ModalBottomSheet(
      onDismissRequest = { showStoreStatusSheet = false },
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      StoreStatusSheetContent(
        statuses = state.storeStatuses,
        isArabic = strings.isArabic,
        onClose = { showStoreStatusSheet = false },
      )
    }
  }

  if (showStoreFilterSheet) {
    val searchableStores = stores.filter { it.searchSupported }
    ModalBottomSheet(
      onDismissRequest = { showStoreFilterSheet = false },
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.filterByStore, style = MaterialTheme.typography.titleLarge)
          TextButton(onClick = onClearStoreFilters) { Text(strings.allStores) }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.height(340.dp),
        ) {
          items(searchableStores, key = { it.id }) { store ->
            val selected = state.selectedStoreIds.contains(store.id)
            Surface(
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().clickable { onToggleStoreFilter(store.id) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = store.localizedName(strings.isArabic),
                    style = MaterialTheme.typography.titleSmall,
                  )
                  Text(
                    text = store.localizedArea(strings.isArabic),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (selected) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun HeroWorkbenchCard(title: String, subtitle: String) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
      Image(
        painter = painterResource(id = R.drawable.img_circuit_hero),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(colors = listOf(Color(0x22000000), Color(0xE608080A)))
            )
      )
      Column(
        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.9f),
        )
      }
    }
  }
}

@Composable
private fun EmptySearchResultsView(title: String, subtitle: String) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.Store,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
      modifier = Modifier.size(56.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun StoreStatusSheetContent(
  statuses: List<StoreSearchStatus>,
  isArabic: Boolean,
  onClose: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(strings.storeStatusTitle, style = MaterialTheme.typography.titleLarge)
      TextButton(onClick = onClose) { Text("OK") }
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    LazyColumn(
      modifier = Modifier.fillMaxWidth().height(360.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(statuses, key = { it.store.id }) { item ->
        val statusLabel =
          when (item.state) {
            StoreFetchState.LOADING -> strings.statusLoading
            StoreFetchState.SUCCESS -> "${strings.statusSuccess} (${item.resultCount})"
            StoreFetchState.EMPTY -> strings.statusEmpty
            StoreFetchState.TIMEOUT -> strings.statusTimeout
            StoreFetchState.ERROR -> strings.statusError
            StoreFetchState.SKIPPED -> "-"
          }
        val statusColor =
          when (item.state) {
            StoreFetchState.SUCCESS -> MaterialTheme.colorScheme.primary
            StoreFetchState.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
            StoreFetchState.TIMEOUT,
            StoreFetchState.ERROR -> MaterialTheme.colorScheme.error
            StoreFetchState.LOADING,
            StoreFetchState.SKIPPED -> MaterialTheme.colorScheme.tertiary
          }
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.store.localizedName(isArabic),
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = item.store.websiteUrl,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (item.elapsedMs > 0) "$statusLabel • ${item.elapsedMs}ms" else statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor,
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(16.dp))
  }
}
