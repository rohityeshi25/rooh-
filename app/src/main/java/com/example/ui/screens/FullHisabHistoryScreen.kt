@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HisabEntry
import com.example.data.formatBaakiDisplay
import com.example.data.formatDateGroup
import com.example.data.formatInr
import com.example.data.formatPaymentMode
import com.example.data.formatTimeLabel
import com.example.ui.components.CashOnlineBreakdownStrip
import com.example.ui.components.EditEntryBottomSheet
import com.example.ui.components.EntryDetailBottomSheet
import com.example.ui.components.FilterPillChip
import com.example.ui.components.HeaderIconButton
import com.example.ui.components.PdfBuilderBottomSheet
import com.example.ui.components.SiteChipPill
import com.example.ui.components.SiteKhataHeaderLogoBox
import com.example.ui.components.ZoomableReceiptDialog
import com.example.ui.components.siteKhataTextFieldColors
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.PdfProjectMeta
import com.example.util.decodeBase64ToBitmap
import com.example.util.exportAndShareCsv
import com.example.util.generateAndShareHisabPdf
import com.example.util.shareWhatsAppPaymentSlip
import com.example.viewmodel.SiteKhataUiState
import kotlinx.coroutines.launch

@Composable
fun FullHisabHistoryScreen(
  uiState: SiteKhataUiState,
  onSwitchSiteFilterClick: () -> Unit,
  onSelectSubSiteFilter: (String?) -> Unit,
  onSelectPartyFilter: (String?) -> Unit,
  onSelectModeFilter: (String) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSavePdfMeta: (siteId: String?, subSiteId: String?, meta: PdfProjectMeta) -> Unit,
  onEditEntry: (
    existing: HisabEntry,
    category: String,
    party: String,
    detail: String,
    quantity: Double?,
    unit: String,
    note: String,
    paidAmount: Long,
    paymentMode: String,
    newReceiptBase64: String?,
    removeReceipt: Boolean,
  ) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onLoadReceipt: (entryId: String, inlineFallback: String, onResult: (String?) -> Unit) -> Unit,
  onNotifyUser: (message: String, isSuccess: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val list = uiState.historyFilteredEntries

  val grouped = remember(list) {
    val map = LinkedHashMap<String, MutableList<HisabEntry>>()
    list.forEach { e -> map.getOrPut(formatDateGroup(e.entryTimeMillis)) { mutableListOf() }.add(e) }
    map.entries.map { it.key to it.value.toList() }
  }

  var showPdfBuilder by remember { mutableStateOf(false) }
  var isExporting by remember { mutableStateOf(false) }
  var partyMenuExpanded by remember { mutableStateOf(false) }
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

  val siteChipLabel = uiState.historyActiveSite?.shortCode ?: "All Sites"

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
          SiteKhataHeaderLogoBox(Icons.Outlined.History, "History")
          Column {
            Text("History & PDF", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
            Text("${list.size} entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          HeaderIconButton(Icons.Outlined.Description, "Excel CSV", {
            scope.launch {
              isExporting = true
              val res = exportAndShareCsv(context, list, uiState.historyPartyFilter ?: uiState.historyActiveSite?.name ?: "All")
              isExporting = false
              res.onFailure { onNotifyUser(it.message ?: "CSV export failed", false) }
            }
          }, "history_csv_button", onDarkHeader = true)
          HeaderIconButton(Icons.Outlined.PictureAsPdf, "Custom PDF", { showPdfBuilder = true }, "history_pdf_button", onDarkHeader = true)
          SiteChipPill(siteChipLabel, Icons.Outlined.Apartment, onSwitchSiteFilterClick, "history_site_chip", onDarkHeader = true)
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "history_search") {
          OutlinedTextField(
            value = uiState.historySearchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(stringResource(R.string.history_search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
              if (uiState.historySearchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) { Icon(Icons.Outlined.Close, contentDescription = "Clear") }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = siteKhataTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        // Party / Mistri Dropdown Filter
        item(key = "history_party_picker") {
          ExposedDropdownMenuBox(expanded = partyMenuExpanded, onExpandedChange = { partyMenuExpanded = it }) {
            OutlinedTextField(
              value = uiState.historyPartyFilter ?: "All Parties / Mistri",
              onValueChange = {},
              readOnly = true,
              label = { Text("Party / Mistri Filter") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyMenuExpanded) },
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = partyMenuExpanded, onDismissRequest = { partyMenuExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
              DropdownMenuItem(text = { Text("All Parties / Mistri") }, onClick = { onSelectPartyFilter(null); partyMenuExpanded = false })
              uiState.allParties.forEach { p ->
                DropdownMenuItem(text = { Text(p) }, onClick = { onSelectPartyFilter(p); partyMenuExpanded = false })
              }
            }
          }
        }

        if (uiState.historyAvailableSubSites.isNotEmpty()) {
          item(key = "history_sub_chips") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterPillChip("All Sub-Sites", uiState.historySubSiteId == null, { onSelectSubSiteFilter(null) }, "hsub_all")
              uiState.historyAvailableSubSites.forEach { ss ->
                FilterPillChip(ss.name, uiState.historySubSiteId == ss.id, { onSelectSubSiteFilter(ss.id) }, "hsub_${ss.id}")
              }
            }
          }
        }

        item(key = "history_mode_chips") {
          Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ALL" to "All Modes", "CASH" to "Cash", "UPI" to "UPI", "BANK" to "Bank", "CHEQUE" to "Cheque").forEach { (code, lbl) ->
              FilterPillChip(lbl, uiState.historyModeFilter == code, { onSelectModeFilter(code) }, "hmode_$code")
            }
          }
        }

        item(key = "history_stats") {
          ThreeStatHistoryStrip(
            totalEkun = uiState.historyTotalEkun,
            totalPaid = uiState.historyTotalPaid,
            totalBaaki = uiState.historyTotalBaaki,
          )
        }

        item(key = "history_cash_online") {
          CashOnlineBreakdownStrip(uiState.historyCashPaid, uiState.historyOnlinePaid, list.size)
        }

        if (grouped.isEmpty()) {
          item(key = "empty_hist") {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
              Text("Is filter mein koi entry nahi mili.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(22.dp))
            }
          }
        } else {
          grouped.forEach { (dateGroup, itemsInGroup) ->
            item(key = "gh_$dateGroup") {
              Text(dateGroup.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            items(itemsInGroup, key = { "he_${it.id}" }) { entry ->
              HistoryEntryCard(
                entry = entry,
                onOpenDetail = { selectedDetailEntry = entry },
                onWhatsAppClick = {
                  val sub = uiState.subSites.firstOrNull { it.id == entry.subSiteId }
                  shareWhatsAppPaymentSlip(context, entry, uiState.firmName, sub, uiState.entries)
                },
                onEditClick = { entryToEdit = entry },
                onViewReceipt = {
                  onLoadReceipt(entry.id, entry.receiptImageBase64) { b64 -> if (!b64.isNullOrBlank()) viewingReceiptBase64 = b64 }
                },
              )
            }
          }
        }
        item(key = "hist_bot_sp") { Spacer(Modifier.height(8.dp)) }
      }
    }
  }

  selectedDetailEntry?.let { detail ->
    EntryDetailBottomSheet(
      entry = detail,
      onDismiss = { selectedDetailEntry = null },
      onWhatsAppClick = {
        val sub = uiState.subSites.firstOrNull { it.id == detail.subSiteId }
        shareWhatsAppPaymentSlip(context, detail, uiState.firmName, sub, uiState.entries)
      },
      onEditClick = { selectedDetailEntry = null; entryToEdit = detail },
      onDeleteClick = { selectedDetailEntry = null; entryToDelete = detail },
      onLoadReceipt = onLoadReceipt,
      onOpenFullScreenPhoto = { zoomableBitmap = it },
    )
  }

  entryToEdit?.let { editing ->
    EditEntryBottomSheet(
      entry = editing,
      allParties = uiState.allParties,
      isSubmitting = uiState.isSubmitting,
      onDismiss = { entryToEdit = null },
      onSaveEdit = { cat, party, detail, qty, unit, note, paidAmt, mode, newPic, rmPic ->
        onEditEntry(editing, cat, party, detail, qty, unit, note, paidAmt, mode, newPic, rmPic)
        entryToEdit = null
      },
    )
  }

  entryToDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { entryToDelete = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Entry Delete Karein?") },
      text = { Text("${pending.category} (${pending.party}) - ${formatInr(pending.paidAmount)} ko Recycle Bin mein bhejein?") },
      confirmButton = { TextButton(onClick = { onDeleteEntry(pending.id); entryToDelete = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
      dismissButton = { TextButton(onClick = { entryToDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
    )
  }

  zoomableBitmap?.let { ZoomableReceiptDialog(it) { zoomableBitmap = null } }

  if (showPdfBuilder) {
    PdfBuilderBottomSheet(
      sites = uiState.sites,
      allSubSites = uiState.subSites,
      allEntries = uiState.entries,
      allParties = uiState.allParties,
      allUsedCategories = uiState.allUsedCategories,
      firmName = uiState.firmName,
      initialSiteId = uiState.historySiteId,
      initialSubSiteId = uiState.historySubSiteId,
      initialParty = uiState.historyPartyFilter,
      isBusy = isExporting,
      onDismiss = { showPdfBuilder = false },
      onExportCsv = { targetList, tag ->
        scope.launch {
          isExporting = true
          val res = exportAndShareCsv(context, targetList, tag)
          isExporting = false
          res.onFailure { onNotifyUser(it.message ?: "CSV export failed", false) }
        }
      },
      onGeneratePdf = { cfg, targetList, saveSiteId, saveSubSiteId ->
        onSavePdfMeta(saveSiteId, saveSubSiteId, cfg.meta)
        scope.launch {
          isExporting = true
          val res = generateAndShareHisabPdf(context, cfg, targetList, uiState.firmName)
          isExporting = false
          showPdfBuilder = false
          res.onFailure { onNotifyUser(it.message ?: "PDF banane mein dikkat aayi", false) }
        }
      },
    )
  }
}

@Composable
private fun ThreeStatHistoryStrip(totalEkun: Long, totalPaid: Long, totalBaaki: Long?) {
  val ext = MaterialTheme.extendedColors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(12.dp)) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Total Ekun", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(if (totalEkun > 0L) formatInr(totalEkun) else "-", style = SiteKhataMonoStyles.monoMd, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text("Filtered Diya", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(formatInr(totalPaid), style = SiteKhataMonoStyles.monoMd, color = ext.cashOut, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text("Baaki", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(formatBaakiDisplay(totalBaaki), style = SiteKhataMonoStyles.monoMd, color = if (totalBaaki != null && totalBaaki < 0L) MaterialTheme.colorScheme.error else ext.warning, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun HistoryEntryCard(
  entry: HisabEntry,
  onOpenDetail: () -> Unit,
  onWhatsAppClick: () -> Unit,
  onEditClick: () -> Unit,
  onViewReceipt: () -> Unit,
) {
  val ext = MaterialTheme.extendedColors
  Surface(
    onClick = onOpenDetail,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
      Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
        Text(entry.category, style = MaterialTheme.typography.titleMedium)
        Text("${entry.party}${if (entry.detail.isNotBlank()) " \u00B7 ${entry.detail}" else ""}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("${entry.siteName} \u00B7 ${entry.subSiteName ?: "Main"} \u00B7 ${formatPaymentMode(entry.paymentMode)} \u00B7 ${formatTimeLabel(entry.entryTimeMillis)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (entry.hasAnyReceipt) {
          Spacer(Modifier.height(6.dp))
          Surface(onClick = onViewReceipt, shape = RoundedCornerShape(8.dp), color = ext.successContainer) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Image, contentDescription = null, tint = ext.onSuccessContainer, modifier = Modifier.size(14.dp))
              Text("Photo", style = MaterialTheme.typography.labelSmall, color = ext.onSuccessContainer)
            }
          }
        }
      }
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(formatInr(entry.paidAmount), style = SiteKhataMonoStyles.monoMd, color = ext.cashOut)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Outlined.Share, contentDescription = "WA Slip", tint = ext.success, modifier = Modifier.size(28.dp).clip(CircleShape).background(ext.successContainer).clickable(onClick = onWhatsAppClick).padding(5.dp))
          Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClick = onEditClick).padding(5.dp))
        }
      }
    }
  }
}