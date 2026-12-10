package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class StoreSearchType {
  WOOCOMMERCE,
  SHOPIFY,
  ODOO,
  LAMPATRONICS_API,
  MTM_API,
  NEKHELY_INERTIA,
  HTML_FALLBACK,
  DIRECTORY_ONLY,
}

@Serializable
data class EgyptianStore(
  val id: String,
  val nameEn: String,
  val nameAr: String,
  val areaEn: String,
  val areaAr: String,
  val addressEn: String,
  val addressAr: String,
  val websiteUrl: String,
  val searchType: StoreSearchType = StoreSearchType.WOOCOMMERCE,
  val searchUrlTemplate: String = "",
  val apiEndpointTemplate: String = "",
  val mapsUrl: String,
  val whatsappNumber: String,
  val facebookUrl: String,
  val phone: String = "",
  val workingHoursEn: String = "",
  val workingHoursAr: String = "",
  val searchSupported: Boolean = true,
  val categoryTags: List<String> = emptyList(),
) {
  fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn

  fun localizedArea(isArabic: Boolean): String = if (isArabic) areaAr else areaEn

  fun localizedAddress(isArabic: Boolean): String = if (isArabic) addressAr else addressEn

  fun localizedHours(isArabic: Boolean): String = if (isArabic) workingHoursAr else workingHoursEn
}

data class ProductResult(
  val id: String,
  val title: String,
  val priceEgp: Double?,
  val priceDisplay: String,
  val imageUrl: String?,
  val productUrl: String,
  val inStock: Boolean,
  val stockText: String?,
  val store: EgyptianStore,
  val sourceMethod: String,
  val relevanceScore: Int = 100,
  val isAccessoryOrKit: Boolean = false,
)

enum class StoreFetchState {
  LOADING,
  SUCCESS,
  EMPTY,
  TIMEOUT,
  ERROR,
  SKIPPED,
}

data class StoreSearchStatus(
  val store: EgyptianStore,
  val state: StoreFetchState,
  val resultCount: Int = 0,
  val elapsedMs: Long = 0L,
  val errorMessage: String? = null,
)
