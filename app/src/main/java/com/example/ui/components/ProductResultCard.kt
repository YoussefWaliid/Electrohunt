package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun ProductResultCard(
  product: ProductResult,
  searchedQuery: String = "",
  isGridView: Boolean = false,
  isLowestPrice: Boolean,
  isSavedInBom: Boolean,
  themeMode: ThemeMode,
  onToggleBom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (isGridView) {
    ProductGridCard(
      product = product,
      searchedQuery = searchedQuery,
      isLowestPrice = isLowestPrice,
      isSavedInBom = isSavedInBom,
      themeMode = themeMode,
      onToggleBom = onToggleBom,
      modifier = modifier,
    )
  } else {
    ProductListCard(
      product = product,
      searchedQuery = searchedQuery,
      isLowestPrice = isLowestPrice,
      isSavedInBom = isSavedInBom,
      themeMode = themeMode,
      onToggleBom = onToggleBom,
      modifier = modifier,
    )
  }
}

@Composable
fun ProductListCard(
  product: ProductResult,
  searchedQuery: String,
  isLowestPrice: Boolean,
  isSavedInBom: Boolean,
  themeMode: ThemeMode,
  onToggleBom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val (stockBg, stockFg) = stockBadgeColors(product.inStock, themeMode)
  val inquiryLabel = buildInquiryLabel(searchedQuery, product.title)

  Card(
    modifier = modifier.fillMaxWidth().testTag("product_card_${product.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (isLowestPrice) 1.5.dp else 1.dp,
        color =
          if (isLowestPrice) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        ProductThumbnail(
          imageUrl = product.imageUrl,
          contentDescription = product.title,
          modifier = Modifier.size(76.dp),
        )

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
                  .size(40.dp)
                  .testTag("bom_toggle_${product.id}"),
            ) {
              Icon(
                imageVector =
                  if (isSavedInBom) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (isSavedInBom) strings.savedInBom else strings.addToBom,
                tint =
                  if (isSavedInBom) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${product.priceDisplay} ${strings.egpCurrency}",
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
              color = MaterialTheme.colorScheme.primary,
            )

            StockPill(
              inStock = product.inStock,
              label = if (product.inStock) strings.inStock else strings.outOfStock,
              bg = stockBg,
              fg = stockFg,
            )

            if (isLowestPrice) {
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "★ ${strings.lowestPriceBadge}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          // Store Tag + Area
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Storefront,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = product.store.localizedName(strings.isArabic),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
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

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
      Spacer(modifier = Modifier.height(6.dp))

      // Single clean bottom action row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactActionPill(
          icon = Icons.AutoMirrored.Filled.OpenInNew,
          label = strings.productLink,
          tint = MaterialTheme.colorScheme.primary,
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          onClick = { IntentHelper.openUrl(context, product.productUrl) },
          testTag = "open_product_${product.id}",
        )
        CompactActionPill(
          icon = Icons.Filled.LocationOn,
          label = strings.mapsLocation,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          onClick = {
            IntentHelper.openMaps(context, product.store.mapsUrl, product.store.addressEn)
          },
          testTag = "open_maps_${product.id}",
        )
        CompactActionPill(
          icon = Icons.AutoMirrored.Filled.Chat,
          label = strings.whatsapp,
          tint = WhatsAppGreen,
          containerColor = WhatsAppGreen.copy(alpha = 0.12f),
          onClick = {
            IntentHelper.openWhatsApp(
              context = context,
              phoneNumber = product.store.whatsappNumber,
              componentName = inquiryLabel,
              isArabic = strings.isArabic,
            )
          },
          testTag = "open_whatsapp_${product.id}",
        )
        CompactActionPill(
          icon = Icons.Filled.Public,
          label = strings.facebook,
          tint = FacebookBlue,
          containerColor = FacebookBlue.copy(alpha = 0.10f),
          onClick = { IntentHelper.openUrl(context, product.store.facebookUrl) },
          testTag = "open_facebook_${product.id}",
        )
      }
    }
  }
}

