package com.example.data.remote

import java.util.Locale

data class RelevanceResult(
  val isMatch: Boolean,
  val score: Int,
  val isAccessoryOrKit: Boolean,
)

object SearchRelevance {
  private val FILLER_TOKENS =
    setOf(
      "module",
      "modules",
      "sensor",
      "sensors",
      "board",
      "boards",
      "dev",
      "development",
      "chip",
      "chips",
      "ic",
      "ics",
      "kit",
      "for",
      "with",
      "and",
      "or",
      "the",
      "to",
      "of",
      "in",
      "a",
      "an",
      "pc",
      "pcs",
      "compatible",
      "original",
      "clone",
      "replacement",
      "high",
      "quality",
      "version",
      "type",
      "egypt",
      "بوردة",
      "بورده",
      "حساس",
      "موديول",
      "وحدة",
      "شريحة",
      "متوافق",
      "مع",
      "من",
      "في",
      "الى",
      "مصر",
    )

  private val GENERIC_FAMILY_TOKENS =
    setOf(
      "arduino",
      "raspberry",
      "pi",
      "adafruit",
      "waveshare",
      "sparkfun",
      "seeed",
      "dfrobot",
      "elecrow",
      "ard",
      "اردوينو",
      "راسبيري",
    )

  private val REVISION_TOKENS = setOf("r3", "rev3", "r4", "rev4", "v1", "v2", "v3", "v4")

  private val ACCESSORY_KEYWORDS =
    listOf(
      "case",
      "enclosure",
      "acrylic",
      "shell",
      "cover",
      "box",
      "sticker",
      "pinout",
      "cable",
      "cord",
      "usb cable",
      "holder",
      "bracket",
      "mount",
      "shield",
      "protosheild",
      "protoshield",
      "starter kit",
      "learning kit",
      "training kit",
      "robot kit",
      "car kit",
      "4wd",
      "expansion",
      "breakout base",
      "جراب",
      "علبة",
      "كابل",
      "سلك",
      "حامل",
      "شنطة",
      "ملصق",
      "درع",
      "حافظة",
    )

  private val TOKEN_ALIASES =
    mapOf(
      "r3" to listOf("rev3", "rev 3"),
      "rev3" to listOf("r3"),
      "r4" to listOf("rev4", "rev 4"),
      "rev4" to listOf("r4"),
      "wifi" to listOf("wi-fi", "wi fi"),
      "mic" to listOf("microphone"),
      "microphone" to listOf("mic"),
      "temp" to listOf("temperature"),
      "temperature" to listOf("temp"),
      "volt" to listOf("voltage"),
      "voltage" to listOf("volt"),
    )

