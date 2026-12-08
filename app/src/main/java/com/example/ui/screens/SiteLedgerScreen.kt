package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategorySummary
import com.example.data.HisabEntry
import com.example.data.Site
import com.example.data.formatInr
import com.example.data.formatPaymentMode
import com.example.ui.components.EditEntryBottomSheet
import com.example.ui.components.EntryDetailBottomSheet
import com.example.ui.components.FilterPillChip
import com.example.ui.components.HeaderIconButton
import com.example.ui.components.PayBaakiBottomSheet
import com.example.ui.components.SiteChipPill
import com.example.ui.components.SiteKhataHeaderLogoBox
import com.example.ui.components.StatusBadge
import com.example.ui.components.ZoomableReceiptDialog
import com.example.ui.theme.EmeraldSaveBanner
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.NavyHeaderOn
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.decodeBase64ToBitmap
import com.example.viewmodel.CategoryFilter
import com.example.viewmodel.CategorySort
import com.example.viewmodel.LedgerTab
import com.example.viewmodel.SiteKhataUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteLedgerScreen(
  uiState: SiteKhataUiState,
  onSwitchSiteClick: () -> Unit,
  onAddEntryClick: (preselectedCategory: String?) -> Unit,
  onSelectTab: (LedgerTab) -> Unit,
  onSelectCategoryFilter: (CategoryFilter) -> Unit,
  onSelectCategorySort: (CategorySort) -> Unit,
  onRecordPayment: (
    site: Site,
    category: String,
    party: String,
    note: String,
    amount: Long,
    paymentMode: String,
    receiptBase64: String,
  ) -> Unit,
  onEditEntry: (
    existing: HisabEntry,
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    paymentMode: String,
    newReceiptBase64: String?,
    removeReceipt: Boolean,
  ) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onLoadReceipt: (entryId: String, inlineFallback: String, onResult: (String?) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeSite = uiState.activeSite
  var payingCategory by remember { mutableStateOf<CategorySummary?>(null) }
  var showFilterSheet by remember { mutableStateOf(false) }
  var selectedDetailEntry by remember { mutableStateOf<HisabEntry?>(null) }
  var entryToEdit by remember { mutableStateOf<HisabEntry?>(null) }
  var entryToDelete by remember { mutableStateOf<HisabEntry?>(null) }
  var viewingReceiptBase64 by remember { mutableStateOf<String?>(null) }
  var zoomableBitmap by remember { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(viewingReceiptBase64) {
    if (!viewingReceiptBase64.isNullOrBlank()) {
      zoomableBitmap = decodeBase64ToBitmap(viewingReceiptBase64)
      viewingReceiptBase64 = null
    }
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
  ) {
    Surface(
      color = NavyHeader,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          SiteKhataHeaderLogoBox(
            icon = Icons.Outlined.Construction,
            contentDescription = stringResource(R.string.cd_app_logo),
          )
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleMedium,
              color = NavyHeaderOn,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.app_tagline_ledger),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
              maxLines = 1,
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SiteChipPill(
            label = "Site: ${activeSite?.shortCode ?: "None"}",
            icon = Icons.Outlined.Apartment,
            onClick = onSwitchSiteClick,
            onDarkHeader = true,
            testTag = "ledger_site_chip",
          )
          HeaderIconButton(
            icon = Icons.Outlined.Tune,
            contentDescription = stringResource(R.string.cd_filter),
            onClick = { showFilterSheet = true },
            onDarkHeader = true,
            testTag = "ledger_filter_button",
          )
        }
      }
    }

    Box(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item(key = "ledger_hero") {
          SiteHeroSummaryCard(
            baaki = uiState.activeSiteBaaki,
            totalBill = uiState.activeSiteTotalBill,
            totalPaid = uiState.activeSiteTotalPaid,
            hasSite = activeSite != null,
            onAddEntryClick = { onAddEntryClick(null) },
          )
        }

        item(key = "segmented_tabs") {
          SegmentedLedgerTabs(
            selectedTab = uiState.ledgerTab,
            onSelectTab = onSelectTab,
          )
        }

        if (uiState.ledgerTab == LedgerTab.MATERIALS) {
          item(key = "material_filter_chips") {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterPillChip(
                label = "Baaki Hai (${uiState.activeSiteBaakiCategoryCount})",
                selected = uiState.categoryFilter == CategoryFilter.BAAKI_ONLY,
                onClick = { onSelectCategoryFilter(CategoryFilter.BAAKI_ONLY) },
                testTag = "chip_filter_baaki",
              )
              FilterPillChip(
                label = "All Categories (${uiState.activeSiteCategorySummaries.size})",
                selected = uiState.categoryFilter == CategoryFilter.ALL,
                onClick = { onSelectCategoryFilter(CategoryFilter.ALL) },
                testTag = "chip_filter_all",
              )
              FilterPillChip(
                label = "Paid",
                selected = uiState.categoryFilter == CategoryFilter.PAID_ONLY,
                onClick = { onSelectCategoryFilter(CategoryFilter.PAID_ONLY) },
                testTag = "chip_filter_paid",
              )
            }
          }

          val visibleCategories = uiState.filteredActiveSiteCategories
          if (visibleCategories.isEmpty()) {
            item(key = "empty_categories") {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text =
                      if (uiState.categoryFilter == CategoryFilter.BAAKI_ONLY) {
                        "Koi baaki pending nahi hai"
                      } else {
                        "Is filter mein koi category nahi"
                      },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Naya bill add karein ya All Categories dekhein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(
              items = visibleCategories,
              key = { "cat_${it.categoryName}" },
            ) { cat ->
              CategoryLedgerCard(
                category = cat,
                onPayBaakiClick = { payingCategory = cat },
                onQuickAddClick = { onAddEntryClick(cat.categoryName) },
              )
            }
          }
        } else {
          val siteEntries = uiState.activeSiteEntries
          if (siteEntries.isEmpty()) {
            item(key = "empty_entries") {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = stringResource(R.string.label_no_entries_yet),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Add Site Entry button se pehla bill likhein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(
              items = siteEntries,
              key = { "entry_${it.id}" },
            ) { entry ->
              DailyEntryCard(
                entry = entry,
                onOpenDetail = { selectedDetailEntry = entry },
                onEditClick = { entryToEdit = entry },
                onDeleteClick = { entryToDelete = entry },
                onViewReceipt = {
                  onLoadReceipt(entry.id, entry.receiptImageBase64) { base64 ->
                    if (!base64.isNullOrBlank()) {
                      viewingReceiptBase64 = base64
                    }
                  }
                },
              )
            }
          }
        }

        item(key = "ledger_bottom_spacer") { Spacer(Modifier.height(8.dp)) }
      }
    }
  }

  val detailEntry = selectedDetailEntry
  if (detailEntry != null) {
    EntryDetailBottomSheet(
      entry = detailEntry,
      onDismiss = { selectedDetailEntry = null },
      onEditClick = {
        selectedDetailEntry = null
        entryToEdit = detailEntry
      },
      onDeleteClick = {
        selectedDetailEntry = null
        entryToDelete = detailEntry
      },
      onLoadReceipt = onLoadReceipt,
      onOpenFullScreenPhoto = { bmp -> zoomableBitmap = bmp },
    )
  }

  val catForPayment = payingCategory
  if (catForPayment != null && activeSite != null) {
    PayBaakiBottomSheet(
      category = catForPayment,
      isSubmitting = uiState.isSubmitting,
      onDismiss = { payingCategory = null },
      onConfirmPayment = { amount, party, note, mode, receiptBase64 ->
        onRecordPayment(activeSite, catForPayment.categoryName, party, note, amount, mode, receiptBase64)
        payingCategory = null
      },
    )
  }

  val editingEntry = entryToEdit
  if (editingEntry != null) {
    EditEntryBottomSheet(
      entry = editingEntry,
      isSubmitting = uiState.isSubmitting,
      onDismiss = { entryToEdit = null },
      onSaveEdit = { cat, party, detail, billAmt, paidAmt, mode, newReceipt, removeReceipt ->
        onEditEntry(editingEntry, cat, party, detail, billAmt, paidAmt, mode, newReceipt, removeReceipt)
        entryToEdit = null
      },
    )
  }

  val activeZoomBmp = zoomableBitmap
  if (activeZoomBmp != null) {
    ZoomableReceiptDialog(
      bitmap = activeZoomBmp,
      onDismiss = { zoomableBitmap = null },
    )
  }

  if (showFilterSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showFilterSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Filter & Sort Ledger",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(onClick = { showFilterSheet = false }) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = stringResource(R.string.cd_close),
            )
          }
        }

        Text(
          text = "Filter Materials",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterPillChip(
            label = "Baaki Hai",
            selected = uiState.categoryFilter == CategoryFilter.BAAKI_ONLY,
            onClick = { onSelectCategoryFilter(CategoryFilter.BAAKI_ONLY) },
            testTag = "sheet_filter_baaki",
          )
          FilterPillChip(
            label = "All",
            selected = uiState.categoryFilter == CategoryFilter.ALL,
            onClick = { onSelectCategoryFilter(CategoryFilter.ALL) },
            testTag = "sheet_filter_all",
          )
          FilterPillChip(
            label = "Paid",
            selected = uiState.categoryFilter == CategoryFilter.PAID_ONLY,
            onClick = { onSelectCategoryFilter(CategoryFilter.PAID_ONLY) },
            testTag = "sheet_filter_paid",
          )
        }

        Text(
          text = "Sort Order",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterPillChip(
            label = "Default",
            selected = uiState.categorySort == CategorySort.DEFAULT,
            onClick = { onSelectCategorySort(CategorySort.DEFAULT) },
            testTag = "sheet_sort_default",
          )
          FilterPillChip(
            label = "Highest Baaki",
            selected = uiState.categorySort == CategorySort.HIGHEST_BAAKI,
            onClick = { onSelectCategorySort(CategorySort.HIGHEST_BAAKI) },
            testTag = "sheet_sort_baaki",
          )
          FilterPillChip(
            label = "Highest Bill",
            selected = uiState.categorySort == CategorySort.HIGHEST_BILL,
            onClick = { onSelectCategorySort(CategorySort.HIGHEST_BILL) },
            testTag = "sheet_sort_bill",
          )
        }
      }
    }
  }

  val pendingDelete = entryToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { entryToDelete = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = {
        Text(
          text = "Entry Delete Karein?",
          style = MaterialTheme.typography.headlineMedium,
        )
      },
      text = {
        val amt = if (pendingDelete.entryType == "BILL") pendingDelete.billAmount else pendingDelete.paidAmount
        Text(
          text = "${pendingDelete.category} (${pendingDelete.party}) - ${formatInr(amt)} ko hisab se hatayein?",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteEntry(pendingDelete.id)
            entryToDelete = null
          },
          modifier = Modifier.testTag("confirm_delete_entry_button"),
        ) {
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { entryToDelete = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun SiteHeroSummaryCard(
  baaki: Long,
  totalBill: Long,
  totalPaid: Long,
  hasSite: Boolean,
  onAddEntryClick: () -> Unit,
) {
  val ext = MaterialTheme.extendedColors
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 1.dp,
    modifier = Modifier.fillMaxWidth().testTag("site_ledger_hero_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.label_kitna_baaki_pending),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = formatInr(baaki),
            style = SiteKhataMonoStyles.displayMobile,
            color = NavyHeader,
          )
        }
        StatusBadge(
          text =
            if (baaki > 0L) stringResource(R.string.label_total_baaki)
            else stringResource(R.string.badge_paid),
          isPending = baaki > 0L,
        )
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.label_total_dena_tha),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = formatInr(totalBill),
            style = SiteKhataMonoStyles.monoMd,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        VerticalDivider(
          color = MaterialTheme.colorScheme.outlineVariant,
          modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.label_kitna_diya_paid),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = formatInr(totalPaid),
            style = SiteKhataMonoStyles.monoMd,
            color = ext.success,
          )
        }
      }

      Button(
        onClick = onAddEntryClick,
        enabled = hasSite,
        shape = RoundedCornerShape(10.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = EmeraldSaveBanner,
            contentColor = Color.White,
          ),
        modifier =
          Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ledger_add_site_entry_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_add_site_entry),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun SegmentedLedgerTabs(
  selectedTab: LedgerTab,
  onSelectTab: (LedgerTab) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      LedgerTabButton(
        label = stringResource(R.string.tab_materials),
        selected = selectedTab == LedgerTab.MATERIALS,
        onClick = { onSelectTab(LedgerTab.MATERIALS) },
        testTag = "tab_materials",
        modifier = Modifier.weight(1f),
      )
      LedgerTabButton(
        label = stringResource(R.string.tab_entries),
        selected = selectedTab == LedgerTab.ENTRIES,
        onClick = { onSelectTab(LedgerTab.ENTRIES) },
        testTag = "tab_entries",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun LedgerTabButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color =
      if (selected) NavyHeader
      else MaterialTheme.colorScheme.surfaceContainer,
    shadowElevation = if (selected) 1.dp else 0.dp,
    modifier = modifier.heightIn(min = 40.dp).testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color =
          if (selected) Color.White
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun CategoryLedgerCard(
  category: CategorySummary,
  onPayBaakiClick: () -> Unit,
  onQuickAddClick: () -> Unit,
) {
  if (category.totalBill == 0L && category.totalPaid == 0L) {
    Surface(
      onClick = onQuickAddClick,
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth().testTag("zero_category_${category.categoryName}"),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = category.categoryName,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
          text = formatInr(0L),
          style = SiteKhataMonoStyles.monoSm,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    return
  }

  val animatedProgress by
    animateFloatAsState(
      targetValue = (category.paidPercent / 100f).coerceIn(0f, 1f),
      label = "category_paid_progress",
    )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("category_card_${category.categoryName}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = category.categoryName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Bill ${formatInr(category.totalBill)} \u00B7 Diya ${formatInr(category.totalPaid)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(
          text =
            if (category.baaki > 0L) stringResource(R.string.badge_baaki_hai)
            else stringResource(R.string.badge_paid),
          isPending = category.baaki > 0L,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(8.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(animatedProgress)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                  if (category.baaki == 0L) MaterialTheme.extendedColors.success
                  else NavyHeader
                ),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${category.paidPercent}% paid",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Baaki ${formatInr(category.baaki)}",
            style = SiteKhataMonoStyles.monoMd,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      if (category.baaki > 0L) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          Button(
            onClick = onPayBaakiClick,
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = EmeraldSaveBanner,
                contentColor = Color.White,
              ),
            modifier =
              Modifier.heightIn(min = 40.dp).testTag("pay_baaki_button_${category.categoryName}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Payments,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_pay_baaki),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DailyEntryCard(
  entry: HisabEntry,
  onOpenDetail: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onViewReceipt: () -> Unit,
) {
  val ext = MaterialTheme.extendedColors
  val isPaymentOnly = entry.entryType == "PAYMENT"
  val baaki = entry.baakiAmount

  Surface(
    onClick = onOpenDetail,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("daily_entry_card_${entry.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = entry.category,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          val detailPart = if (entry.detail.isNotBlank()) " \u00B7 ${entry.detail}" else ""
          val modePart =
            if (isPaymentOnly || entry.paidAmount > 0L) " \u00B7 ${formatPaymentMode(entry.paymentMode)}"
            else ""
          Text(
            text = "Party: ${entry.party}$detailPart$modePart",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          StatusBadge(
            text =
              if (isPaymentOnly) "Diya"
              else if (baaki > 0L) stringResource(R.string.label_baaki)
              else stringResource(R.string.badge_paid),
            isPending = !isPaymentOnly && baaki > 0L,
            showIcon = false,
          )
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = "Edit Entry",
            tint = NavyHeader,
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onEditClick)
                .padding(6.dp)
                .testTag("edit_entry_${entry.id}"),
          )
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = stringResource(R.string.cd_delete_entry),
            tint = MaterialTheme.colorScheme.error,
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .clickable(onClick = onDeleteClick)
                .padding(6.dp)
                .testTag("delete_entry_${entry.id}"),
          )
        }
      }

      if (entry.hasAnyReceipt) {
        Surface(
          onClick = onViewReceipt,
          shape = RoundedCornerShape(8.dp),
          color = ext.successContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = ext.onSuccessContainer, modifier = Modifier.size(14.dp))
            Text(
              text = "Photo Zoom Dekhein",
              style = MaterialTheme.typography.labelSmall,
              color = ext.onSuccessContainer,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.label_bill_short),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatInr(entry.billAmount),
            style = SiteKhataMonoStyles.monoSm,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.label_diya_short),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatInr(entry.paidAmount),
            style = SiteKhataMonoStyles.monoSm,
            color = ext.success,
          )
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
          Text(
            text = stringResource(R.string.label_baaki),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatInr(baaki),
            style = SiteKhataMonoStyles.monoSm,
            color = if (baaki > 0L) ext.warning else ext.success,
          )
        }
      }
    }
  }
}