@Composable
fun ProductGridCard(
  product: ProductResult,
  searchedQuery: String,
  isLowestPrice: Boolean,
  isSavedInBom: Boolean,
  themeMode: ThemeMode,
  onToggleBom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val (stockBg, stockFg) = stockBadgeColors(product.inStock, themeMode)
  val inquiryLabel = buildInquiryLabel(searchedQuery, product.title)

  Card(
    modifier = modifier.fillMaxWidth().testTag("product_card_${product.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (isLowestPrice) 1.5.dp else 1.dp,
        color =
          if (isLowestPrice) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Box(modifier = Modifier.fillMaxWidth()) {
        ProductThumbnail(
          imageUrl = product.imageUrl,
          contentDescription = product.title,
          modifier = Modifier.fillMaxWidth().height(112.dp),
        )
        // Top-left Stock Pill
        Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
          StockPill(
            inStock = product.inStock,
            label = if (product.inStock) strings.inStock else strings.outOfStock,
            bg = stockBg,
            fg = stockFg,
          )
        }
        // Top-right Bookmark
        Surface(
          onClick = onToggleBom,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(6.dp)
              .size(34.dp)
              .testTag("bom_toggle_${product.id}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector =
                if (isSavedInBom) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
              contentDescription = if (isSavedInBom) strings.savedInBom else strings.addToBom,
              tint =
                if (isSavedInBom) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = product.title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        minLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${product.priceDisplay} ${strings.egpCurrency}",
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
        )
        if (isLowestPrice) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = "★",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Store Chip
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Storefront,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = product.store.localizedName(strings.isArabic),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

      // Compact single-row icon actions
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GridIconAction(
          icon = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = strings.productLink,
          tint = MaterialTheme.colorScheme.primary,
          onClick = { IntentHelper.openUrl(context, product.productUrl) },
          testTag = "open_product_${product.id}",
        )
        GridIconAction(
          icon = Icons.Filled.LocationOn,
          contentDescription = strings.mapsLocation,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          onClick = {
            IntentHelper.openMaps(context, product.store.mapsUrl, product.store.addressEn)
          },
          testTag = "open_maps_${product.id}",
        )
        GridIconAction(
          icon = Icons.AutoMirrored.Filled.Chat,
          contentDescription = strings.whatsapp,
          tint = WhatsAppGreen,
          onClick = {
            IntentHelper.openWhatsApp(
              context = context,
              phoneNumber = product.store.whatsappNumber,
              componentName = inquiryLabel,
              isArabic = strings.isArabic,
            )
          },
          testTag = "open_whatsapp_${product.id}",
        )
        GridIconAction(
          icon = Icons.Filled.Public,
          contentDescription = strings.facebook,
          tint = FacebookBlue,
          onClick = { IntentHelper.openUrl(context, product.store.facebookUrl) },
          testTag = "open_facebook_${product.id}",
        )
      }
    }
  }
}

@Composable
fun ShimmerProductPlaceholder(isGrid: Boolean, modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "shimmer")
  val shift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1000f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1100, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "shimmer_offset",
    )

  val baseColor = MaterialTheme.colorScheme.surfaceVariant
  val highlightColor = MaterialTheme.colorScheme.surface
  val brush =
    Brush.linearGradient(
      colors = listOf(baseColor, highlightColor, baseColor),
      start = Offset(shift - 300f, 0f),
      end = Offset(shift, 300f),
    )

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    if (isGrid) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier =
            Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp)).background(brush)
        )
        Box(
          modifier =
            Modifier.fillMaxWidth(0.85f).height(14.dp).clip(RoundedCornerShape(6.dp)).background(brush)
        )
        Box(
          modifier =
            Modifier.fillMaxWidth(0.5f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(brush)
        )
        Box(
          modifier =
            Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(8.dp)).background(brush)
        )
      }
    } else {
      Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(brush)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier =
              Modifier.fillMaxWidth(0.9f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(brush)
          )
          Box(
            modifier =
              Modifier.fillMaxWidth(0.45f).height(18.dp).clip(RoundedCornerShape(6.dp)).background(brush)
          )
          Box(
            modifier =
              Modifier.fillMaxWidth(0.65f).height(20.dp).clip(RoundedCornerShape(8.dp)).background(brush)
          )
        }
      }
    }
  }
}

@Composable
private fun ProductThumbnail(
  imageUrl: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
    contentAlignment = Alignment.Center,
  ) {
    if (!imageUrl.isNullOrBlank()) {
      SubcomposeAsyncImage(
        model = imageUrl,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        loading = {
          Icon(
            imageVector = Icons.Filled.Memory,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(28.dp),
          )
        },
        error = {
          Icon(
            imageVector = Icons.Filled.Memory,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(28.dp),
          )
        },
      )
    } else {
      Icon(
        imageVector = Icons.Filled.Memory,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.size(30.dp),
      )
    }
  }
}

@Composable
private fun StockPill(
  inStock: Boolean,
  label: String,
  bg: Color,
  fg: Color,
) {
  Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
      Icon(
        imageVector = if (inStock) Icons.Filled.CheckCircle else Icons.Outlined.Cancel,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(11.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CompactActionPill(
  icon: ImageVector,
  label: String,
  tint: Color,
  containerColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    color = containerColor,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = tint,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun GridIconAction(
  icon: ImageVector,
  contentDescription: String,
  tint: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier.minimumInteractiveComponentSize().size(38.dp).testTag(testTag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
  }
}

@Composable
private fun stockBadgeColors(inStock: Boolean, themeMode: ThemeMode): Pair<Color, Color> {
  val isDark =
    when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
  return if (inStock) {
    (if (isDark) InStockGreenBgDark else InStockGreenBgLight) to
      (if (isDark) InStockGreenDark else InStockGreenLight)
  } else {
    (if (isDark) OutOfStockRedBgDark else OutOfStockRedBgLight) to
      (if (isDark) OutOfStockRedDark else OutOfStockRedLight)
  }
}

private fun buildInquiryLabel(searchedQuery: String, title: String): String {
  val cleanQuery = searchedQuery.trim()
  return if (cleanQuery.isNotEmpty() && !title.contains(cleanQuery, ignoreCase = true)) {
    "$cleanQuery ($title)"
  } else {
    title
  }
}
