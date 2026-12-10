package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.local.BomItemEntity
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlinx.coroutines.delay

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

  suspend fun openUrlsSequentially(
    context: Context,
    urls: List<String>,
    delayMs: Long = 320L,
  ) {
    val validUrls = urls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (validUrls.isEmpty()) return

    validUrls.forEachIndexed { idx, url ->
      runCatching {
        val intent =
          Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(intent)
      }
      if (idx < validUrls.lastIndex) {
        delay(delayMs)
      }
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

  fun openWhatsAppBomOrder(
    context: Context,
    phoneNumber: String,
    storeName: String,
    items: List<BomItemEntity>,
    isArabic: Boolean,
  ) {
    val cleanNumber = phoneNumber.replace("+", "").replace(" ", "").replace("-", "")
    if (cleanNumber.isBlank() || items.isEmpty()) return

    val pendingItems = items.filter { !it.isPurchased }.ifEmpty { items }
    val estimatedTotal = pendingItems.sumOf { (it.priceEgp ?: 0.0) * it.quantity }

    val message = buildString {
      if (isArabic) {
        appendLine("السلام عليكم، أود الاستفسار وطلب هذه القطع من $storeName:")
        appendLine()
        pendingItems.forEachIndexed { idx, item ->
          appendLine("${idx + 1}. ${item.title} × ${item.quantity}")
        }
        if (estimatedTotal > 0.0) {
          appendLine()
          appendLine("الإجمالي التقديري: ${String.format(Locale.US, "%.2f", estimatedTotal)} ج.م")
        }
        appendLine("هل جميع هذه القطع متوفرة حالياً؟")
      } else {
        appendLine("Hello $storeName, I would like to order / check availability for these items:")
        appendLine()
        pendingItems.forEachIndexed { idx, item ->
          appendLine("${idx + 1}. ${item.title} (Qty: ${item.quantity})")
        }
        if (estimatedTotal > 0.0) {
          appendLine()
          appendLine("Estimated Subtotal: ${String.format(Locale.US, "%.2f", estimatedTotal)} EGP")
        }
        appendLine("Are these items currently in stock?")
      }
    }

    val encodedMsg = URLEncoder.encode(message, StandardCharsets.UTF_8.name())
    openUrl(context, "https://wa.me/$cleanNumber?text=$encodedMsg")
  }
}
