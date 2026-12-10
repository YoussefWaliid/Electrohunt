package com.example

import com.example.data.local.UserPreferences
import com.example.data.model.EgyptianStore
import com.example.updater.InAppUpdater
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    assertTrue(InAppUpdater.compareSemVer("1.0.4", "1.0") > 0)
    assertTrue(InAppUpdater.compareSemVer("1.1.0", "1.0.9") > 0)
    assertTrue(InAppUpdater.compareSemVer("2.0.0", "1.9.9") > 0)
    assertEquals(0, InAppUpdater.compareSemVer("1.0.0", "1.0"))
    assertEquals(0, InAppUpdater.compareSemVer("1.0.4", "1.0.4"))
    assertTrue(InAppUpdater.compareSemVer("1.0.0", "1.2.0") < 0)
  }

  @Test
  fun sanitizeOwnerRepo_handlesPlainInputsAndFullUrls() {
    assertEquals("YoussefWaliid" to "Electrohunt", InAppUpdater.sanitizeOwnerRepo(" YoussefWaliid ", " Electrohunt "))
    assertEquals(
      "YoussefWaliid" to "Electrohunt",
      InAppUpdater.sanitizeOwnerRepo("https://github.com/YoussefWaliid/Electrohunt/", ""),
    )
    assertEquals(
      "YoussefWaliid" to "Electrohunt",
      InAppUpdater.sanitizeOwnerRepo("YoussefWaliid", "https://github.com/YoussefWaliid/Electrohunt.git"),
    )
    val defaults = UserPreferences()
    assertEquals("YoussefWaliid", defaults.githubOwner)
    assertEquals("Electrohunt", defaults.githubRepo)
  }

  @Test
  fun bundledStoresJson_containsOnly12VerifiedSearchableStores() {
    val file =
      listOf(
        File("src/main/assets/stores.json"),
        File("app/src/main/assets/stores.json"),
      ).first { it.exists() }

    val stores = json.decodeFromString<List<EgyptianStore>>(file.readText())
    assertEquals(12, stores.size)
    assertTrue(stores.all { it.searchSupported })

    val expectedIds =
      setOf(
        "microohm",
        "ram",
        "future",
        "free",
        "makers",
        "ampere",
        "uge",
        "lampatronics",
        "most",
        "mtm",
        "nekhely",
        "hdelectronics",
      )
    assertEquals(expectedIds, stores.map { it.id }.toSet())

    val removedIds =
      setOf("electropi", "robotech", "electronicshopeg", "dotelectronics", "ecomponents", "majd", "fablab")
    assertFalse(stores.any { it.id in removedIds })
  }
}
