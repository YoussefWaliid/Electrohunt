package com.example

import com.example.data.model.EgyptianStore
import com.example.updater.InAppUpdater
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  @Test
  fun compareSemVer_detectsNewerPatchAndMinor() {
    assertTrue(InAppUpdater.compareSemVer("1.0.1", "1.0") > 0)
    assertTrue(InAppUpdater.compareSemVer("1.1.0", "1.0.9") > 0)
    assertTrue(InAppUpdater.compareSemVer("2.0.0", "1.9.9") > 0)
    assertEquals(0, InAppUpdater.compareSemVer("1.0.0", "1.0"))
    assertTrue(InAppUpdater.compareSemVer("1.0.0", "1.2.0") < 0)
  }

  @Test
  fun bundledStoresJson_parsesAllEgyptianStores() {
    val file =
      listOf(
        File("src/main/assets/stores.json"),
        File("app/src/main/assets/stores.json"),
      ).first { it.exists() }

    val stores = json.decodeFromString<List<EgyptianStore>>(file.readText())
    assertTrue(stores.size >= 18)
    assertTrue(stores.any { it.id == "microohm" && it.searchSupported })
    assertTrue(stores.any { it.id == "nekhely" && !it.searchSupported })
  }
}
