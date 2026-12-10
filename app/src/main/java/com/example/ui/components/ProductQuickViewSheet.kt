package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BomProjectEntity
import com.example.data.local.ThemeMode
import com.example.data.model.ProductResult
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.IntentHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductQuickViewSheet(
  product: ProductResult,
  searchedQuery: String,
  allResults: List<ProductResult>,
  bomProjects: List<BomProjectEntity>,
  activeBomProjectId: String,
  themeMode: ThemeMode,
  onDismiss: () -> Unit,
  onSelectProduct: (ProductResult) -> Unit,
  onAddToProject: (ProductResult, String) -> Unit,
  onCreateProject: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val (stockBg, stockFg) = stockBadgeColors(product.inStock, themeMode)
  val inquiryLabel = buildInquiryLabel(searchedQuery, product.title)

  var selectedProjectId by remember(activeBomProjectId) { mutableStateOf(activeBomProjectId) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var newProjectName by remember { mutableStateOf("") }

  val otherStoreMatches =
    remember(product, allResults) {
      val baseTokens = tokenizeForQuickCompare(product.title)
      allResults
        .asSequence()
        .filter { it.store.id != product.store.id }
        .map { candidate ->
          val overlap = tokenizeForQuickCompare(candidate.title).intersect(baseTokens).size
          candidate to overlap
        }
        .filter { (_, overlap) -> overlap >= 1 }
        .sortedWith(
          compareByDescending<Pair<ProductResult, Int>> { it.first.inStock }
            .thenByDescending { it.second }
            .thenBy { it.first.priceEgp ?: Double.MAX_VALUE }
        )
        .map { it.first }
        .take(6)
        .toList()
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Product Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
      ) {
        ProductThumbnail(
          imageUrl = product.imageUrl,
          contentDescription = product.title,
          modifier = Modifier.size(92.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = product.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${product.priceDisplay} ${strings.egpCurrency}",
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 20.sp,
              color = MaterialTheme.colorScheme.primary,
            )
            StockPill(
              inStock = product.inStock,
              label = if (product.inStock) strings.inStock else strings.outOfStock,
              bg = stockBg,
              fg = stockFg,
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text =
                  "${product.store.localizedName(strings.isArabic)} • ${
                    product.store.localizedArea(strings.isArabic)
                  }",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          Text(
            text = product.store.localizedAddress(strings.isArabic),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Direct Store Action Buttons
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { IntentHelper.openUrl(context, product.productUrl) },
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("quickview_open_product"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(strings.productLink)
        }
        Button(
          onClick = {
            IntentHelper.openWhatsApp(
              context = context,
              phoneNumber = product.store.whatsappNumber,
              componentName = inquiryLabel,
              isArabic = strings.isArabic,
            )
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = WhatsAppGreen.copy(alpha = 0.16f),
              contentColor = WhatsAppGreen,
            ),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("quickview_whatsapp"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Chat,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(strings.whatsapp)
        }
        OutlinedButton(
          onClick = {
            IntentHelper.openMaps(context, product.store.mapsUrl, product.store.addressEn)
          },
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("quickview_maps"),
        ) {
          Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(strings.mapsLocation)
        }
        OutlinedButton(
          onClick = { IntentHelper.openUrl(context, product.store.facebookUrl) },
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("quickview_facebook"),
        ) {
          Icon(
            imageVector = Icons.Filled.Public,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(strings.facebook)
        }
      }

      // Add to BOM Project Selector
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.quickViewAddToProject,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            bomProjects.forEach { project ->
              val selected = project.id == selectedProjectId
              FilterChip(
                selected = selected,
                onClick = { selectedProjectId = project.id },
                label = { Text(project.name) },
                leadingIcon =
                  if (selected) {
                    {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                      )
                    }
                  } else null,
              )
            }
            OutlinedButton(
              onClick = { showCreateDialog = true },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.quickViewCreateProject, style = MaterialTheme.typography.labelMedium)
            }
          }

          val targetProjectName =
            bomProjects.firstOrNull { it.id == selectedProjectId }?.name ?: ""
          Button(
            onClick = {
              onAddToProject(product, selectedProjectId)
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("quickview_add_to_bom_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.BookmarkAdd,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (targetProjectName.isNotBlank()) "${strings.addToBom} • $targetProjectName"
                else strings.quickViewAddToProject
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Other Stores Comparison
      Text(
        text = strings.quickViewCompareOtherStores,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      if (otherStoreMatches.isEmpty()) {
        Text(
          text = strings.quickViewNoOtherStores,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          otherStoreMatches.forEach { alt ->
            val (altBg, altFg) = stockBadgeColors(alt.inStock, themeMode)
            Surface(
              onClick = { onSelectProduct(alt) },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                  Text(
                    text = alt.store.localizedName(strings.isArabic),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = alt.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Column(
                  horizontalAlignment = Alignment.End,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = "${alt.priceDisplay} ${strings.egpCurrency}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  StockPill(
                    inStock = alt.inStock,
                    label = if (alt.inStock) strings.inStock else strings.outOfStock,
                    bg = altBg,
                    fg = altFg,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(strings.bomCreateProjectTitle) },
      text = {
        OutlinedTextField(
          value = newProjectName,
          onValueChange = { newProjectName = it },
          placeholder = { Text(strings.bomProjectNameHint) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (newProjectName.isNotBlank()) {
              onCreateProject(newProjectName.trim())
              newProjectName = ""
              showCreateDialog = false
            }
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) }
      },
    )
  }
}

private fun tokenizeForQuickCompare(title: String): Set<String> {
  return title
    .lowercase()
    .split(Regex("[^a-z0-9]+"))
    .filter { it.length >= 2 }
    .toSet()
}
