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

  fun openMaps(context: Context, mapsUrl: String, exactAddress: String) {
    val encodedAddress = URLEncoder.encode(exactAddress, StandardCharsets.UTF_8.name())
    val target =
      if (exactAddress.isNotBlank()) {
        "https://www.google.com/maps/search/?api=1&query=$encodedAddress"
      } else {
        mapsUrl
      }
    openUrl(context, target)
  }

  fun openWhatsApp(
    context: Context,
    phoneNumber: String,
    componentName: String?,
    isArabic: Boolean,
  ) {
    val cleanNumber = phoneNumber.replace("+", "").replace(" ", "").replace("-", "")
    if (cleanNumber.isBlank()) return
    val message =
      when {
        componentName.isNullOrBlank() && isArabic ->
          "السلام عليكم، أود الاستفسار عن توفر بعض القطع الإلكترونية لديكم."
        componentName.isNullOrBlank() ->
          "Hello, I would like to inquire about electronic component availability."
        isArabic ->
          "السلام عليكم، هل متوفر لديكم هذا المنتج: $componentName ؟ وما السعر الحالي؟"
        else ->
          "Hello, is \"$componentName\" currently in stock, and what is the current price?"
      }
    val encodedMsg = URLEncoder.encode(message, StandardCharsets.UTF_8.name())
    openUrl(context, "https://wa.me/$cleanNumber?text=$encodedMsg")
  }
}
