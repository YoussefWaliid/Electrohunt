package com.example.data.remote

import com.example.data.model.EgyptianStore
import com.example.data.model.ProductResult
import com.example.data.model.StoreFetchState
import com.example.data.model.StoreSearchStatus
import com.example.data.model.StoreSearchType
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.pow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

data class StoreBatchEmission(
  val storeStatus: StoreSearchStatus,
  val products: List<ProductResult>,
)

class StoreScraperEngine {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  fun searchConcurrently(
    query: String,
    stores: List<EgyptianStore>,
    timeoutPerStoreMs: Long = 10_000L,
  ): Flow<StoreBatchEmission> = channelFlow {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) return@channelFlow

    val searchableStores = stores.filter { it.searchSupported }

    searchableStores.forEach { store ->
      launch(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val result = withTimeoutOrNull(timeoutPerStoreMs) { querySingleStore(cleanQuery, store) }
        val elapsed = System.currentTimeMillis() - started

        val emission =
          if (result == null) {
            StoreBatchEmission(
              storeStatus =
                StoreSearchStatus(
                  store = store,
                  state = StoreFetchState.TIMEOUT,
                  elapsedMs = elapsed,
                  errorMessage = "Timed out after ${timeoutPerStoreMs / 1000}s",
                ),
              products = emptyList(),
            )
          } else {
            result.fold(
              onSuccess = { items ->
                StoreBatchEmission(
                  storeStatus =
                    StoreSearchStatus(
                      store = store,
                      state =
                        if (items.isEmpty()) StoreFetchState.EMPTY else StoreFetchState.SUCCESS,
                      resultCount = items.size,
                      elapsedMs = elapsed,
                    ),
                  products = items,
                )
              },
              onFailure = { err ->
                StoreBatchEmission(
                  storeStatus =
                    StoreSearchStatus(
                      store = store,
                      state = StoreFetchState.ERROR,
                      elapsedMs = elapsed,
                      errorMessage = err.message ?: "Network error",
                    ),
                  products = emptyList(),
                )
              },
            )
          }
        send(emission)
      }
    }
  }

  private suspend fun querySingleStore(
    query: String,
    store: EgyptianStore,
  ): Result<List<ProductResult>> =
    withContext(Dispatchers.IO) {
      try {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val baseUrl = store.websiteUrl.trimEnd('/')

        // 1. WooCommerce Store API v1 (fast structured JSON)
        val wooApiUrl =
          store.apiEndpointTemplate.ifBlank {
            "$baseUrl/wp-json/wc/store/v1/products?search=$encoded&per_page=15"
          }.replace("{query}", encoded)

        if (store.searchType == StoreSearchType.WOOCOMMERCE) {
          val wooItems = tryWooCommerceStoreApi(wooApiUrl, store)
          if (wooItems != null) {
            return@withContext Result.success(wooItems)
          }
        }

        // 2. Shopify Predictive Search JSON
        val shopifyUrl = "$baseUrl/search/suggest.json?q=$encoded&resources[type]=product&resources[limit]=15"
        val shopifyItems = tryShopifyJson(shopifyUrl, store)
        if (shopifyItems != null) {
          return@withContext Result.success(shopifyItems)
        }

        // 3. HTML scraping across WooCommerce / OpenCart / PrestaShop / Shopify / Custom search templates
        val candidateSearchUrls =
          listOf(
              store.searchUrlTemplate.replace("{query}", encoded),
              "$baseUrl/?s=$encoded&post_type=product",
              "$baseUrl/search?q=$encoded",
              "$baseUrl/index.php?route=product/search&search=$encoded",
              "$baseUrl/search?controller=search&s=$encoded",
            )
            .filter { it.isNotBlank() }
            .distinct()

        var lastError: Throwable? = null
        for (searchUrl in candidateSearchUrls) {
          val attempt = runCatching { scrapeHtmlSearch(searchUrl, store) }
          val items = attempt.getOrNull()
          if (items != null && items.isNotEmpty()) {
            return@withContext Result.success(items)
          }
          if (attempt.isSuccess) {
            // Valid HTML response with 0 items on primary search endpoint: return empty cleanly
            if (searchUrl == candidateSearchUrls.first()) {
              return@withContext Result.success(emptyList())
            }
          } else {
            lastError = attempt.exceptionOrNull()
          }
        }

        if (lastError != null) Result.failure(lastError) else Result.success(emptyList())
      } catch (ce: CancellationException) {
        throw ce
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private fun fetchString(url: String): Pair<Int, String>? {
    val request = Request.Builder().url(url).get().build()
    return HttpClientProvider.client.newCall(request).execute().use { response ->
      val body = response.body?.string() ?: return@use null
      response.code to body
    }
  }

  private fun tryWooCommerceStoreApi(url: String, store: EgyptianStore): List<ProductResult>? {
    val (code, body) = fetchString(url) ?: return null
    if (code !in 200..299) return null
    val trimmed = body.trim()
    if (!trimmed.startsWith("[")) return null

    return runCatching {
        val arr = json.parseToJsonElement(trimmed).jsonArray
        arr.mapNotNull { el ->
          val obj = el.jsonObject
          val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val rawName = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val title = Parser.unescapeEntities(rawName, false).trim()
          val permalink =
            obj["permalink"]?.jsonPrimitive?.contentOrNull
              ?: "${store.websiteUrl.trimEnd('/')}/?p=$id"

          val pricesObj = obj["prices"]?.jsonObject
          val rawPriceStr = pricesObj?.get("price")?.jsonPrimitive?.contentOrNull
          val minorUnit = pricesObj?.get("currency_minor_unit")?.jsonPrimitive?.intOrNull ?: 2
          val numericPrice =
            rawPriceStr?.toDoubleOrNull()?.let { raw ->
              if (minorUnit > 0) raw / 10.0.pow(minorUnit) else raw
            }

          val isInStock = obj["is_in_stock"]?.jsonPrimitive?.booleanOrNull ?: true
          val stockStatus = obj["stock_status"]?.jsonPrimitive?.contentOrNull
          val finalInStock =
            isInStock && stockStatus != "outofstock" && stockStatus != "out_of_stock"

          val imageUrl =
            (obj["images"] as? JsonArray)
              ?.firstOrNull()
              ?.let { it as? JsonObject }
              ?.get("src")
              ?.jsonPrimitive
              ?.contentOrNull

          ProductResult(
            id = "${store.id}_$id",
            title = title,
            priceEgp = numericPrice,
            priceDisplay = formatPrice(numericPrice),
            imageUrl = normalizeUrl(imageUrl, store.websiteUrl),
            productUrl = normalizeUrl(permalink, store.websiteUrl) ?: store.websiteUrl,
            inStock = finalInStock,
            stockText = stockStatus,
            store = store,
            sourceMethod = "WooCommerce API",
          )
        }
      }
      .getOrNull()
  }

  private fun tryShopifyJson(url: String, store: EgyptianStore): List<ProductResult>? {
    val (code, body) = fetchString(url) ?: return null
    if (code !in 200..299) return null
    val trimmed = body.trim()
    if (!trimmed.startsWith("{")) return null

    return runCatching {
        val root = json.parseToJsonElement(trimmed).jsonObject
        val products =
          root["resources"]?.jsonObject?.get("results")?.jsonObject?.get("products")?.jsonArray
            ?: return null

        products.mapNotNull { el ->
          val obj = el.jsonObject
          val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
          val rawUrl = obj["url"]?.jsonPrimitive?.contentOrNull ?: ""
          val price = obj["price"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
          val available = obj["available"]?.jsonPrimitive?.booleanOrNull ?: true
          val img = obj["image"]?.jsonPrimitive?.contentOrNull

          ProductResult(
            id = "${store.id}_$id",
            title = title,
            priceEgp = price,
            priceDisplay = formatPrice(price),
            imageUrl = normalizeUrl(img, store.websiteUrl),
            productUrl = normalizeUrl(rawUrl, store.websiteUrl) ?: store.websiteUrl,
            inStock = available,
            stockText = null,
            store = store,
            sourceMethod = "Shopify JSON",
          )
        }
      }
      .getOrNull()
  }

  private fun scrapeHtmlSearch(url: String, store: EgyptianStore): List<ProductResult> {
    val (code, html) = fetchString(url) ?: return emptyList()
    if (code !in 200..299) {
      throw IllegalStateException("HTTP $code")
    }

    val doc = Jsoup.parse(html, store.websiteUrl)
    val selectors =
      listOf(
        "ul.products li.product",
        "div.products div.product-grid-item",
        ".wd-product",
        "div.product-layout",
        "div.product-thumb",
        "article.product-miniature",
        "div.product-small",
        ".card-wrapper",
        ".product-card",
        ".product-item",
        ".type-product",
      )

    var elements = doc.select(selectors.first())
    for (sel in selectors) {
      val found = doc.select(sel)
      if (found.isNotEmpty()) {
        elements = found
        break
      }
    }

    val results = mutableListOf<ProductResult>()
    elements.take(16).forEachIndexed { idx, el ->
      val titleEl =
        el.selectFirst(
          ".woocommerce-loop-product__title, h2.product-title a, h3.product-title a, .wd-entities-title a, .caption h4 a, .name a, .product-title a, h4 a, h2 a, h3 a, .product-title, .card__heading a"
        )
      val title = titleEl?.text()?.trim().orEmpty()
      if (title.isBlank()) return@forEachIndexed

      val linkEl =
        el.selectFirst(
          "a.woocommerce-LoopProduct-link, .wd-entities-title a, .caption h4 a, h2 a, h3 a, h4 a, .name a, .card__heading a, a[href]"
        )
      val productHref = linkEl?.absUrl("href")?.ifBlank { linkEl.attr("href") }.orEmpty()

      val priceText =
        el.selectFirst(
            ".price ins .amount, .price .amount, .price-new, .price, .product-price, .money, .price-item--regular"
          )
          ?.text()
          .orEmpty()
      val parsedPrice = parseEgpPrice(priceText)

      val imgEl = el.selectFirst("img")
      val imgSrc =
        imgEl
          ?.let { img ->
            img.attr("data-src").ifBlank {
              img.attr("data-lazy-src").ifBlank {
                img.attr("data-srcset").substringBefore(" ").ifBlank {
                  img.absUrl("src").ifBlank { img.attr("src") }
                }
              }
            }
          }
          ?.takeIf { !it.startsWith("data:image") }

      val fullText = el.text().lowercase(Locale.ROOT)
      val classNames = el.className().lowercase(Locale.ROOT)
      val isOutOfStock =
        classNames.contains("outofstock") ||
          classNames.contains("out-of-stock") ||
          classNames.contains("sold-out") ||
          fullText.contains("out of stock") ||
          fullText.contains("غير متوفر") ||
          fullText.contains("نفدت الكمية") ||
          fullText.contains("نفذت الكمية") ||
          fullText.contains("sold out")

      results.add(
        ProductResult(
          id = "${store.id}_html_$idx",
          title = title,
          priceEgp = parsedPrice,
          priceDisplay = formatPrice(parsedPrice, priceText),
          imageUrl = normalizeUrl(imgSrc, store.websiteUrl),
          productUrl = normalizeUrl(productHref, store.websiteUrl) ?: store.websiteUrl,
          inStock = !isOutOfStock,
          stockText = if (isOutOfStock) "outofstock" else "instock",
          store = store,
          sourceMethod = "HTML Parser",
        )
      )
    }

    return results
  }

  private fun parseEgpPrice(raw: String): Double? {
    if (raw.isBlank()) return null
    val normalizedDigits =
      raw
        .replace('٠', '0')
        .replace('١', '1')
        .replace('٢', '2')
        .replace('٣', '3')
        .replace('٤', '4')
        .replace('٥', '5')
        .replace('٦', '6')
        .replace('٧', '7')
        .replace('٨', '8')
        .replace('٩', '9')
        .replace(",", "")
    val match = Regex("""(\d+(?:\.\d{1,2})?)""").find(normalizedDigits) ?: return null
    return match.groupValues[1].toDoubleOrNull()
  }

  private fun formatPrice(price: Double?, fallbackRaw: String = ""): String {
    if (price == null) return fallbackRaw.ifBlank { "—" }
    return if (price % 1.0 == 0.0) {
      String.format(Locale.US, "%.0f", price)
    } else {
      String.format(Locale.US, "%.2f", price)
    }
  }

  private fun normalizeUrl(raw: String?, baseUrl: String): String? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    return when {
      trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
      trimmed.startsWith("//") -> "https:$trimmed"
      trimmed.startsWith("/") -> "${baseUrl.trimEnd('/')}$trimmed"
      else -> "${baseUrl.trimEnd('/')}/$trimmed"
    }
  }
}
