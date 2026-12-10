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
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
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

        val rawItems: List<ProductResult>? =
          when (store.searchType) {
            StoreSearchType.LAMPATRONICS_API -> {
              val apiUrl =
                store.apiEndpointTemplate
                  .ifBlank { "$baseUrl/api/frontend/product?name={query}&paginate=1&per_page=25" }
                  .replace("{query}", encoded)
              tryLampatronicsApi(apiUrl, store)
            }
            StoreSearchType.MTM_API -> {
              val apiUrl =
                store.apiEndpointTemplate
                  .ifBlank {
                    "https://test.mtm-electronic.com/api/products/products/search?query={query}"
                  }
                  .replace("{query}", encoded)
              tryMtmApi(apiUrl, store)
            }
            StoreSearchType.NEKHELY_INERTIA -> {
              val pageUrl =
                store.searchUrlTemplate
                  .ifBlank { "$baseUrl/shop/products?search={query}" }
                  .replace("{query}", encoded)
              tryNekhelyInertia(pageUrl, store)
            }
            StoreSearchType.ODOO -> {
              val odooUrl =
                store.searchUrlTemplate
                  .ifBlank { "$baseUrl/shop?search={query}" }
                  .replace("{query}", encoded)
              scrapeOdooSearch(odooUrl, store)
            }
            StoreSearchType.SHOPIFY -> {
              val shopifyUrl =
                store.apiEndpointTemplate
                  .ifBlank {
                    "$baseUrl/search/suggest.json?q={query}&resources[type]=product&resources[limit]=10"
                  }
                  .replace("{query}", encoded)
              tryShopifyJson(shopifyUrl, store)
            }
            StoreSearchType.WOOCOMMERCE -> {
              val wooApiUrl =
                store.apiEndpointTemplate
                  .ifBlank { "$baseUrl/wp-json/wc/store/v1/products?search={query}&per_page=25" }
                  .replace("{query}", encoded)
              tryWooCommerceStoreApi(wooApiUrl, store)
            }
            StoreSearchType.HTML_FALLBACK,
            StoreSearchType.DIRECTORY_ONLY -> null
          }

        if (rawItems != null) {
          return@withContext Result.success(filterByRelevance(query, rawItems))
        }

        // Fallbacks when primary API is unavailable/rate-limited (e.g. 429 on WooCommerce REST API)
        if (store.searchType == StoreSearchType.HTML_FALLBACK) {
          val shopifyUrl =
            "$baseUrl/search/suggest.json?q={query}&resources[type]=product&resources[limit]=10"
              .replace("{query}", encoded)
          val shopifyItems = tryShopifyJson(shopifyUrl, store)
          if (shopifyItems != null) {
            return@withContext Result.success(filterByRelevance(query, shopifyItems))
          }
        }

        val candidateSearchUrls =
          listOf(
              store.searchUrlTemplate.replace("{query}", encoded),
              "$baseUrl/?s=$encoded&post_type=product",
              "$baseUrl/search?q=$encoded&type=product",
              "$baseUrl/shop?search=$encoded",
              "$baseUrl/index.php?route=product/search&search=$encoded",
            )
            .filter { it.isNotBlank() }
            .distinct()

        var lastError: Throwable? = null
        for (searchUrl in candidateSearchUrls) {
          val attempt = runCatching { scrapeHtmlSearch(searchUrl, store) }
          val items = attempt.getOrNull()
          if (items != null) {
            val filtered = filterByRelevance(query, items)
            if (filtered.isNotEmpty() || searchUrl == candidateSearchUrls.first()) {
              return@withContext Result.success(filtered)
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

  private fun filterByRelevance(query: String, items: List<ProductResult>): List<ProductResult> {
    return items
      .mapNotNull { item ->
        val rel = SearchRelevance.evaluate(query, item.title)
        if (!rel.isMatch) null
        else item.copy(relevanceScore = rel.score, isAccessoryOrKit = rel.isAccessoryOrKit)
      }
      .distinctBy { "${it.store.id}_${it.productUrl}_${it.title.lowercase(Locale.ROOT)}" }
  }

  private fun fetchString(
    url: String,
    extraHeaders: Map<String, String> = emptyMap(),
  ): Pair<Int, String>? {
    val builder = Request.Builder().url(url).get()
    extraHeaders.forEach { (k, v) -> builder.header(k, v) }
    return HttpClientProvider.client.newCall(builder.build()).execute().use { response ->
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
          val rawTitle = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val title = Parser.unescapeEntities(rawTitle, false).trim()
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
            stockText = if (available) "instock" else "outofstock",
            store = store,
            sourceMethod = "Shopify JSON",
          )
        }
      }
      .getOrNull()
  }

  private fun tryLampatronicsApi(url: String, store: EgyptianStore): List<ProductResult>? {
    val (code, body) =
      fetchString(url, mapOf("x-api-key" to LAMPATRONICS_PUBLIC_APP_KEY)) ?: return null
    if (code !in 200..299) return null
    val trimmed = body.trim()
    if (!trimmed.startsWith("{")) return null

    return runCatching {
        val root = json.parseToJsonElement(trimmed).jsonObject
        val arr = root["data"]?.jsonArray ?: return null
        arr.mapNotNull { el ->
          val obj = el.jsonObject
          val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val rawName = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val title = Parser.unescapeEntities(rawName, false).trim()
          val slug = obj["slug"]?.jsonPrimitive?.contentOrNull.orEmpty()
          val productUrl =
            if (slug.isNotBlank()) "${store.websiteUrl.trimEnd('/')}/product/$slug"
            else store.websiteUrl

          val isOffer = obj["is_offer"]?.jsonPrimitive?.booleanOrNull ?: false
          val rawPriceStr =
            if (isOffer) {
              obj["discounted_price"]?.jsonPrimitive?.contentOrNull
                ?: obj["currency_price"]?.jsonPrimitive?.contentOrNull
            } else {
              obj["currency_price"]?.jsonPrimitive?.contentOrNull
            }.orEmpty()
          val price = parseEgpPrice(rawPriceStr)

          val stockQty = obj["stock"]?.jsonPrimitive?.intOrNull ?: 0
          val stockOut = obj["stock_out"]?.jsonPrimitive?.booleanOrNull ?: false
          val inStock = stockQty > 0 && !stockOut

          val img =
            obj["cover"]?.jsonPrimitive?.contentOrNull
              ?: obj["preview_image"]?.jsonPrimitive?.contentOrNull
              ?: obj["thumb"]?.jsonPrimitive?.contentOrNull

          ProductResult(
            id = "${store.id}_$id",
            title = title,
            priceEgp = price,
            priceDisplay = formatPrice(price, rawPriceStr),
            imageUrl = normalizeUrl(img, store.websiteUrl),
            productUrl = productUrl,
            inStock = inStock,
            stockText = if (inStock) "instock" else "outofstock",
            store = store,
            sourceMethod = "Lampatronics API",
          )
        }
      }
      .getOrNull()
  }

  private fun tryMtmApi(url: String, store: EgyptianStore): List<ProductResult>? {
    val (code, body) = fetchString(url) ?: return null
    if (code !in 200..299) return null
    val trimmed = body.trim()
    if (!trimmed.startsWith("{")) return null

    return runCatching {
        val root = json.parseToJsonElement(trimmed).jsonObject
        val status = root["status"]?.jsonPrimitive?.booleanOrNull ?: false
        val arr = root["products"]?.jsonArray ?: return@runCatching if (!status) emptyList() else null
        arr.mapNotNull { el ->
          val obj = el.jsonObject
          val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val rawName = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val title = Parser.unescapeEntities(rawName, false).trim()
          val rawPrice = obj["price"]?.jsonPrimitive?.contentOrNull.orEmpty()
          val price = parseEgpPrice(rawPrice)
          val amount = obj["amount"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
          val inStock = amount > 0

          val img =
            (obj["images"] as? JsonArray)
              ?.firstOrNull()
              ?.let { it as? JsonObject }
              ?.get("image")
              ?.jsonPrimitive
              ?.contentOrNull

          ProductResult(
            id = "${store.id}_$id",
            title = title,
            priceEgp = price,
            priceDisplay = formatPrice(price, rawPrice),
            imageUrl = normalizeUrl(img, store.websiteUrl),
            productUrl = "${store.websiteUrl.trimEnd('/')}/products/$id",
            inStock = inStock,
            stockText = if (inStock) "instock" else "outofstock",
            store = store,
            sourceMethod = "MTM API",
          )
        }
      }
      .getOrNull()
  }

  private fun tryNekhelyInertia(url: String, store: EgyptianStore): List<ProductResult>? {
    val (code, html) = fetchString(url) ?: return null
    if (code !in 200..299) return null
    val doc = Jsoup.parse(html, store.websiteUrl)
    val pageJsonRaw = doc.selectFirst("#app[data-page], [data-page]")?.attr("data-page") ?: return null
    val decodedJson = Parser.unescapeEntities(pageJsonRaw, false)

    return runCatching {
        val root = json.parseToJsonElement(decodedJson).jsonObject
        val props = root["props"]?.jsonObject ?: return null
        val productsNode = props["products"]
        val arr =
          when (productsNode) {
            is JsonArray -> productsNode
            is JsonObject -> productsNode["data"]?.jsonArray ?: return null
            else -> return null
          }

        arr.mapNotNull { el ->
          val obj = el.jsonObject
          val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val rawName = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
          val title = Parser.unescapeEntities(rawName, false).trim()
          val productUrl = obj["url"]?.jsonPrimitive?.contentOrNull ?: store.websiteUrl

          val isOnRequest = obj["is_price_on_request"]?.jsonPrimitive?.booleanOrNull ?: false
          val price =
            if (isOnRequest) null
            else {
              obj["price"]?.jsonPrimitive?.doubleOrNull
                ?: obj["price"]?.jsonPrimitive?.contentOrNull?.let { parseEgpPrice(it) }
            }

          val stockQty = obj["stock"]?.jsonPrimitive?.intOrNull ?: 0
          val requiresStock = obj["requires_stock_for_cart"]?.jsonPrimitive?.booleanOrNull ?: false
          val stockCheckFailed = obj["stock_check_failed"]?.jsonPrimitive?.booleanOrNull ?: false
          val inStock = !stockCheckFailed && (!requiresStock || stockQty > 0)

          val img =
            obj["image_fallback"]?.jsonPrimitive?.contentOrNull
              ?: obj["image"]?.jsonPrimitive?.contentOrNull

          ProductResult(
            id = "${store.id}_$id",
            title = title,
            priceEgp = price,
            priceDisplay = formatPrice(price),
            imageUrl = normalizeUrl(img, store.websiteUrl),
            productUrl = normalizeUrl(productUrl, store.websiteUrl) ?: store.websiteUrl,
            inStock = inStock,
            stockText = if (inStock) "instock" else "outofstock",
            store = store,
            sourceMethod = "Nekhely Inertia",
          )
        }
      }
      .getOrNull()
  }

  private fun scrapeOdooSearch(url: String, store: EgyptianStore): List<ProductResult>? {
    val (code, html) = fetchString(url) ?: return null
    if (code !in 200..299) return null
    val doc = Jsoup.parse(html, store.websiteUrl)
    val cards = doc.select("form.oe_product_cart, .oe_product")
    if (cards.isEmpty()) return emptyList()

    val results = mutableListOf<ProductResult>()
    cards.take(24).forEachIndexed { idx, card ->
      val titleEl =
        card.selectFirst("h6.o_wsale_products_item_title a, [itemprop=name], .o_wsale_products_item_title a")
      val title = titleEl?.text()?.trim().orEmpty()
      if (title.isBlank()) return@forEachIndexed

      val linkEl =
        card.selectFirst("h6.o_wsale_products_item_title a, a.oe_product_image_link, a[href]")
      val productHref = linkEl?.absUrl("href")?.ifBlank { linkEl.attr("href") }.orEmpty()

      val schemaPrice = card.selectFirst("[itemprop=price]")?.text()?.trim().orEmpty()
      val visiblePrice = card.selectFirst(".oe_currency_value, .product_price")?.text()?.trim().orEmpty()
      val rawPrice = schemaPrice.ifBlank { visiblePrice }
      val parsedPrice = parseEgpPrice(rawPrice)

      val imgSrc = extractImageSrc(card.selectFirst("img"))
      val ribbonText = card.select(".o_ribbon, .ribbon").text().lowercase(Locale.ROOT)
      val fullText = card.text().lowercase(Locale.ROOT)
      val isOutOfStock =
        ribbonText.contains("out of stock") ||
          ribbonText.contains("sold") ||
          fullText.contains("out of stock") ||
          fullText.contains("غير متوفر")

      results.add(
        ProductResult(
          id = "${store.id}_odoo_$idx",
          title = title,
          priceEgp = parsedPrice,
          priceDisplay = formatPrice(parsedPrice, visiblePrice.ifBlank { rawPrice }),
          imageUrl = normalizeUrl(imgSrc, store.websiteUrl),
          productUrl = normalizeUrl(productHref, store.websiteUrl) ?: store.websiteUrl,
          inStock = !isOutOfStock,
          stockText = if (isOutOfStock) "outofstock" else "instock",
          store = store,
          sourceMethod = "Odoo Parser",
        )
      )
    }
    return results
  }

  private fun scrapeHtmlSearch(url: String, store: EgyptianStore): List<ProductResult> {
    val (code, html) = fetchString(url) ?: return emptyList()
    if (code !in 200..299) {
      throw IllegalStateException("HTTP $code")
    }

    val doc = Jsoup.parse(html, store.websiteUrl)
    // Scope to main catalog area first so header/footer/mega-menu widgets are not scraped
    val searchScope =
      doc.selectFirst(
        ".main-products, #main .products, main .products, .wd-products-element, #main, main"
      ) ?: doc

    val selectors =
      listOf(
        "section.product.type-product",
        "ul.products li.product",
        "div.products div.product-grid-item",
        ".wd-product",
        "form.oe_product_cart",
        "div.product-layout",
        "div.product-thumb",
        "article.product-miniature",
        "div.product-small",
        ".card-wrapper",
        ".product-card",
        ".product-item",
        ".type-product",
      )

    var elements = searchScope.select(selectors.first())
    for (sel in selectors) {
      val found = searchScope.select(sel)
      if (found.isNotEmpty()) {
        elements = found
        break
      }
    }

    val results = mutableListOf<ProductResult>()
    elements.take(24).forEachIndexed { idx, el ->
      val titleEl =
        el.selectFirst(
          "h3.product-name a, h3.heading-title a, .woocommerce-loop-product__title, h2.product-title a, h3.product-title a, .wd-entities-title a, h6.o_wsale_products_item_title a, .caption h4 a, .name a, .product-title a, h4 a, h2 a, h3 a, .product-title, .card__heading a"
        )
      val title = titleEl?.text()?.trim().orEmpty()
      if (title.isBlank()) return@forEachIndexed

      val linkEl =
        el.selectFirst(
          "h3.product-name a, h3.heading-title a, a.woocommerce-LoopProduct-link, .wd-entities-title a, h6.o_wsale_products_item_title a, .caption h4 a, h2 a, h3 a, h4 a, .name a, .card__heading a, a[href]"
        )
      val productHref = linkEl?.absUrl("href")?.ifBlank { linkEl.attr("href") }.orEmpty()

      val priceText =
        el.selectFirst(
            ".price ins .amount, .price .amount, .price-new, .oe_currency_value, .price, .product-price, .money, .price-item--regular"
          )
          ?.text()
          .orEmpty()
      val parsedPrice = parseEgpPrice(priceText)

      val imgSrc = extractImageSrc(el.selectFirst("img"))
      val fullText = el.text().lowercase(Locale.ROOT)
      val classNames = el.className().lowercase(Locale.ROOT)
      val stockBadgeHtml = el.select(".mk-rd-stock, .stock, .out-of-stock").outerHtml().lowercase(Locale.ROOT)
      val isOutOfStock =
        classNames.contains("outofstock") ||
          classNames.contains("out-of-stock") ||
          classNames.contains("sold-out") ||
          stockBadgeHtml.contains("--out") ||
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

  private fun extractImageSrc(imgEl: Element?): String? {
    return imgEl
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

  companion object {
    // Public storefront client header exposed in lampatronics.com HTML bundle
    private const val LAMPATRONICS_PUBLIC_APP_KEY =
      "base64:e7gBPVzThPSkHj28dl+67KoSh7dMYnhyOpgQCAJWSDE="
  }
}
