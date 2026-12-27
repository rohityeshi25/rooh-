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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategorySummary
import com.example.data.HisabEntry
import com.example.data.SubSite
import com.example.data.calcTollAmount
import com.example.data.formatBaakiDisplay
import com.example.data.formatInr
import com.example.data.formatPaymentMode
import com.example.data.formatQtyNum
import com.example.data.formatShortDate
import com.example.ui.components.CashOnlineBreakdownStrip
import com.example.ui.components.EditEntryBottomSheet
import com.example.ui.components.EntryDetailBottomSheet
import com.example.ui.components.FilterPillChip
import com.example.ui.components.HeaderIconButton
import com.example.ui.components.PdfBuilderBottomSheet
import com.example.ui.components.SiteChipPill
import com.example.ui.components.SiteKhataHeaderLogoBox
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubSiteEditorBottomSheet
import com.example.ui.components.ZoomableReceiptDialog
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.PdfProjectMeta
import com.example.util.decodeBase64ToBitmap
import com.example.util.exportAndShareCsv
import com.example.util.generateAndShareHisabPdf
import com.example.util.shareWhatsAppPaymentSlip
import com.example.viewmodel.LedgerTab
import com.example.viewmodel.SiteKhataUiState
import kotlinx.coroutines.launch

@Composable
fun SiteLedgerScreen(
  uiState: SiteKhataUiState,
  onSwitchSiteClick: () -> Unit,
  onSelectSubSite: (String?) -> Unit,
  onSaveSubSite: (
    parentSiteId: String,
    existingId: String?,
    name: String,
    ekunAmount: Long,
    estimatedCost: String,
    gaavSite: String,
    yojanaLevel: String,
    yojanaName: String,
    workName: String,
    workDetail: String,
    tollPercent: Double,
    mistriName: String,
    workMode: String,
  ) -> Unit,
  onSavePdfMeta: (siteId: String?, subSiteId: String?, meta: PdfProjectMeta) -> Unit,
  onDeleteSite: (String) -> Unit,
  onDeleteSubSite: (String) -> Unit,
  onAddEntryClick: (preselectedCategory: String?) -> Unit,
  onSelectTab: (LedgerTab) -> Unit,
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
  val activeSite = uiState.activeSite
  val activeSub = uiState.activeSubSite

  var selectedDetailEntry by remember { mutableStateOf<HisabEntry?>(null) }
  var entryToEdit by remember { mutableStateOf<HisabEntry?>(null) }
  var entryToDelete by remember { mutableStateOf<HisabEntry?>(null) }
  var viewingReceiptBase64 by remember { mutableStateOf<String?>(null) }
  var zoomableBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var subSiteEditorTarget by remember { mutableStateOf<Pair<Boolean, SubSite?>>(false to null) }
  var showDeleteSiteDialog by remember { mutableStateOf(false) }
  var subSiteToDelete by remember { mutableStateOf<SubSite?>(null) }
  var showPdfBuilder by remember { mutableStateOf(false) }
  var isExporting by remember { mutableStateOf(false) }

  LaunchedEffect(viewingReceiptBase64) {
    if (!viewingReceiptBase64.isNullOrBlank()) {
      zoomableBitmap = decodeBase64ToBitmap(viewingReceiptBase64)
      viewingReceiptBase64 = null
    }
  }

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
          SiteKhataHeaderLogoBox(Icons.Outlined.Construction, stringResource(R.string.cd_app_logo))
          Column {
            Text(activeSite?.name ?: "Site Ledger", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(uiState.firmName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f), maxLines = 1)
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SiteChipPill(activeSite?.shortCode ?: "Site", Icons.Outlined.Apartment, onSwitchSiteClick, "ledger_site_chip", onDarkHeader = true)
          HeaderIconButton(Icons.Outlined.PictureAsPdf, "PDF Report", { showPdfBuilder = true }, "ledger_pdf_button", onDarkHeader = true)
          if (activeSite != null) {
            HeaderIconButton(Icons.Outlined.DeleteOutline, "Delete Site", { showDeleteSiteDialog = true }, "delete_site_button", onDarkHeader = true)
          }
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Sub-Site chips + Edit/Delete
        item(key = "sub_site_filters") {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterPillChip("All", uiState.selectedSubSiteId == null, { onSelectSubSite(null) }, "sub_site_all")
            uiState.activeSiteSubSites.forEach { ss ->
              FilterPillChip(ss.name, uiState.selectedSubSiteId == ss.id, { onSelectSubSite(ss.id) }, "sub_site_${ss.id}")
            }
            FilterPillChip("+ Sub-Site", false, { subSiteEditorTarget = true to null }, "add_sub_site")
            if (activeSub != null) {
              IconButton(onClick = { subSiteEditorTarget = true to activeSub }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit Sub-Site", tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(onClick = { subSiteToDelete = activeSub }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Sub-Site", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }

        // Marathi Project Details + Budget Alert Card when Sub-Site is selected
        if (activeSub != null && activeSite != null) {
          item(key = "subsite_project_card") {
            SubSiteProjectCard(
              siteName = activeSite.name,
              subSite = activeSub,
              totalPaid = uiState.activeSiteTotalPaid,
            )
          }
        }

        // 3-Stat Hero Card (WITHOUT top Add button — Add button is placed below the entries list!)
        item(key = "ledger_hero") {
          SiteHeroSummaryCard(
            baaki = uiState.activeSiteBaaki,
            totalEkun = uiState.activeSiteTotalEkun,
            totalPaid = uiState.activeSiteTotalPaid,
            ekunLabel = if (activeSub != null) "Total Ekun (${activeSub.name})" else "Total Ekun (All Sub-Sites)",
          )
        }

        item(key = "ledger_mode_strip") {
          CashOnlineBreakdownStrip(uiState.activeSiteCashPaid, uiState.activeSiteOnlinePaid, uiState.activeSiteEntries.size)
        }

        item(key = "segmented_tabs") {
          SegmentedLedgerTabs(
            selectedTab = uiState.ledgerTab,
            entriesCount = uiState.activeSiteEntries.size,
            catsCount = uiState.activeSiteCategorySummaries.size,
            onSelectTab = onSelectTab,
          )
        }

        if (uiState.ledgerTab == LedgerTab.MATERIALS) {
          val cats = uiState.activeSiteCategorySummaries
          if (cats.isEmpty()) {
            item(key = "empty_cats") {
              Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Text("Koi material / category entry nahi hai.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp), textAlign = TextAlign.Center)
              }
            }
          } else {
            items(cats, key = { "cat_${it.categoryName}" }) { cat ->
              CategorySpendCard(category = cat, onQuickAdd = { onAddEntryClick(cat.categoryName) })
            }
          }
        } else {
          val siteEntries = uiState.activeSiteEntries
          val runningMap = uiState.activeSiteRunningBaakiByEntryId
          if (siteEntries.isEmpty()) {
            item(key = "empty_entries") {
              Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Text("Abhi koi entry nahi hai. Niche button se nayi entry likhein.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp), textAlign = TextAlign.Center)
              }
            }
          } else {
            items(siteEntries, key = { "entry_${it.id}" }) { entry ->
              DailyEntryCard(
                entry = entry,
                runningBaaki = runningMap[entry.id],
                showSubSiteBadge = uiState.selectedSubSiteId == null,
                onOpenDetail = { selectedDetailEntry = entry },
                onWhatsAppClick = {
                  val sub = uiState.subSites.firstOrNull { it.id == entry.subSiteId }
                  shareWhatsAppPaymentSlip(context, entry, uiState.firmName, sub, uiState.entries)
                },
                onEditClick = { entryToEdit = entry },
                onDeleteClick = { entryToDelete = entry },
                onViewReceipt = {
                  onLoadReceipt(entry.id, entry.receiptImageBase64) { b64 -> if (!b64.isNullOrBlank()) viewingReceiptBase64 = b64 }
                },
              )
            }
          }
        }

        // + ADD SITE ENTRY BUTTON RIGHT BELOW THE LIST (CLIENT REQUIREMENT)
        item(key = "bottom_add_entry_cta") {
          Button(
            onClick = { onAddEntryClick(null) },
            enabled = activeSite != null,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.extendedColors.success, contentColor = MaterialTheme.extendedColors.onSuccess),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("ledger_add_site_entry_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_add_site_entry), style = MaterialTheme.typography.labelLarge)
          }
        }

        item(key = "ledger_bottom_spacer") { Spacer(Modifier.height(8.dp)) }
      }
    }
  }

  // Sheets & Dialogs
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

  zoomableBitmap?.let { ZoomableReceiptDialog(it) { zoomableBitmap = null } }

  if (subSiteEditorTarget.first && activeSite != null) {
    val existingSub = subSiteEditorTarget.second
    SubSiteEditorBottomSheet(
      existing = existingSub,
      allParties = uiState.allParties,
      isSubmitting = uiState.isSubmitting,
      onDismiss = { subSiteEditorTarget = false to null },
      onSave = { name, ekun, est, gaav, lvl, yoj, work, det, toll, mistri, mode ->
        onSaveSubSite(activeSite.id, existingSub?.id, name, ekun, est, gaav, lvl, yoj, work, det, toll, mistri, mode)
        subSiteEditorTarget = false to null
      },
    )
  }

  if (showPdfBuilder) {
    PdfBuilderBottomSheet(
      sites = uiState.sites,
      allSubSites = uiState.subSites,
      allEntries = uiState.entries,
      allParties = uiState.allParties,
      allUsedCategories = uiState.allUsedCategories,
      firmName = uiState.firmName,
      initialSiteId = activeSite?.id,
      initialSubSiteId = activeSub?.id,
      initialParty = null,
      isBusy = isExporting,
      onDismiss = { showPdfBuilder = false },
      onExportCsv = { list, tag ->
        scope.launch {
          isExporting = true
          val res = exportAndShareCsv(context, list, tag)
          isExporting = false
          res.onFailure { onNotifyUser(it.message ?: "CSV export failed", false) }
        }
      },
      onGeneratePdf = { cfg, list, saveSiteId, saveSubSiteId ->
        onSavePdfMeta(saveSiteId, saveSubSiteId, cfg.meta)
        scope.launch {
          isExporting = true
          val res = generateAndShareHisabPdf(context, cfg, list, uiState.firmName)
          isExporting = false
          showPdfBuilder = false
          res.onFailure { onNotifyUser(it.message ?: "PDF banane mein dikkat aayi", false) }
        }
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

  if (showDeleteSiteDialog && activeSite != null) {
    AlertDialog(
      onDismissRequest = { showDeleteSiteDialog = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Site Delete Karein?") },
      text = { Text("\"${activeSite.name}\" ko Recycle Bin mein bhejein?") },
      confirmButton = { TextButton(onClick = { onDeleteSite(activeSite.id); showDeleteSiteDialog = false }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
      dismissButton = { TextButton(onClick = { showDeleteSiteDialog = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
  }

  subSiteToDelete?.let { delSub ->
    AlertDialog(
      onDismissRequest = { subSiteToDelete = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Sub-Site Delete Karein?") },
      text = { Text("\"${delSub.name}\" ko Recycle Bin mein bhejein?") },
      confirmButton = { TextButton(onClick = { onDeleteSubSite(delSub.id); onSelectSubSite(null); subSiteToDelete = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
      dismissButton = { TextButton(onClick = { subSiteToDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
    )
  }
}

@Composable
private fun SubSiteProjectCard(siteName: String, subSite: SubSite, totalPaid: Long) {
  val ext = MaterialTheme.extendedColors
  val ekun = subSite.ekunAmount
  val pct = if (ekun > 0L) ((totalPaid.toDouble() / ekun.toDouble()) * 100.0).toInt() else 0
  val tollAmt = calcTollAmount(ekun, subSite.tollPercent)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("$siteName — ${subSite.name}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        when {
          ekun <= 0L -> StatusBadge("No Budget", isPending = false, showIcon = false)
          pct > 100 -> StatusBadge("Over +${formatInr(totalPaid - ekun)}", isPending = true, isError = true, showIcon = false)
          pct >= 80 -> StatusBadge("$pct% Used", isPending = true, showIcon = false)
          else -> StatusBadge("$pct% Paid", isPending = false, showIcon = false)
        }
      }
      val details = buildList {
        if (subSite.estimatedCost.isNotBlank()) add("Estimated: ${subSite.estimatedCost}")
        if (subSite.yojanaLevel.isNotBlank()) add("स्तर: ${subSite.yojanaLevel}")
        if (subSite.yojanaName.isNotBlank()) add("योजना: ${subSite.yojanaName}")
        if (subSite.workName.isNotBlank()) add("काम: ${subSite.workName}")
        if (subSite.workDetail.isNotBlank()) add("टक्केवारी: ${subSite.workDetail}")
        if (subSite.tollPercent > 0.0) add("Toll: ${formatQtyNum(subSite.tollPercent)}%${if (tollAmt > 0L) " (${formatInr(tollAmt)})" else ""}")
        if (subSite.mistriName.isNotBlank()) add("मिस्त्री: ${subSite.mistriName}")
        if (subSite.workMode.isNotBlank()) add(subSite.workMode)
      }
      if (details.isNotEmpty()) {
        Text(details.joinToString("  \u00B7  "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (ekun > 0L) {
        val barColor = when {
          pct > 100 -> MaterialTheme.colorScheme.error
          pct >= 80 -> ext.warning
          else -> ext.success
        }
        Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)) {
          Box(modifier = Modifier.fillMaxWidth((pct / 100f).coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(barColor))
        }
      }
    }
  }
}

@Composable
private fun SiteHeroSummaryCard(baaki: Long?, totalEkun: Long, totalPaid: Long, ekunLabel: String) {
  val ext = MaterialTheme.extendedColors
  val baakiCol = when {
    baaki == null -> MaterialTheme.colorScheme.onSurfaceVariant
    baaki < 0L -> MaterialTheme.colorScheme.error
    baaki > 0L -> ext.warning
    else -> ext.success
  }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Column {
        Text("Kitna Baaki (Pending)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatBaakiDisplay(baaki), style = SiteKhataMonoStyles.displayMobile, color = baakiCol)
      }
      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(ekunLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(if (totalEkun > 0L) formatInr(totalEkun) else "-", style = SiteKhataMonoStyles.monoMd)
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("Kitna Diya (Paid)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(formatInr(totalPaid), style = SiteKhataMonoStyles.monoMd, color = ext.cashOut)
        }
      }
    }
  }
}

@Composable
private fun SegmentedLedgerTabs(selectedTab: LedgerTab, entriesCount: Int, catsCount: Int, onSelectTab: (LedgerTab) -> Unit) {
  Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      TabPill("Daily Entries ($entriesCount)", selectedTab == LedgerTab.ENTRIES, { onSelectTab(LedgerTab.ENTRIES) }, Modifier.weight(1f))
      TabPill("Materials ($catsCount)", selectedTab == LedgerTab.MATERIALS, { onSelectTab(LedgerTab.MATERIALS) }, Modifier.weight(1f))
    }
  }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
    modifier = modifier.heightIn(min = 38.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
      Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun CategorySpendCard(category: CategorySummary, onQuickAdd: () -> Unit) {
  Surface(
    onClick = onQuickAdd,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(category.categoryName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(formatInr(category.totalPaid), style = SiteKhataMonoStyles.monoMd, color = MaterialTheme.extendedColors.cashOut)
      }
      if (category.qtyText.isNotBlank()) {
        StatusBadge(text = "Total: ${category.qtyText}", isPending = false, showIcon = false)
      }
      Text("${category.entryCount} entries \u00B7 Cash ${formatInr(category.cashPaid)} \u00B7 Online ${formatInr(category.onlinePaid)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(modifier = Modifier.fillMaxWidth((category.sharePercent / 100f).coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(MaterialTheme.extendedColors.success))
      }
      Text("${category.sharePercent}% of total spend", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun DailyEntryCard(
  entry: HisabEntry,
  runningBaaki: Long?,
  showSubSiteBadge: Boolean,
  onOpenDetail: () -> Unit,
  onWhatsAppClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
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
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(entry.category, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "${entry.party}${if (entry.detail.isNotBlank()) " \u00B7 ${entry.detail}" else ""}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(formatShortDate(entry.entryTimeMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("\u00B7 ${formatPaymentMode(entry.paymentMode)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (showSubSiteBadge) {
              Text(
                text = entry.subSiteName ?: "Main",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(formatInr(entry.paidAmount), style = SiteKhataMonoStyles.monoMd, color = ext.cashOut)
          if (runningBaaki != null) {
            Text(
              text = "Baaki ${formatBaakiDisplay(runningBaaki)}",
              style = MaterialTheme.typography.labelSmall,
              color = if (runningBaaki < 0L) MaterialTheme.colorScheme.error else if (runningBaaki > 0L) ext.warning else ext.success,
            )
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        if (entry.hasAnyReceipt) {
          Surface(onClick = onViewReceipt, shape = RoundedCornerShape(8.dp), color = ext.successContainer) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Image, contentDescription = null, tint = ext.onSuccessContainer, modifier = Modifier.size(14.dp))
              Text("Photo", style = MaterialTheme.typography.labelSmall, color = ext.onSuccessContainer)
            }
          }
        } else {
          Spacer(Modifier.width(1.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Surface(onClick = onWhatsAppClick, shape = RoundedCornerShape(8.dp), color = ext.successContainer) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Outlined.Share, contentDescription = "WhatsApp Slip", tint = ext.onSuccessContainer, modifier = Modifier.size(14.dp))
              Text("WA", style = MaterialTheme.typography.labelSmall, color = ext.onSuccessContainer)
            }
          }
          Icon(
            Icons.Outlined.Edit,
            contentDescription = "Edit",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClick = onEditClick).padding(6.dp),
          )
          Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = "Delete",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onDeleteClick).padding(6.dp),
          )
        }
      }
    }
  }
}