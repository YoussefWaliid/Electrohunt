package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object IntentHelper {
  fun openUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        val intent =
          Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(intent)
      }
      .onFailure {
        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
      }
  }

  fun openMaps(context: Context, mapsUrl: String, fallbackQuery: String) {
    val target =
      mapsUrl.ifBlank {
        "https://www.google.com/maps/search/?api=1&query=${
          URLEncoder.encode(fallbackQuery, StandardCharsets.UTF_8.name())
        }"
      }
    openUrl(context, target)
  }

  fun openWhatsApp(
    context: Context,
    phoneNumber: String,
    productTitle: String?,
    isArabic: Boolean,
  ) {
    val cleanNumber = phoneNumber.replace("+", "").replace(" ", "").replace("-", "")
    if (cleanNumber.isBlank()) return
    val message =
      when {
        productTitle.isNullOrBlank() && isArabic ->
          "السلام عليكم، أود الاستفسار عن توفر بعض القطع الإلكترونية لديكم."
        productTitle.isNullOrBlank() ->
          "Hello, I would like to inquire about electronic component availability."
        isArabic ->
          "السلام عليكم، هل متوفر لديكم هذا المنتج: $productTitle ؟ وما السعر الحالي؟"
        else ->
          "Hello, is \"$productTitle\" currently in stock, and what is the current price?"
      }
    val encodedMsg = URLEncoder.encode(message, StandardCharsets.UTF_8.name())
    openUrl(context, "https://wa.me/$cleanNumber?text=$encodedMsg")
  }
}
