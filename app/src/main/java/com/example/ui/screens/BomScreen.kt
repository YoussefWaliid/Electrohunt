package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BomItemEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.IntentHelper
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BomScreen(
  bomItems: List<BomItemEntity>,
  onUpdateQuantity: (String, Int) -> Unit,
  onRemoveItem: (String) -> Unit,
  onClearBom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  val totalCost =
    remember(bomItems) { bomItems.sumOf { (it.priceEgp ?: 0.0) * it.quantity } }

  val storeTotals =
    remember(bomItems, strings.isArabic) {
      bomItems
        .groupBy { it.localizedStoreName(strings.isArabic) }
        .mapValues { (_, list) -> list.sumOf { (it.priceEgp ?: 0.0) * it.quantity } }
    }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp)) {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.bomTitle,
          style = MaterialTheme.typography.headlineMedium,
        )
        if (bomItems.isNotEmpty()) {
          TextButton(
            onClick = onClearBom,
            modifier = Modifier.testTag("bom_clear_all_btn"),
          ) {
            Text(strings.bomClearAll, color = MaterialTheme.colorScheme.error)
          }
        }
      }

      if (bomItems.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.BookmarkBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            modifier = Modifier.size(64.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = strings.bomEmptyTitle,
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.bomEmptySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
          // Summary Card
          item {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
              modifier = Modifier.fillMaxWidth().testTag("bom_summary_card"),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = strings.bomTotalEstimate,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Bottom,
                ) {
                  Text(
                    text =
                      "${String.format(Locale.US, "%.2f", totalCost)} ${strings.egpCurrency}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = "${bomItems.sumOf { it.quantity }} ${strings.bomItemsCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                  )
                }

                if (storeTotals.isNotEmpty()) {
                  HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                  )
                  Text(
                    text = strings.bomStoreBreakdown,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  storeTotals.forEach { (storeName, sum) ->
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = storeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      Text(
                        text =
                          "${String.format(Locale.US, "%.2f", sum)} ${strings.egpCurrency}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                  onClick = {
                    val shareText = buildBomShareText(bomItems, totalCost, strings.isArabic)
                    val sendIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                      }
                    context.startActivity(
                      Intent.createChooser(sendIntent, strings.bomShareExport)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                  },
                  modifier = Modifier.fillMaxWidth().testTag("bom_share_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = strings.bomShareExport,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.bomShareExport)
                }
              }
            }
          }

          items(bomItems, key = { it.id }) { item ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth().testTag("bom_item_${item.id}"),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text =
                        "${item.localizedStoreName(strings.isArabic)} • ${
                          item.localizedStoreArea(strings.isArabic)
                        }",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = { onRemoveItem(item.id) },
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("bom_delete_${item.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Delete,
                      contentDescription = "Remove",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val subtotal = (item.priceEgp ?: 0.0) * item.quantity
                  Text(
                    text =
                      if (item.priceEgp != null) {
                        "${String.format(Locale.US, "%.2f", subtotal)} ${strings.egpCurrency}"
                      } else {
                        "${item.priceDisplay} ${strings.egpCurrency}"
                      },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                  )

                  // Quantity stepper
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(
                        onClick = { onUpdateQuantity(item.id, item.quantity - 1) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                      }
                      Text(
                        text = item.quantity.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp),
                      )
                      IconButton(
                        onClick = { onUpdateQuantity(item.id, item.quantity + 1) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                      }
                    }
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  OutlinedButton(
                    onClick = { IntentHelper.openUrl(context, item.productUrl) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.productLink, style = MaterialTheme.typography.labelMedium)
                  }
                  OutlinedButton(
                    onClick = {
                      IntentHelper.openMaps(
                        context,
                        item.mapsUrl,
                        item.storeAddressEn.ifBlank { "${item.storeNameEn} ${item.storeAreaEn}" },
                      )
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.Filled.LocationOn,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.mapsLocation, style = MaterialTheme.typography.labelMedium)
                  }
                  Button(
                    onClick = {
                      IntentHelper.openWhatsApp(
                        context,
                        item.whatsappNumber,
                        item.title,
                        strings.isArabic,
                      )
                    },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen.copy(alpha = 0.15f),
                        contentColor = WhatsAppGreen,
                      ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.AutoMirrored.Filled.Chat,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.whatsapp, style = MaterialTheme.typography.labelMedium)
                  }
                  OutlinedButton(
                    onClick = { IntentHelper.openUrl(context, item.facebookUrl) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FacebookBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      Icons.Filled.Public,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.facebook, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun buildBomShareText(
  items: List<BomItemEntity>,
  totalCost: Double,
  isArabic: Boolean,
): String = buildString {
  appendLine(if (isArabic) "قائمة قطع المشروع - ElectroHunt" else "ElectroHunt - Project BOM")
  appendLine("-----------------------------------")
  items.forEachIndexed { i, item ->
    val unit = item.priceEgp?.let { String.format(Locale.US, "%.2f", it) } ?: item.priceDisplay
    appendLine(
      "${i + 1}. ${item.title} (x${item.quantity}) - $unit EGP @ ${item.localizedStoreName(isArabic)}"
    )
  }
  appendLine("-----------------------------------")
  appendLine(
    if (isArabic) "الإجمالي التقديري: ${String.format(Locale.US, "%.2f", totalCost)} ج.م"
    else "Estimated Total: ${String.format(Locale.US, "%.2f", totalCost)} EGP"
  )
}