  fun evaluate(query: String, title: String): RelevanceResult {
    val normQuery = normalizeText(query)
    val normTitle = normalizeText(title)
    if (normQuery.isBlank() || normTitle.isBlank()) {
      return RelevanceResult(isMatch = false, score = 0, isAccessoryOrKit = false)
    }

    val queryTokens = tokenize(normQuery).filter { it.isNotBlank() }
    if (queryTokens.isEmpty()) {
      return RelevanceResult(isMatch = false, score = 0, isAccessoryOrKit = false)
    }

    val titleTokens = tokenize(normTitle)
    val collapsedQuery = normQuery.replace(" ", "")
    val collapsedTitle = normTitle.replace(" ", "")

    // Meaningful tokens drop pure stopwords/fillers unless everything was a filler
    val meaningfulTokens =
      queryTokens.filter { it !in FILLER_TOKENS }.ifEmpty { queryTokens }

    val specificTokens =
      meaningfulTokens.filter {
        it !in GENERIC_FAMILY_TOKENS && it !in REVISION_TOKENS
      }
    val requiredSpecificTokens =
      if (specificTokens.isNotEmpty()) specificTokens else meaningfulTokens

    // Count how many required/meaningful tokens match in the title
    var matchedMeaningful = 0
    var matchedRequired = 0
    var earlyPositionHits = 0

    for (token in meaningfulTokens) {
      val hit = tokenMatchesTitle(token, titleTokens, normTitle, collapsedTitle)
      if (hit) {
        matchedMeaningful++
        if (token in requiredSpecificTokens) {
          matchedRequired++
        }
        val pos = normTitle.indexOf(token)
        if (pos in 0..18) {
          earlyPositionHits++
        }
      }
    }

    // Strict relevance rules:
    // 1. If the query contains specific/model tokens (e.g., "uno" in "Arduino Uno", "s3" in "ESP32 S3"),
    //    NEVER accept an item that matches zero specific tokens (e.g., rejects "Arduino Cable" or "Arduino Mega").
    if (matchedRequired == 0) {
      return RelevanceResult(isMatch = false, score = 0, isAccessoryOrKit = false)
    }

    // 2. For multi-spec queries (e.g., "ESP32 S3", "ESP32 CAM", "Stepper Motor", "OLED 0.96"):
    //    require all specific tokens (up to 3) to be present in the title, OR collapsed query match (e.g., "hcsr04").
    val fullCollapsedMatch =
      collapsedQuery.length >= 3 && collapsedTitle.contains(collapsedQuery)
    if (!fullCollapsedMatch) {
      if (requiredSpecificTokens.size in 2..3 && matchedRequired < requiredSpecificTokens.size) {
        return RelevanceResult(isMatch = false, score = 0, isAccessoryOrKit = false)
      }
      if (requiredSpecificTokens.size > 3 && matchedRequired * 2 < requiredSpecificTokens.size) {
        return RelevanceResult(isMatch = false, score = 0, isAccessoryOrKit = false)
      }
    }

    val isAccessory = detectUnrequestedAccessory(normQuery, normTitle)

    // Score calculation (0..120)
    var score = 0
    val ratio = matchedMeaningful.toDouble() / meaningfulTokens.size.toDouble()
    score += (ratio * 60.0).toInt()

    if (normTitle.contains(normQuery)) {
      score += 25
    }
    if (fullCollapsedMatch) {
      score += 15
    }
    if (earlyPositionHits > 0) {
      score += 10
    }
    if (normTitle.startsWith(normQuery) || collapsedTitle.startsWith(collapsedQuery)) {
      score += 10
    }
    if (isAccessory) {
      score -= 30
    }

    return RelevanceResult(
      isMatch = true,
      score = score.coerceIn(1, 120),
      isAccessoryOrKit = isAccessory,
    )
  }

  private fun tokenMatchesTitle(
    token: String,
    titleTokens: List<String>,
    normTitle: String,
    collapsedTitle: String,
  ): Boolean {
    if (titleTokens.any { t -> t == token || (token.length >= 3 && t.startsWith(token)) }) {
      return true
    }
    if (token.length >= 3 && collapsedTitle.contains(token)) {
      return true
    }
    // Check known electronics aliases (e.g., r3 <-> rev3, wifi <-> wi-fi)
    val aliases = TOKEN_ALIASES[token].orEmpty()
    for (alias in aliases) {
      val collapsedAlias = alias.replace(" ", "").replace("-", "")
      if (
        normTitle.contains(alias) ||
          (collapsedAlias.length >= 2 && collapsedTitle.contains(collapsedAlias))
      ) {
        return true
      }
    }
    return false
  }

  private fun detectUnrequestedAccessory(normQuery: String, normTitle: String): Boolean {
    for (kw in ACCESSORY_KEYWORDS) {
      if (!normQuery.contains(kw) && containsWholeWordOrPhrase(normTitle, kw)) {
        return true
      }
    }
    return false
  }

  private fun containsWholeWordOrPhrase(text: String, phrase: String): Boolean {
    if (phrase.contains(' ')) {
      return text.contains(phrase)
    }
    return tokenize(text).any { it == phrase }
  }

  fun normalizeText(raw: String): String {
    if (raw.isBlank()) return ""
    val sb = StringBuilder(raw.length)
    for (ch in raw.lowercase(Locale.ROOT)) {
      val mapped =
        when (ch) {
          '٠' -> '0'
          '١' -> '1'
          '٢' -> '2'
          '٣' -> '3'
          '٤' -> '4'
          '٥' -> '5'
          '٦' -> '6'
          '٧' -> '7'
          '٨' -> '8'
          '٩' -> '9'
          'أ', 'إ', 'آ' -> 'ا'
          'ى' -> 'ي'
          'ة' -> 'ه'
          '-', '_', '/', '\\', ',', '(', ')', '[', ']', '+', ':', ';', '|' -> ' '
          else -> ch
        }
      if (mapped.isLetterOrDigit() || mapped == '.' || mapped == ' ' || mapped in '\u0600'..'\u06FF') {
        sb.append(mapped)
      } else {
        sb.append(' ')
      }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
  }

  private fun tokenize(normalizedText: String): List<String> =
    normalizedText
      .split(' ')
      .map { it.trim('.') }
      .filter { it.isNotBlank() }
}
