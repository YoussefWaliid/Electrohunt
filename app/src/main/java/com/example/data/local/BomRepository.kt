package com.example.data.local

import com.example.data.model.ProductResult
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class BomRepository(private val dao: AppDao) {
  val projects: Flow<List<BomProjectEntity>> = dao.observeProjects()
  val allBomItems: Flow<List<BomItemEntity>> = dao.observeAllBomItems()
  val searchHistory: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()

  fun observeItemsForProject(projectId: String): Flow<List<BomItemEntity>> =
    dao.observeBomItemsForProject(projectId)

  fun observeProductIdsForProject(projectId: String): Flow<List<String>> =
    dao.observeBomProductIdsForProject(projectId)

  suspend fun ensureDefaultProject() {
    if (dao.getProjectsCount() == 0) {
      dao.upsertProject(
        BomProjectEntity(
          id = UserPreferences.DEFAULT_BOM_PROJECT_ID,
          name = "General Parts",
        )
      )
    }
  }

  suspend fun createProject(name: String): String {
    val clean = name.trim().ifBlank { "New Project" }
    val id = "proj_${UUID.randomUUID().toString().take(8)}"
    dao.upsertProject(BomProjectEntity(id = id, name = clean))
    return id
  }

  suspend fun renameProject(projectId: String, newName: String) {
    val clean = newName.trim()
    if (clean.isNotBlank()) {
      dao.renameProject(projectId, clean)
    }
  }

  suspend fun deleteProject(projectId: String) {
    dao.clearBomProject(projectId)
    dao.deleteProject(projectId)
    ensureDefaultProject()
  }

  suspend fun addProductToProject(product: ProductResult, projectId: String) {
    ensureDefaultProject()
    dao.upsertBomItem(BomItemEntity.fromProduct(product, projectId))
  }

  suspend fun toggleBomItemInProject(
    product: ProductResult,
    projectId: String,
    currentlySaved: Boolean,
  ) {
    ensureDefaultProject()
    if (currentlySaved) {
      dao.deleteBomByProductInProject(projectId, product.id)
      dao.deleteBomItem(product.id) // handles legacy unprefixed id if migrated
    } else {
      dao.upsertBomItem(BomItemEntity.fromProduct(product, projectId))
    }
  }

  suspend fun updateQuantity(id: String, quantity: Int) {
    if (quantity <= 0) {
      dao.deleteBomItem(id)
    } else {
      dao.updateBomQuantity(id, quantity)
    }
  }

  suspend fun setPurchased(id: String, isPurchased: Boolean) {
    dao.updateBomPurchased(id, isPurchased)
  }

  suspend fun removeBomItem(id: String) = dao.deleteBomItem(id)

  suspend fun clearBomProject(projectId: String) = dao.clearBomProject(projectId)

  suspend fun recordSearch(query: String) {
    val trimmed = query.trim()
    if (trimmed.isNotEmpty()) {
      dao.upsertSearchHistory(SearchHistoryEntity(query = trimmed))
    }
  }

  suspend fun deleteSearchHistory(query: String) = dao.deleteSearchHistory(query)

  suspend fun clearSearchHistory() = dao.clearSearchHistory()
}
