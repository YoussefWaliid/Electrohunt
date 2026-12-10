package com.example.data.local

import com.example.data.model.ProductResult
import kotlinx.coroutines.flow.Flow

class BomRepository(private val dao: AppDao) {
  val bomItems: Flow<List<BomItemEntity>> = dao.observeBomItems()
  val bomIds: Flow<List<String>> = dao.observeBomIds()
  val searchHistory: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()

  suspend fun toggleBomItem(product: ProductResult, currentlySaved: Boolean) {
    if (currentlySaved) {
      dao.deleteBomItem(product.id)
    } else {
      dao.upsertBomItem(BomItemEntity.fromProduct(product))
    }
  }

  suspend fun updateQuantity(id: String, quantity: Int) {
    if (quantity <= 0) {
      dao.deleteBomItem(id)
    } else {
      dao.updateBomQuantity(id, quantity)
    }
  }

  suspend fun removeBomItem(id: String) = dao.deleteBomItem(id)

  suspend fun clearBom() = dao.clearBom()

  suspend fun recordSearch(query: String) {
    val trimmed = query.trim()
    if (trimmed.isNotEmpty()) {
      dao.upsertSearchHistory(SearchHistoryEntity(query = trimmed))
    }
  }

  suspend fun deleteSearchHistory(query: String) = dao.deleteSearchHistory(query)

  suspend fun clearSearchHistory() = dao.clearSearchHistory()
}
