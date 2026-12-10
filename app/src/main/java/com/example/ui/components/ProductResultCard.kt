package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.local.ThemeMode
import com.example.data.model.ProductResult
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.InStockGreenBgDark
import com.example.ui.theme.InStockGreenBgLight
import com.example.ui.theme.InStockGreenDark
import com.example.ui.theme.InStockGreenLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutOfStockRedBgDark
import com.example.ui.theme.OutOfStockRedBgLight
import com.example.ui.theme.OutOfStockRedDark
import com.example.ui.theme.OutOfStockRedLight
import com.example.ui.theme.WhatsAppGreen
import com.example.util.IntentHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductResultCard(
  product: ProductResult,
  isLowestPrice: Boolean,
  isSavedInBom: Boolean,
  themeMode: ThemeMode,
  onToggleBom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val isDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

  val stockBg =
    if (product.inStock) {
      if (isDark) InStockGreenBgDark else InStockGreenBgLight
    } else {
      if (isDark) OutOfStockRedBgDark else OutOfStockRedBgLight
    }
  val stockFg =
    if (product.inStock) {
      if (isDark) InStockGreenDark else InStockGreenLight
    } else {
      if (isDark) OutOfStockRedDark else OutOfStockRedLight
    }

  Card(
    modifier = modifier.fillMaxWidth().testTag("product_card_${product.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (isLowestPrice) 1.5.dp else 1.dp,
        color =
          if (isLowestPrice) MaterialTheme.colorScheme.tertiary
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isLowestPrice) 3.dp else 1.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      if (isLowestPrice) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.padding(bottom = 8.dp),
        ) {
          Text(
            text = "★ ${strings.lowestPriceBadge}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        // Product thumbnail
        Box(
          modifier =
            Modifier.size(84.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
          contentAlignment = Alignment.Center,
        ) {
          if (!product.imageUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
              model = product.imageUrl,
              contentDescription = product.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(84.dp),
              loading = {
                Icon(
                  imageVector = Icons.Filled.Memory,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                  modifier = Modifier.size(32.dp),
                )
              },
              error = {
                Icon(
                  imageVector = Icons.Filled.Memory,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                  modifier = Modifier.size(32.dp),
                )
              },
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Memory,
              contentDescription = product.title,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.size(36.dp),
            )
          }
        }

        // Title, price, stock & bookmark
        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = product.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(end = 4.dp),
            )
            IconButton(
              onClick = onToggleBom,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .size(48.dp)
                  .testTag("bom_toggle_${product.id}"),
            ) {
              Icon(
                imageVector =
                  if (isSavedInBom) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (isSavedInBom) strings.savedInBom else strings.addToBom,
                tint =
                  if (isSavedInBom) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            // Price in EGP
            Text(
              text = "${product.priceDisplay} ${strings.egpCurrency}",
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp,
              color = MaterialTheme.colorScheme.primary,
            )

            // Stock Badge
            Surface(color = stockBg, shape = RoundedCornerShape(999.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              ) {
                Icon(
                  imageVector =
                    if (product.inStock) Icons.Filled.CheckCircle else Icons.Outlined.Cancel,
                  contentDescription = null,
                  tint = stockFg,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = if (product.inStock) strings.inStock else strings.outOfStock,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = stockFg,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Store & Branch Area Row
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.Storefront,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Column {
              Text(
                text = product.store.localizedName(strings.isArabic),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = product.store.localizedArea(strings.isArabic),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Quick Action Buttons: Product Link, Maps, WhatsApp, Facebook
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilledTonalButton(
          onClick = { IntentHelper.openUrl(context, product.productUrl) },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("open_product_${product.id}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = strings.productLink,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.productLink, style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
          onClick = {
            IntentHelper.openMaps(
              context = context,
              mapsUrl = product.store.mapsUrl,
              fallbackQuery = "${product.store.nameEn} ${product.store.areaEn}",
            )
          },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("open_maps_${product.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = strings.mapsLocation,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.mapsLocation, style = MaterialTheme.typography.labelMedium)
        }

        FilledTonalButton(
          onClick = {
            IntentHelper.openWhatsApp(
              context = context,
              phoneNumber = product.store.whatsappNumber,
              productTitle = product.title,
              isArabic = strings.isArabic,
            )
          },
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = WhatsAppGreen.copy(alpha = 0.14f),
              contentColor = WhatsAppGreen,
            ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("open_whatsapp_${product.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Chat,
            contentDescription = strings.whatsapp,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.whatsapp, style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
          onClick = { IntentHelper.openUrl(context, product.store.facebookUrl) },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = FacebookBlue),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("open_facebook_${product.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Public,
            contentDescription = strings.facebook,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(strings.facebook, style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}
