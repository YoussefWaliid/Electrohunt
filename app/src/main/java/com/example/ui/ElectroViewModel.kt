package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccentColor
import com.example.data.local.AppDatabase
import com.example.data.local.AppLanguage
import com.example.data.local.BomItemEntity
import com.example.data.local.BomProjectEntity
import com.example.data.local.BomRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.EgyptianStore
import com.example.data.model.ProductResult
import com.example.data.model.StoreFetchState
import com.example.data.model.StoreSearchStatus
import com.example.data.remote.StoreCatalogLoader
import com.example.data.remote.StoreScraperEngine
import com.example.updater.DownloadState
import com.example.updater.InAppUpdater
import com.example.updater.InstallLaunchResult
import com.example.updater.ReleaseInfo
import com.example.updater.UpdateCheckResult
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UpdateDialogState {
  data object Hidden : UpdateDialogState

  data object Checking : UpdateDialogState

  data object UpToDate : UpdateDialogState

  data class Available(val release: ReleaseInfo) : UpdateDialogState

  data class Downloading(
    val release: ReleaseInfo,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : UpdateDialogState

  data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : UpdateDialogState

  data class NeedsPermission(
    val release: ReleaseInfo,
    val settingsIntent: Intent,
  ) : UpdateDialogState

  data class Error(val message: String) : UpdateDialogState
}

data class CompareUiState(
  val query: String = "",
  val inStockOnly: Boolean = false,
  val sortLowestPriceFirst: Boolean = true,
  val selectedStoreIds: Set<String> = emptySet(),
  val allResults: List<ProductResult> = emptyList(),
  val filteredResults: List<ProductResult> = emptyList(),
  val storeStatuses: List<StoreSearchStatus> = emptyList(),
  val isSearching: Boolean = false,
  val hasSearched: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ElectroViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  private val bomRepository = BomRepository(db.appDao())
  private val prefsRepository = PreferencesRepository(application)
  private val catalogLoader = StoreCatalogLoader(application)
  private val scraperEngine = StoreScraperEngine()
  private val updater = InAppUpdater(application)

  val preferences: StateFlow<UserPreferences> =
    prefsRepository.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserPreferences(),
    )

  val bomProjects: StateFlow<List<BomProjectEntity>> =
    bomRepository.projects.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allBomItems: StateFlow<List<BomItemEntity>> =
    bomRepository.allBomItems.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val activeBomItems: StateFlow<List<BomItemEntity>> =
    preferences
      .map { it.activeBomProjectId }
      .distinctUntilChanged()
      .flatMapLatest { projectId -> bomRepository.observeItemsForProject(projectId) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val activeBomProductIds: StateFlow<Set<String>> =
    preferences
      .map { it.activeBomProjectId }
      .distinctUntilChanged()
      .flatMapLatest { projectId ->
        bomRepository.observeProductIdsForProject(projectId).map { it.toSet() }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet(),
      )

  val searchHistory: StateFlow<List<SearchHistoryEntity>> =
    bomRepository.searchHistory.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _stores = MutableStateFlow<List<EgyptianStore>>(emptyList())
  val stores: StateFlow<List<EgyptianStore>> = _stores.asStateFlow()

  private val _compareState = MutableStateFlow(CompareUiState())
  val compareState: StateFlow<CompareUiState> = _compareState.asStateFlow()

  private val _updateDialogState = MutableStateFlow<UpdateDialogState>(UpdateDialogState.Hidden)
  val updateDialogState: StateFlow<UpdateDialogState> = _updateDialogState.asStateFlow()

  private val _catalogMessage = MutableStateFlow<String?>(null)
  val catalogMessage: StateFlow<String?> = _catalogMessage.asStateFlow()

  private var searchJob: Job? = null
  private var downloadJob: Job? = null
  private var lastAutoCheckAtMs: Long = 0L

  init {
    viewModelScope.launch {
      bomRepository.ensureDefaultProject()
      _stores.value = catalogLoader.loadStores()
    }
  }

  fun onAppResumed() {
    val currentState = _updateDialogState.value
    if (currentState is UpdateDialogState.NeedsPermission) {
      if (updater.canRequestPackageInstalls()) {
        startUpdateDownload(currentState.release)
      }
      return
    }
    if (currentState != UpdateDialogState.Hidden) return

    val now = System.currentTimeMillis()
    if (lastAutoCheckAtMs == 0L || now - lastAutoCheckAtMs >= AUTO_CHECK_COOLDOWN_MS) {
      lastAutoCheckAtMs = now
      checkForUpdates(manual = false)
    }
  }

  fun updateQuery(newQuery: String) {
    _compareState.update { it.copy(query = newQuery) }
  }

  fun search(overrideQuery: String? = null) {
    val q = (overrideQuery ?: _compareState.value.query).trim()
    if (q.isBlank()) return

    searchJob?.cancel()
    val loadedStores = _stores.value
    val searchableStores = loadedStores.filter { it.searchSupported }
    val initialStatuses =
      searchableStores.associate { it.id to StoreSearchStatus(it, StoreFetchState.LOADING) }

    _compareState.update {
      it.copy(
        query = q,
        allResults = emptyList(),
        filteredResults = emptyList(),
        storeStatuses = initialStatuses.values.toList(),
        isSearching = true,
        hasSearched = true,
      )
    }

    searchJob =
      viewModelScope.launch {
        bomRepository.recordSearch(q)
        val statusMap = initialStatuses.toMutableMap()
        val accumulated = mutableListOf<ProductResult>()

        scraperEngine.searchConcurrently(q, loadedStores).collect { emission ->
          statusMap[emission.storeStatus.store.id] = emission.storeStatus
          if (emission.products.isNotEmpty()) {
            accumulated.addAll(emission.products)
          }
          val sorted = sortResults(accumulated, _compareState.value.sortLowestPriceFirst)
          _compareState.update { state ->
            state.copy(
              allResults = sorted,
              filteredResults = applyFilters(sorted, state.inStockOnly, state.selectedStoreIds),
              storeStatuses = statusMap.values.toList(),
            )
          }
        }

        _compareState.update { it.copy(isSearching = false) }
      }
  }

  fun toggleInStockOnly() {
    _compareState.update { state ->
      val nextInStock = !state.inStockOnly
      state.copy(
        inStockOnly = nextInStock,
        filteredResults = applyFilters(state.allResults, nextInStock, state.selectedStoreIds),
      )
    }
  }

  fun toggleStoreFilter(storeId: String) {
    _compareState.update { state ->
      val nextSet =
        if (state.selectedStoreIds.contains(storeId)) state.selectedStoreIds - storeId
        else state.selectedStoreIds + storeId
      state.copy(
        selectedStoreIds = nextSet,
        filteredResults = applyFilters(state.allResults, state.inStockOnly, nextSet),
      )
    }
  }

  fun clearStoreFilters() {
    _compareState.update { state ->
      state.copy(
        selectedStoreIds = emptySet(),
        filteredResults = applyFilters(state.allResults, state.inStockOnly, emptySet()),
      )
    }
  }

  fun toggleSortLowestPrice(lowestFirst: Boolean? = null) {
    _compareState.update { state ->
      val nextLowest = lowestFirst ?: !state.sortLowestPriceFirst
      val resorted = sortResults(state.allResults, nextLowest)
      state.copy(
        sortLowestPriceFirst = nextLowest,
        allResults = resorted,
        filteredResults = applyFilters(resorted, state.inStockOnly, state.selectedStoreIds),
      )
    }
  }

  fun toggleGridView() {
    viewModelScope.launch {
      prefsRepository.setGridView(!preferences.value.isGridView)
    }
  }

  private fun sortResults(
    items: List<ProductResult>,
    lowestPriceFirst: Boolean = true,
  ): List<ProductResult> {
    return if (lowestPriceFirst) {
      items.sortedWith(
        compareBy<ProductResult> { it.isAccessoryOrKit }
          .thenByDescending { it.relevanceScore >= 60 }
          .thenBy { it.priceEgp == null }
          .thenBy { it.priceEgp ?: Double.MAX_VALUE }
          .thenByDescending { it.inStock }
          .thenByDescending { it.relevanceScore }
      )
    } else {
      items.sortedWith(
        compareByDescending<ProductResult> { it.relevanceScore }
          .thenBy { it.isAccessoryOrKit }
          .thenByDescending { it.inStock }
          .thenBy { it.priceEgp ?: Double.MAX_VALUE }
      )
    }
  }

  private fun applyFilters(
    items: List<ProductResult>,
    inStockOnly: Boolean,
    storeIds: Set<String>,
  ): List<ProductResult> {
    return items.filter { product ->
      val stockMatch = !inStockOnly || product.inStock
      val storeMatch = storeIds.isEmpty() || storeIds.contains(product.store.id)
      stockMatch && storeMatch
    }
  }

  // Multi-Project BOM actions
  fun selectBomProject(projectId: String) {
    viewModelScope.launch { prefsRepository.setActiveBomProjectId(projectId) }
  }

  fun createBomProject(name: String, selectAfterCreate: Boolean = true) {
    viewModelScope.launch {
      val newId = bomRepository.createProject(name)
      if (selectAfterCreate) {
        prefsRepository.setActiveBomProjectId(newId)
      }
    }
  }

  fun renameBomProject(projectId: String, newName: String) {
    viewModelScope.launch { bomRepository.renameProject(projectId, newName) }
  }

  fun deleteBomProject(projectId: String) {
    viewModelScope.launch {
      bomRepository.deleteProject(projectId)
      val remaining = bomRepository.projects.first()
      val nextId =
        remaining.firstOrNull()?.id ?: UserPreferences.DEFAULT_BOM_PROJECT_ID
      prefsRepository.setActiveBomProjectId(nextId)
    }
  }

  fun toggleBomItem(product: ProductResult) {
    viewModelScope.launch {
      val activeId = preferences.value.activeBomProjectId
      val currentlySaved = activeBomProductIds.value.contains(product.id)
      bomRepository.toggleBomItemInProject(product, activeId, currentlySaved)
    }
  }

  fun addProductToProject(product: ProductResult, projectId: String) {
    viewModelScope.launch {
      bomRepository.addProductToProject(product, projectId)
      prefsRepository.setActiveBomProjectId(projectId)
    }
  }

  fun toggleItemPurchased(id: String, isPurchased: Boolean) {
    viewModelScope.launch { bomRepository.setPurchased(id, isPurchased) }
  }

  fun updateBomQuantity(id: String, quantity: Int) {
    viewModelScope.launch { bomRepository.updateQuantity(id, quantity) }
  }

  fun removeBomItem(id: String) {
    viewModelScope.launch { bomRepository.removeBomItem(id) }
  }

  fun clearActiveBomProject() {
    viewModelScope.launch { bomRepository.clearBomProject(preferences.value.activeBomProjectId) }
  }

  fun deleteSearchHistory(query: String) {
    viewModelScope.launch { bomRepository.deleteSearchHistory(query) }
  }

  fun clearSearchHistory() {
    viewModelScope.launch { bomRepository.clearSearchHistory() }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepository.setThemeMode(mode) }
  }

  fun setAccentColor(accent: AccentColor) {
    viewModelScope.launch { prefsRepository.setAccentColor(accent) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { prefsRepository.setLanguage(language) }
  }

  fun syncRemoteStores(url: String) {
    viewModelScope.launch {
      prefsRepository.setRemoteStoresUrl(url)
      val res = catalogLoader.syncRemoteStoresJson(url)
      res
        .onSuccess { updated ->
          _stores.value = updated
          _catalogMessage.value = "Synced ${updated.size} stores"
        }
        .onFailure { err -> _catalogMessage.value = "Sync failed: ${err.message}" }
    }
  }

  fun resetStoresToDefault() {
    viewModelScope.launch {
      _stores.value = catalogLoader.resetToBundledStores()
      _catalogMessage.value = "Restored ${_stores.value.size} built-in stores"
    }
  }

  fun clearCatalogMessage() {
    _catalogMessage.value = null
  }

  fun checkForUpdates(manual: Boolean = true) {
    viewModelScope.launch {
      if (manual) {
        _updateDialogState.value = UpdateDialogState.Checking
      }

      when (val result = updater.checkLatestRelease()) {
        is UpdateCheckResult.UpdateAvailable -> {
          _updateDialogState.value = UpdateDialogState.Available(result.release)
        }
        UpdateCheckResult.UpToDate -> {
          if (manual) _updateDialogState.value = UpdateDialogState.UpToDate
        }
        is UpdateCheckResult.Error -> {
          if (manual) _updateDialogState.value = UpdateDialogState.Error(result.message)
        }
      }
    }
  }

  fun startUpdateDownload(release: ReleaseInfo) {
    // 1. Check install unknown apps permission BEFORE downloading
    if (!updater.canRequestPackageInstalls()) {
      _updateDialogState.value =
        UpdateDialogState.NeedsPermission(
          release = release,
          settingsIntent = updater.buildUnknownSourcesSettingsIntent(),
        )
      return
    }

    // 2. Skip download if valid APK for this tag already exists on disk
    updater.getCachedApkIfValid(release)?.let { cachedApk ->
      _updateDialogState.value = UpdateDialogState.ReadyToInstall(release, cachedApk)
      installDownloadedApk(release, cachedApk)
      return
    }

    downloadJob?.cancel()
    downloadJob =
      viewModelScope.launch {
        _updateDialogState.value = UpdateDialogState.Downloading(release, 0f, 0L, release.apkSizeBytes)
        updater.downloadApk(release).collect { state ->
          when (state) {
            is DownloadState.Progress -> {
              _updateDialogState.value =
                UpdateDialogState.Downloading(
                  release = release,
                  progress = state.fraction,
                  downloadedBytes = state.downloadedBytes,
                  totalBytes = state.totalBytes,
                )
            }
            is DownloadState.Completed -> {
              _updateDialogState.value = UpdateDialogState.ReadyToInstall(release, state.apkFile)
              installDownloadedApk(release, state.apkFile)
            }
            is DownloadState.Failed -> {
              _updateDialogState.value = UpdateDialogState.Error(state.message)
            }
          }
        }
      }
  }

  fun installDownloadedApk(release: ReleaseInfo, apkFile: File) {
    when (val res = updater.launchApkInstall(apkFile)) {
      InstallLaunchResult.Launched -> {
        _updateDialogState.value = UpdateDialogState.ReadyToInstall(release, apkFile)
      }
      is InstallLaunchResult.NeedsUnknownSourcesPermission -> {
        _updateDialogState.value =
          UpdateDialogState.NeedsPermission(release, res.settingsIntent)
      }
      is InstallLaunchResult.Error -> {
        _updateDialogState.value = UpdateDialogState.Error(res.message)
      }
    }
  }

  fun dismissUpdateDialog() {
    downloadJob?.cancel()
    _updateDialogState.value = UpdateDialogState.Hidden
  }

  private companion object {
    const val AUTO_CHECK_COOLDOWN_MS = 60_000L
  }
}
