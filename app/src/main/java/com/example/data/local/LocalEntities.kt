package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ProductResult

@Entity(tableName = "bom_projects")
data class BomProjectEntity(
  @PrimaryKey val id: String,
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bom_items")
data class BomItemEntity(
  @PrimaryKey val id: String,
  val projectId: String = UserPreferences.DEFAULT_BOM_PROJECT_ID,
  val productId: String = "",
  val title: String,
  val priceEgp: Double?,
  val priceDisplay: String,
  val imageUrl: String?,
  val productUrl: String,
  val inStock: Boolean,
  val storeId: String,
  val storeNameEn: String,
  val storeNameAr: String,
  val storeAreaEn: String,
  val storeAreaAr: String,
  val storeAddressEn: String = "",
  val storeAddressAr: String = "",
  val whatsappNumber: String,
  val mapsUrl: String,
  val facebookUrl: String,
  val quantity: Int = 1,
  val isPurchased: Boolean = false,
  val addedAt: Long = System.currentTimeMillis(),
) {
  fun localizedStoreName(isArabic: Boolean): String = if (isArabic) storeNameAr else storeNameEn

  fun localizedStoreArea(isArabic: Boolean): String = if (isArabic) storeAreaAr else storeAreaEn

  companion object {
    fun compositeId(projectId: String, productId: String): String = "${projectId}::${productId}"

    fun fromProduct(
      product: ProductResult,
      projectId: String = UserPreferences.DEFAULT_BOM_PROJECT_ID,
    ): BomItemEntity =
      BomItemEntity(
        id = compositeId(projectId, product.id),
        projectId = projectId,
        productId = product.id,
        title = product.title,
        priceEgp = product.priceEgp,
        priceDisplay = product.priceDisplay,
        imageUrl = product.imageUrl,
        productUrl = product.productUrl,
        inStock = product.inStock,
        storeId = product.store.id,
        storeNameEn = product.store.nameEn,
        storeNameAr = product.store.nameAr,
        storeAreaEn = product.store.areaEn,
        storeAreaAr = product.store.areaAr,
        storeAddressEn = product.store.addressEn,
        storeAddressAr = product.store.addressAr,
        whatsappNumber = product.store.whatsappNumber,
        mapsUrl = product.store.mapsUrl,
        facebookUrl = product.store.facebookUrl,
        quantity = 1,
        isPurchased = false,
      )
  }
}

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
  @PrimaryKey val query: String,
  val searchedAt: Long = System.currentTimeMillis(),
)
