package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BomItemEntity
import com.example.data.local.BomProjectEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WhatsAppGreen
import com.example.util.IntentHelper
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BomScreen(
  projects: List<BomProjectEntity> = emptyList(),
  activeProjectId: String = "",
  allBomItems: List<BomItemEntity> = emptyList(),
  bomItems: List<BomItemEntity>,
  onSelectProject: (String) -> Unit = {},
  onCreateProject: (String) -> Unit = {},
  onRenameProject: (String, String) -> Unit = { _, _ -> },
  onDeleteProject: (String) -> Unit = {},
  onTogglePurchased: (String, Boolean) -> Unit = { _, _ -> },
  onUpdateQuantity: (String, Int) -> Unit,
  onRemoveItem: (String) -> Unit,
  onClearBom: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var showCreateDialog by remember { mutableStateOf(false) }
  var showRenameDialog by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var projectInputName by remember { mutableStateOf("") }

  val activeProject =
    remember(projects, activeProjectId) {
      projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()
    }

  val totalCost = remember(bomItems) { bomItems.sumOf { (it.priceEgp ?: 0.0) * it.quantity } }
  val remainingCost =
    remember(bomItems) {
      bomItems.filter { !it.isPurchased }.sumOf { (it.priceEgp ?: 0.0) * it.quantity }
    }
  val purchasedCount = remember(bomItems) { bomItems.count { it.isPurchased } }
  val purchasedProgress =
    if (bomItems.isEmpty()) 0f else purchasedCount.toFloat() / bomItems.size.toFloat()

  val groupedByStore =
    remember(bomItems, strings.isArabic) {
      bomItems
        .groupBy { it.storeId }
        .entries
        .sortedBy { (_, items) -> items.firstOrNull()?.localizedStoreName(strings.isArabic) ?: "" }
    }

  val expandedStates = remember { mutableStateMapOf<String, Boolean>() }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 920.dp)) {
      Spacer(modifier = Modifier.height(6.dp))

      // Header Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.bomTitle,
          style = MaterialTheme.typography.headlineMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (activeProject != null) {
            IconButton(
              onClick = {
                projectInputName = activeProject.name
                showRenameDialog = true
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("bom_rename_project_btn"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = strings.bomRenameProjectTitle,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (projects.size > 1 && activeProject != null) {
            IconButton(
              onClick = { showDeleteDialog = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("bom_delete_project_btn"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = strings.bomDeleteProjectTitle,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
          if (bomItems.isNotEmpty()) {
            TextButton(
              onClick = onClearBom,
              modifier = Modifier.testTag("bom_clear_all_btn"),
            ) {
              Text(strings.bomClearAll, color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }

      // Project Switcher Bar
      if (projects.isNotEmpty()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(vertical = 4.dp)
              .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          projects.forEach { project ->
            val selected = project.id == (activeProject?.id ?: activeProjectId)
            val projectTotal =
              allBomItems
                .asSequence()
                .filter { it.projectId == project.id }
                .sumOf { (it.priceEgp ?: 0.0) * it.quantity }
            val projectCount = allBomItems.count { it.projectId == project.id }

            FilterChip(
              selected = selected,
              onClick = { onSelectProject(project.id) },
              label = {
                Text(
                  text =
                    if (projectCount > 0) {
                      "${project.name} (${String.format(Locale.US, "%.0f", projectTotal)})"
                    } else {
                      project.name
                    }
                )
              },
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
              modifier = Modifier.testTag("bom_project_chip_${project.id}"),
            )
          }

          OutlinedButton(
            onClick = {
              projectInputName = ""
              showCreateDialog = true
            },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("bom_new_project_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.bomNewProject, style = MaterialTheme.typography.labelMedium)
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
          contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
        ) {
          // Project Summary Card
          item {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surface
                ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth().testTag("bom_summary_card"),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column {
                    Text(
                      text = strings.bomRemainingBalance,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text =
                        "${String.format(Locale.US, "%.2f", remainingCost)} ${strings.egpCurrency}",
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 26.sp,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = strings.bomTotalEstimate,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text =
                        "${String.format(Locale.US, "%.2f", totalCost)} ${strings.egpCurrency}",
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 15.sp,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "$purchasedCount/${bomItems.size} ${strings.bomPurchasedProgress}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "${bomItems.sumOf { it.quantity }} ${strings.bomItemsCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                  progress = { purchasedProgress },
                  modifier = Modifier.fillMaxWidth().height(5.dp),
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = {
                      val urls =
                        bomItems
                          .filter { !it.isPurchased }
                          .ifEmpty { bomItems }
                          .map { it.productUrl }
                      coroutineScope.launch { IntentHelper.openUrlsSequentially(context, urls) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier =
                      Modifier.weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("bom_open_all_project_links_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.Launch,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = strings.bomOpenAllLinks,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  OutlinedButton(
                    onClick = {
                      val shareText =
                        buildBomShareText(
                          projectName = activeProject?.name ?: strings.bomTitle,
                          items = bomItems,
                          totalCost = totalCost,
                          remainingCost = remainingCost,
                          isArabic = strings.isArabic,
                        )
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
                    shape = RoundedCornerShape(12.dp),
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("bom_share_btn"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Share,
                      contentDescription = strings.bomShareExport,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.bomShareExport)
                  }
                }
              }
            }
          }

          // Store-Grouped Collapsible Sections
          items(groupedByStore, key = { it.key }) { (storeId, storeItems) ->
            val expanded = expandedStates[storeId] ?: true
            val firstItem = storeItems.first()
            val storeName = firstItem.localizedStoreName(strings.isArabic)
            val storeArea = firstItem.localizedStoreArea(strings.isArabic)
            val storeSubtotal = storeItems.sumOf { (it.priceEgp ?: 0.0) * it.quantity }
            val storeRemaining =
              storeItems.filter { !it.isPurchased }.sumOf { (it.priceEgp ?: 0.0) * it.quantity }
            val storePurchased = storeItems.count { it.isPurchased }
            val storeProgress = storePurchased.toFloat() / storeItems.size.toFloat()

            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth().testTag("bom_store_group_$storeId"),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                // Store Group Header (Click to collapse/expand)
                Surface(
                  onClick = { expandedStates[storeId] = !expanded },
                  color = MaterialTheme.colorScheme.surface,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Column {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Surface(
                          color = MaterialTheme.colorScheme.primaryContainer,
                          shape = RoundedCornerShape(10.dp),
                          modifier = Modifier.size(36.dp),
                        ) {
                          Box(contentAlignment = Alignment.Center) {
                            Icon(
                              imageVector = Icons.Filled.Storefront,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.onPrimaryContainer,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = storeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = "$storeArea • ${storeItems.size} ${strings.bomItemsCount} ($storePurchased/${storeItems.size} ${strings.bomPurchasedProgress})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }

                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                          Text(
                            text =
                              "${String.format(Locale.US, "%.2f", storeRemaining)} ${strings.egpCurrency}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                          )
                          if (storeRemaining != storeSubtotal) {
                            Text(
                              text =
                                "${strings.bomSubtotalLabel}: ${String.format(Locale.US, "%.0f", storeSubtotal)}",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                          imageVector =
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                      progress = { storeProgress },
                      modifier = Modifier.fillMaxWidth().height(3.dp),
                    )
                  }
                }

                // Store Batch Actions (Open All Links + WhatsApp Order + Maps + Facebook)
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      val storeUrls =
                        storeItems
                          .filter { !it.isPurchased }
                          .ifEmpty { storeItems }
                          .map { it.productUrl }
                      coroutineScope.launch {
                        IntentHelper.openUrlsSequentially(context, storeUrls)
                      }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("bom_store_open_all_$storeId"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.Launch,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.bomOpenAllLinks, style = MaterialTheme.typography.labelMedium)
                  }

                  Button(
                    onClick = {
                      IntentHelper.openWhatsAppBomOrder(
                        context = context,
                        phoneNumber = firstItem.whatsappNumber,
                        storeName = storeName,
                        items = storeItems,
                        isArabic = strings.isArabic,
                      )
                    },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen.copy(alpha = 0.16f),
                        contentColor = WhatsAppGreen,
                      ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("bom_store_whatsapp_$storeId"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.Chat,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.bomWhatsAppOrder, style = MaterialTheme.typography.labelMedium)
                  }

                  OutlinedButton(
                    onClick = {
                      IntentHelper.openMaps(
                        context,
                        firstItem.mapsUrl,
                        firstItem.storeAddressEn.ifBlank { "$storeName $storeArea" },
                      )
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LocationOn,
                      contentDescription = strings.mapsLocation,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.mapsLocation, style = MaterialTheme.typography.labelMedium)
                  }

                  OutlinedButton(
                    onClick = { IntentHelper.openUrl(context, firstItem.facebookUrl) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Public,
                      contentDescription = strings.facebook,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.facebook, style = MaterialTheme.typography.labelMedium)
                  }
                }

                // Store Items Checklist
                AnimatedVisibility(visible = expanded) {
                  Column(modifier = Modifier.padding(top = 10.dp)) {
                    storeItems.forEachIndexed { idx, item ->
                      if (idx > 0) {
                        HorizontalDivider(
                          modifier = Modifier.padding(vertical = 8.dp),
                          color = MaterialTheme.colorScheme.outline,
                        )
                      } else {
                        HorizontalDivider(
                          modifier = Modifier.padding(bottom = 8.dp),
                          color = MaterialTheme.colorScheme.outline,
                        )
                      }

                      BomStoreItemRow(
                        item = item,
                        currency = strings.egpCurrency,
                        purchasedLabel = strings.bomPurchasedLabel,
                        onTogglePurchased = { checked -> onTogglePurchased(item.id, checked) },
                        onUpdateQuantity = { qty -> onUpdateQuantity(item.id, qty) },
                        onOpenLink = { IntentHelper.openUrl(context, item.productUrl) },
                        onRemove = { onRemoveItem(item.id) },
                      )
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

  if (showCreateDialog) {
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(strings.bomCreateProjectTitle) },
      text = {
        OutlinedTextField(
          value = projectInputName,
          onValueChange = { projectInputName = it },
          placeholder = { Text(strings.bomProjectNameHint) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (projectInputName.isNotBlank()) {
              onCreateProject(projectInputName.trim())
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

  if (showRenameDialog && activeProject != null) {
    AlertDialog(
      onDismissRequest = { showRenameDialog = false },
      title = { Text(strings.bomRenameProjectTitle) },
      text = {
        OutlinedTextField(
          value = projectInputName,
          onValueChange = { projectInputName = it },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (projectInputName.isNotBlank()) {
              onRenameProject(activeProject.id, projectInputName.trim())
              showRenameDialog = false
            }
          }
        ) {
          Text(strings.rename)
        }
      },
      dismissButton = {
        TextButton(onClick = { showRenameDialog = false }) { Text(strings.cancel) }
      },
    )
  }

  if (showDeleteDialog && activeProject != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text(strings.bomDeleteProjectTitle) },
      text = { Text(activeProject.name) },
      confirmButton = {
        Button(
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          onClick = {
            onDeleteProject(activeProject.id)
            showDeleteDialog = false
          },
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun BomStoreItemRow(
  item: BomItemEntity,
  currency: String,
  purchasedLabel: String,
  onTogglePurchased: (Boolean) -> Unit,
  onUpdateQuantity: (Int) -> Unit,
  onOpenLink: () -> Unit,
  onRemove: () -> Unit,
) {
  val lineAlpha = if (item.isPurchased) 0.52f else 1f
  val lineDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None
  val subtotal = (item.priceEgp ?: 0.0) * item.quantity

  Column(modifier = Modifier.fillMaxWidth().alpha(lineAlpha).testTag("bom_item_${item.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Checkbox(
        checked = item.isPurchased,
        onCheckedChange = onTogglePurchased,
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("bom_purchased_${item.id}"),
      )
      Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          textDecoration = lineDecoration,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text =
              if (item.priceEgp != null) {
                "${String.format(Locale.US, "%.2f", subtotal)} $currency"
              } else {
                "${item.priceDisplay} $currency"
              },
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textDecoration = lineDecoration,
            color = MaterialTheme.colorScheme.primary,
          )
          if (item.isPurchased) {
            Text(
              text = "• $purchasedLabel",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }

      IconButton(
        onClick = onOpenLink,
        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = "Open product",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      IconButton(
        onClick = onRemove,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .size(36.dp)
            .testTag("bom_delete_${item.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.Delete,
          contentDescription = "Remove",
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 48.dp, top = 4.dp),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { onUpdateQuantity(item.quantity - 1) },
            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp),
          ) {
            Icon(
              Icons.Filled.Remove,
              contentDescription = "Decrease quantity",
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = item.quantity.toString(),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
          IconButton(
            onClick = { onUpdateQuantity(item.quantity + 1) },
            modifier = Modifier.minimumInteractiveComponentSize().size(36.dp),
          ) {
            Icon(
              Icons.Filled.Add,
              contentDescription = "Increase quantity",
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}

private fun buildBomShareText(
  projectName: String,
  items: List<BomItemEntity>,
  totalCost: Double,
  remainingCost: Double,
  isArabic: Boolean,
): String = buildString {
  appendLine(if (isArabic) "$projectName - قائمة قطع ElectroHunt" else "ElectroHunt BOM - $projectName")
  appendLine("-----------------------------------")
  items.groupBy { it.localizedStoreName(isArabic) }.forEach { (storeName, storeItems) ->
    appendLine("[$storeName]")
    storeItems.forEach { item ->
      val mark = if (item.isPurchased) "[✓]" else "[ ]"
      val unit = item.priceEgp?.let { String.format(Locale.US, "%.2f", it) } ?: item.priceDisplay
      appendLine("  $mark ${item.title} (x${item.quantity}) - $unit EGP")
    }
    appendLine()
  }
  appendLine("-----------------------------------")
  appendLine(
    if (isArabic) {
      "المتبقي: ${String.format(Locale.US, "%.2f", remainingCost)} ج.م | الإجمالي: ${String.format(Locale.US, "%.2f", totalCost)} ج.م"
    } else {
      "Remaining: ${String.format(Locale.US, "%.2f", remainingCost)} EGP | Total: ${String.format(Locale.US, "%.2f", totalCost)} EGP"
    }
  )
}
