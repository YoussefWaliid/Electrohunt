package com.example.data.remote

import android.content.Context
import com.example.data.model.EgyptianStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Request

class StoreCatalogLoader(private val context: Context) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  private val overrideFileName = "stores_override.json"

  suspend fun loadStores(): List<EgyptianStore> =
    withContext(Dispatchers.IO) {
      val overrideFile = context.filesDir.resolve(overrideFileName)
      if (overrideFile.exists()) {
        runCatching {
            val content = overrideFile.readText()
            json.decodeFromString<List<EgyptianStore>>(content)
          }
          .getOrNull()
          ?.takeIf { it.isNotEmpty() }
          ?.let { return@withContext it }
      }
      val assetText = context.assets.open("stores.json").bufferedReader().use { it.readText() }
      json.decodeFromString<List<EgyptianStore>>(assetText)
    }

  suspend fun syncRemoteStoresJson(remoteUrl: String): Result<List<EgyptianStore>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val request = Request.Builder().url(remoteUrl.trim()).get().build()
        val body =
          HttpClientProvider.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
              error("HTTP ${response.code}")
            }
            response.body?.string() ?: error("Empty response")
          }
        val parsed = json.decodeFromString<List<EgyptianStore>>(body)
        require(parsed.isNotEmpty()) { "Store list is empty" }
        context.filesDir.resolve(overrideFileName).writeText(body)
        parsed
      }
    }

  suspend fun resetToBundledStores(): List<EgyptianStore> =
    withContext(Dispatchers.IO) {
      val overrideFile = context.filesDir.resolve(overrideFileName)
      if (overrideFile.exists()) overrideFile.delete()
      loadStores()
    }
}
