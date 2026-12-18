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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDateRangePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.HisabEntry
import com.example.data.PassbookEvent
import com.example.data.formatInr
import com.example.data.formatPaymentMode
import com.example.ui.components.EditEntryBottomSheet
import com.example.ui.components.EntryDetailBottomSheet
import com.example.ui.components.FilterPillChip
import com.example.ui.components.SiteChipPill
import com.example.ui.components.SiteKhataHeaderLogoBox
import com.example.ui.components.ZoomableReceiptDialog
import com.example.ui.components.siteKhataTextFieldColors
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.decodeBase64ToBitmap
import com.example.util.generateAndShareHisabPdf
import com.example.util.utcPickerMillisToLocalDayRange
import com.example.viewmodel.HistoryTypeFilter
import com.example.viewmodel.SiteKhataUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullHisabHistoryScreen(
  uiState: SiteKhataUiState,
  onSwitchSiteFilterClick: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSelectTypeFilter: (HistoryTypeFilter) -> Unit,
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
  onNotifyUser: (message: String, isSuccess: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val filteredEvents = uiState.filteredPassbookEvents
  val entryById = remember(uiState.entries) { uiState.entries.associateBy { it.id } }

  val groupedEvents = remember(filteredEvents) {
    val map = LinkedHashMap<String, MutableList<PassbookEvent>>()
    filteredEvents.forEach { ev ->
      map.getOrPut(ev.dateGroup) { mutableListOf() }.add(ev)
    }
    map.entries.map { it.key to it.value.toList() }
  }

  var showPdfDialog by remember { mutableStateOf(false) }
  var showCustomDatePicker by remember { mutableStateOf(false) }
  var isGeneratingPdf by remember { mutableStateOf(false) }
  var selectedDetailEntry by remember { mutableStateOf<HisabEntry?>(null) }
  var entryToEdit by remember { mutableStateOf<HisabEntry?>(null) }
  var entryToDelete by remember { mutableStateOf<HisabEntry?>(null) }
  var viewingReceiptBase64 by remember { mutableStateOf<String?>(null) }
  var zoomableBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isLoadingReceipt by remember { mutableStateOf(false) }

  LaunchedEffect(viewingReceiptBase64) {
    if (!viewingReceiptBase64.isNullOrBlank()) {
      zoomableBitmap = decodeBase64ToBitmap(viewingReceiptBase64)
      viewingReceiptBase64 = null
    }
  }

  val siteChipLabel =
    uiState.historyActiveSite?.let {
      val subSite = uiState.historySubSiteName?.let { name -> " · $name" }.orEmpty()
      "Site: ${it.shortCode}$subSite"
    } ?: "All Sites"
  val siteReportName =
    (uiState.historyActiveSite?.name ?: "All Sites (Sabhi Sites)") +
      (uiState.historySubSiteName?.let { " / $it" } ?: "")

  fun triggerPdfExport(periodLabel: String, targetEntries: List<HisabEntry>) {
    if (isGeneratingPdf) return
    if (targetEntries.isEmpty()) {
      onNotifyUser("Is period/site mein koi entry nahi mili.", false)
      return
    }
    scope.launch {
      isGeneratingPdf = true
      val res =
        generateAndShareHisabPdf(
          context = context,
          siteTitle = siteReportName,
          periodLabel = periodLabel,
          entries = targetEntries,
        )
      isGeneratingPdf = false
      res.onFailure { err ->
        onNotifyUser(err.message ?: "PDF banane mein dikkat aayi.", false)
      }
    }
  }

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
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
            icon = Icons.Outlined.History,
            contentDescription = stringResource(R.string.history_title),
          )
          Column {
            Text(
              text = stringResource(R.string.history_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.history_subtitle),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
              maxLines = 1,
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { showPdfDialog = true },
            enabled = !isGeneratingPdf,
            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.extendedColors.success,
                contentColor = MaterialTheme.extendedColors.onSuccess,
              ),
          ) {
            if (isGeneratingPdf) {
              CircularProgressIndicator(modifier = Modifier.size(14.dp), color = MaterialTheme.extendedColors.onSuccess, strokeWidth = 2.dp)
            } else {
              Icon(
                imageVector = Icons.Outlined.PictureAsPdf,
                contentDescription = "PDF Report",
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(Modifier.width(4.dp))
            Text("PDF", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
          }

          SiteChipPill(
            label = siteChipLabel,
            icon = Icons.Outlined.Apartment,
            onClick = onSwitchSiteFilterClick,
            onDarkHeader = true,
            testTag = "history_site_chip",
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
        item(key = "history_search") {
          OutlinedTextField(
            value = uiState.historySearchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(stringResource(R.string.history_search_hint)) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            trailingIcon = {
              if (uiState.historySearchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close),
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = siteKhataTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
          )
        }

        item(key = "passbook_stats") {
          ThreeStatPassbookStrip(
            totalBill = uiState.historyTotalBill,
            totalPaid = uiState.historyTotalPaid,
            totalBaaki = uiState.historyTotalBaaki,
          )
        }

        item(key = "history_filter_chips") {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterPillChip(
              label = "Sabhi (${uiState.allPassbookEvents.size})",
              selected = uiState.historyTypeFilter == HistoryTypeFilter.ALL,
              onClick = { onSelectTypeFilter(HistoryTypeFilter.ALL) },
              testTag = "history_chip_all",
            )
            FilterPillChip(
              label = stringResource(R.string.filter_bills),
              selected = uiState.historyTypeFilter == HistoryTypeFilter.BILL,
              onClick = { onSelectTypeFilter(HistoryTypeFilter.BILL) },
              testTag = "history_chip_bills",
            )
            FilterPillChip(
              label = stringResource(R.string.filter_payments),
              selected = uiState.historyTypeFilter == HistoryTypeFilter.PAYMENT,
              onClick = { onSelectTypeFilter(HistoryTypeFilter.PAYMENT) },
              testTag = "history_chip_payments",
            )
          }
        }

        if (groupedEvents.isEmpty()) {
          item(key = "empty_history") {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.SearchOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(28.dp),
                )
                Text(
                  text = stringResource(R.string.empty_history_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.empty_history_subtitle),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          groupedEvents.forEach { (dateGroup, eventsInGroup) ->
            item(key = "group_header_$dateGroup") {
              Text(
                text = dateGroup.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
            items(
              items = eventsInGroup,
              key = { it.id },
            ) { event ->
              val rawEntry = entryById[event.sourceEntryId]
              PassbookEventCard(
                event = event,
                isLoadingReceipt = isLoadingReceipt,
                onOpenDetail = { if (rawEntry != null) selectedDetailEntry = rawEntry },
                onEditClick = { if (rawEntry != null) entryToEdit = rawEntry },
                onViewReceipt = {
                  isLoadingReceipt = true
                  onLoadReceipt(event.sourceEntryId, event.receiptImageBase64) { base64 ->
                    isLoadingReceipt = false
                    if (!base64.isNullOrBlank()) {
                      viewingReceiptBase64 = base64
                    }
                  }
                },
              )
            }
          }
        }

        item(key = "history_bottom_spacer") { Spacer(Modifier.height(8.dp)) }
      }
    }
  }

  // Re-open Entry Detail Bottom Sheet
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

  // Edit Entry Bottom Sheet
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

  // Delete Confirmation Dialog
  val pendingDelete = entryToDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { entryToDelete = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Entry Delete Karein?", style = MaterialTheme.typography.headlineMedium) },
      text = {
        val amt = if (pendingDelete.entryType == "BILL") pendingDelete.billAmount else pendingDelete.paidAmount
        Text(
          text = "${pendingDelete.category} (${pendingDelete.party}) - ${formatInr(amt)} ko Recycle Bin mein bhejein? You can restore it later from Settings > Recycle Bin.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteEntry(pendingDelete.id)
            entryToDelete = null
          }
        ) {
          Text("Move to Recycle Bin", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { entryToDelete = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  // Full-Screen Zoomable Photo Viewer
  val activeZoomBmp = zoomableBitmap
  if (activeZoomBmp != null) {
    ZoomableReceiptDialog(
      bitmap = activeZoomBmp,
      onDismiss = { zoomableBitmap = null },
    )
  }

  if (showPdfDialog) {
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val scopedEntries = uiState.historyScopedEntries
    AlertDialog(
      onDismissRequest = { showPdfDialog = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Client PDF Report Banayein") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Site: $siteReportName (${scopedEntries.size} entries)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          OutlinedButton(
            onClick = {
              val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }
              val start = cal.timeInMillis
              val end = System.currentTimeMillis()
              val list = scopedEntries.filter { it.entryTimeMillis in start..end }
              showPdfDialog = false
              triggerPdfExport(
                periodLabel = "${fmt.format(Date(start))} - ${fmt.format(Date(end))}",
                targetEntries = list,
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Is Mahine ka Hisab (This Month)")
          }

          OutlinedButton(
            onClick = {
              val startCal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -1)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }
              val endCal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MILLISECOND, -1)
              }
              val start = startCal.timeInMillis
              val end = endCal.timeInMillis
              val list = scopedEntries.filter { it.entryTimeMillis in start..end }
              showPdfDialog = false
              triggerPdfExport(
                periodLabel = "${fmt.format(Date(start))} - ${fmt.format(Date(end))}",
                targetEntries = list,
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Pichhle Mahine ka Hisab (Last Month)")
          }

          OutlinedButton(
            onClick = {
              showPdfDialog = false
              showCustomDatePicker = true
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Custom Date Chunein (From - To)")
          }

          Button(
            onClick = {
              val q = uiState.historySearchQuery.trim().lowercase()
              val target =
                if (q.isEmpty()) scopedEntries
                else scopedEntries.filter { e ->
                  e.party.lowercase().contains(q) ||
                    e.category.lowercase().contains(q) ||
                    e.detail.lowercase().contains(q) ||
                    e.siteName.lowercase().contains(q)
                }
              showPdfDialog = false
              triggerPdfExport(
                periodLabel = "Complete Statement (All Bills & Payments)",
                targetEntries = target,
              )
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.extendedColors.success,
                contentColor = MaterialTheme.extendedColors.onSuccess,
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Poora Hisab PDF (Bills + Payments)")
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showPdfDialog = false }) { Text("Band Karein") }
      },
    )
  }

  if (showCustomDatePicker) {
    val rangeState = rememberDateRangePickerState()
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    AlertDialog(
      onDismissRequest = { showCustomDatePicker = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      confirmButton = {
        TextButton(
          onClick = {
            val startUtc = rangeState.selectedStartDateMillis ?: return@TextButton
            val (startLocal, endLocal) =
              utcPickerMillisToLocalDayRange(startUtc, rangeState.selectedEndDateMillis)
            val list = uiState.historyScopedEntries.filter { it.entryTimeMillis in startLocal..endLocal }
            showCustomDatePicker = false
            triggerPdfExport(
              periodLabel = "${fmt.format(Date(startLocal))} - ${fmt.format(Date(endLocal))}",
              targetEntries = list,
            )
          },
          enabled = rangeState.selectedStartDateMillis != null,
        ) {
          Text("PDF Banayein")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCustomDatePicker = false }) { Text("Cancel") }
      },
      text = {
        DateRangePicker(
          state = rangeState,
          modifier = Modifier.height(430.dp),
        )
      },
    )
  }
}

@Composable
private fun ThreeStatPassbookStrip(
  totalBill: Long,
  totalPaid: Long,
  totalBaaki: Long,
) {
  val ext = MaterialTheme.extendedColors
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("passbook_stats_strip"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(12.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.label_total_bill),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = formatInr(totalBill),
          style = SiteKhataMonoStyles.monoMd,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      VerticalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.label_kul_diya),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = formatInr(totalPaid),
          style = SiteKhataMonoStyles.monoMd,
          color = ext.cashOut,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      VerticalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.label_kul_baaki),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = formatInr(totalBaaki),
          style = SiteKhataMonoStyles.monoMd,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun PassbookEventCard(
  event: PassbookEvent,
  isLoadingReceipt: Boolean,
  onOpenDetail: () -> Unit,
  onEditClick: () -> Unit,
  onViewReceipt: () -> Unit,
) {
  val ext = MaterialTheme.extendedColors
  val isFullPaidBill = !event.isPayment && event.paidAmount >= event.billAmount
  val isGreenState = event.isPayment || isFullPaidBill

  val iconBg = if (isGreenState) ext.successContainer else ext.warningContainer
  val iconTint = if (isGreenState) ext.onSuccessContainer else ext.onWarningContainer
  val iconVector =
    if (isGreenState) Icons.Outlined.Payments else Icons.AutoMirrored.Outlined.ReceiptLong

  val amountColor =
    when {
      event.isPayment -> ext.cashOut
      isGreenState -> ext.success
      else -> MaterialTheme.colorScheme.onSurface
    }
  val amountText =
    when {
      event.isPayment -> "\u2212 ${formatInr(event.paidAmount)}"
      isFullPaidBill -> formatInr(event.billAmount)
      else -> "+ ${formatInr(event.billAmount)}"
    }
  val typeLabel =
    when {
      event.isPayment -> "Diya \u00B7 ${formatPaymentMode(event.paymentMode)}"
      isFullPaidBill -> "Full Paid \u00B7 ${formatPaymentMode(event.paymentMode)}"
      event.paidAmount > 0L -> "Part Paid \u00B7 ${formatPaymentMode(event.paymentMode)}"
      else -> "Bill"
    }

  Surface(
    onClick = onOpenDetail,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("passbook_card_${event.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.padding(top = 2.dp)
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = iconVector,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(19.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = event.material,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${event.party} \u00B7 ${event.detail}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "${event.siteName} \u00B7 ${event.subSiteName ?: "Main / General"} \u00B7 ${event.timeLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (event.hasAnyReceipt) {
          Spacer(Modifier.height(6.dp))
          Surface(
            onClick = onViewReceipt,
            enabled = !isLoadingReceipt,
            shape = RoundedCornerShape(8.dp),
            color = ext.successContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = ext.onSuccessContainer,
                modifier = Modifier.size(14.dp),
              )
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
      }

      Column(horizontalAlignment = Alignment.End) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = amountText,
            style = SiteKhataMonoStyles.monoMd,
            color = amountColor,
          )
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = "Edit Entry",
            tint = MaterialTheme.colorScheme.primary,
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onEditClick)
                .padding(5.dp)
                .testTag("history_edit_${event.id}"),
          )
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = typeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Baaki ${formatInr(event.baakiAfter)}",
          style = SiteKhataMonoStyles.monoSm,
          color = if (event.baakiAfter > 0L) ext.warning else ext.success,
        )
      }
    }
  }
}