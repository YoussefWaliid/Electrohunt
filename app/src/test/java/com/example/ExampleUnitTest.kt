package com.example

import com.example.data.local.UserPreferences
import com.example.data.model.EgyptianStore
import com.example.data.remote.SearchRelevance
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
  fun searchRelevance_filtersFalsePositivesAndFlagsAccessories() {
    // Arduino Uno should accept Uno boards (including Rev3/Clone) and reject Mega/Cables/OLED
    assertTrue(SearchRelevance.evaluate("Arduino Uno", "Arduino Uno R3 CH340").isMatch)
    assertTrue(SearchRelevance.evaluate("Arduino Uno", "Uno R3 - Clone Original Chips").isMatch)
    assertTrue(SearchRelevance.evaluate("Arduino Uno", "Arduino Uno Rev3 SMD").isMatch)
    assertFalse(SearchRelevance.evaluate("Arduino Uno", "Arduino Mega 2560 R3").isMatch)
    assertFalse(SearchRelevance.evaluate("Arduino Uno", "Arduino Cable 1.5 M").isMatch)
    assertFalse(SearchRelevance.evaluate("Arduino Uno", "2.42\" OLED Display Module").isMatch)

    val unoBoard = SearchRelevance.evaluate("Arduino Uno", "Arduino Uno R3")
    val unoCase = SearchRelevance.evaluate("Arduino Uno", "Clear Acrylic Case Enclosure for Arduino UNO")
    assertTrue(unoBoard.isMatch && !unoBoard.isAccessoryOrKit)
    assertTrue(unoCase.isMatch && unoCase.isAccessoryOrKit)
    assertTrue(unoBoard.score > unoCase.score)

    // ESP32 should reject description-only matches
    assertTrue(SearchRelevance.evaluate("ESP32", "ESP32 Development Board (Wi-Fi + Bluetooth)").isMatch)
    assertFalse(SearchRelevance.evaluate("ESP32", "Water Level Sensor Module").isMatch)
    assertFalse(SearchRelevance.evaluate("ESP32", "MAX98357A I2S 3W Class-D Audio Amplifier").isMatch)

    // Multi-token ESP32 S3 must reject plain ESP32-CAM or ESP32-C6
    assertTrue(SearchRelevance.evaluate("ESP32 S3", "ESP32-S3-N8R2 WiFi + Bluetooth").isMatch)
    assertFalse(SearchRelevance.evaluate("ESP32 S3", "ESP32-CAM Development Board").isMatch)
    assertFalse(SearchRelevance.evaluate("ESP32 S3", "ESP32-C6 Development Board").isMatch)

    // Hyphen/space/prefix variants
    assertTrue(SearchRelevance.evaluate("HC-SR04", "Ultrasonic Distance Sensor HCSR04").isMatch)
    assertTrue(SearchRelevance.evaluate("LM2596", "LM2596HVS-ADJ DC-DC Step-Down Module").isMatch)
    assertTrue(SearchRelevance.evaluate("INMP441", "INMP441 MEMS Microphone Module (I2S)").isMatch)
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
