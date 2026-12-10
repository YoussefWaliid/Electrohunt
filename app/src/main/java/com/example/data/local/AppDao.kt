package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
  @Query("SELECT * FROM bom_projects ORDER BY createdAt ASC")
  fun observeProjects(): Flow<List<BomProjectEntity>>

  @Query("SELECT COUNT(*) FROM bom_projects") suspend fun getProjectsCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProject(project: BomProjectEntity)

  @Query("UPDATE bom_projects SET name = :name WHERE id = :projectId")
  suspend fun renameProject(projectId: String, name: String)

  @Query("DELETE FROM bom_projects WHERE id = :projectId")
  suspend fun deleteProject(projectId: String)

  @Query("SELECT * FROM bom_items ORDER BY addedAt DESC")
  fun observeAllBomItems(): Flow<List<BomItemEntity>>

  @Query("SELECT * FROM bom_items WHERE projectId = :projectId ORDER BY addedAt DESC")
  fun observeBomItemsForProject(projectId: String): Flow<List<BomItemEntity>>

  @Query("SELECT productId FROM bom_items WHERE projectId = :projectId")
  fun observeBomProductIdsForProject(projectId: String): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertBomItem(item: BomItemEntity)

  @Query("UPDATE bom_items SET quantity = :quantity WHERE id = :id")
  suspend fun updateBomQuantity(id: String, quantity: Int)

  @Query("UPDATE bom_items SET isPurchased = :isPurchased WHERE id = :id")
  suspend fun updateBomPurchased(id: String, isPurchased: Boolean)

  @Query("DELETE FROM bom_items WHERE id = :id") suspend fun deleteBomItem(id: String)

  @Query("DELETE FROM bom_items WHERE projectId = :projectId AND productId = :productId")
  suspend fun deleteBomByProductInProject(projectId: String, productId: String)

  @Query("DELETE FROM bom_items WHERE projectId = :projectId")
  suspend fun clearBomProject(projectId: String)

  @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 12")
  fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSearchHistory(entry: SearchHistoryEntity)

  @Query("DELETE FROM search_history WHERE `query` = :query")
  suspend fun deleteSearchHistory(query: String)

  @Query("DELETE FROM search_history") suspend fun clearSearchHistory()
}
