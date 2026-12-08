package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PassbookEvent
import com.example.data.formatInr
import com.example.ui.components.FilterPillChip
import com.example.ui.components.SiteChipPill
import com.example.ui.components.SiteKhataHeaderLogoBox
import com.example.ui.components.siteKhataTextFieldColors
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.decodeBase64ToBitmap
import com.example.util.generateAndShareHisabPdf
import com.example.viewmodel.HistoryTypeFilter
import com.example.viewmodel.SiteKhataUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullHisabHistoryScreen(
  uiState: SiteKhataUiState,
  onSwitchSiteFilterClick: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSelectTypeFilter: (HistoryTypeFilter) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val filteredEvents = uiState.filteredPassbookEvents
  val groupedEvents = remember(filteredEvents) {
    val map = LinkedHashMap<String, MutableList<PassbookEvent>>()
    filteredEvents.forEach { ev ->
      map.getOrPut(ev.dateGroup) { mutableListOf() }.add(ev)
    }
    map.entries.map { it.key to it.value.toList() }
  }

  var showPdfDialog by remember { mutableStateOf(false) }
  var showCustomDatePicker by remember { mutableStateOf(false) }
  var viewingReceiptBase64 by remember { mutableStateOf<String?>(null) }

  val siteChipLabel =
    uiState.historyActiveSite?.let { "Site: ${it.shortCode}" } ?: "All Sites"
  val siteReportName =
    uiState.historyActiveSite?.name ?: "All Sites (Sabhi Sites)"

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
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
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
              Text(
                text = stringResource(R.string.history_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = { showPdfDialog = true },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              shape = RoundedCornerShape(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.PictureAsPdf,
                contentDescription = "PDF Report",
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("PDF", style = MaterialTheme.typography.labelSmall)
            }

            SiteChipPill(
              label = siteChipLabel,
              icon = Icons.Outlined.Apartment,
              onClick = onSwitchSiteFilterClick,
              testTag = "history_site_chip",
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
            colors =
              siteKhataTextFieldColors().copy(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
              ),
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
              PassbookEventCard(
                event = event,
                onViewReceipt = { viewingReceiptBase64 = event.receiptImageBase64 },
              )
            }
          }
        }

        item(key = "history_bottom_spacer") { Spacer(Modifier.height(8.dp)) }
      }
    }
  }

  if (showPdfDialog) {
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    AlertDialog(
      onDismissRequest = { showPdfDialog = false },
      title = { Text("Client PDF Report Banayein") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Site: $siteReportName",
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
              }
              val start = cal.timeInMillis
              val end = System.currentTimeMillis()
              val list = uiState.allPassbookEvents.filter { it.sortMillis in start..end }
              showPdfDialog = false
              generateAndShareHisabPdf(
                context = context,
                siteTitle = siteReportName,
                periodLabel = "${fmt.format(Date(start))} - ${fmt.format(Date(end))}",
                events = list,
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
              }
              val endCal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                add(Calendar.MILLISECOND, -1)
              }
              val start = startCal.timeInMillis
              val end = endCal.timeInMillis
              val list = uiState.allPassbookEvents.filter { it.sortMillis in start..end }
              showPdfDialog = false
              generateAndShareHisabPdf(
                context = context,
                siteTitle = siteReportName,
                periodLabel = "${fmt.format(Date(start))} - ${fmt.format(Date(end))}",
                events = list,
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
              showPdfDialog = false
              generateAndShareHisabPdf(
                context = context,
                siteTitle = siteReportName,
                periodLabel = "Complete History (All Entries)",
                events = filteredEvents,
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Poora Hisab PDF (All Filtered)")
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
      confirmButton = {
        TextButton(
          onClick = {
            val start = rangeState.selectedStartDateMillis ?: 0L
            val end = (rangeState.selectedEndDateMillis ?: System.currentTimeMillis()) + 86_399_999L
            val list = uiState.allPassbookEvents.filter { it.sortMillis in start..end }
            showCustomDatePicker = false
            generateAndShareHisabPdf(
              context = context,
              siteTitle = siteReportName,
              periodLabel = "${fmt.format(Date(start))} - ${fmt.format(Date(end))}",
              events = list,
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
          modifier = Modifier.height(420.dp),
        )
      },
    )
  }

  val receiptBmp = remember(viewingReceiptBase64) { decodeBase64ToBitmap(viewingReceiptBase64) }
  if (receiptBmp != null) {
    AlertDialog(
      onDismissRequest = { viewingReceiptBase64 = null },
      title = { Text("Payment / Bill Screenshot") },
      text = {
        Image(
          bitmap = receiptBmp.asImageBitmap(),
          contentDescription = "Saved Receipt",
          contentScale = ContentScale.Fit,
          modifier =
            Modifier.fillMaxWidth()
              .height(340.dp)
              .clip(RoundedCornerShape(12.dp)),
        )
      },
      confirmButton = {
        TextButton(onClick = { viewingReceiptBase64 = null }) { Text("Band Karein") }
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
          color = ext.success,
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
  onViewReceipt: () -> Unit,
) {
  val ext = MaterialTheme.extendedColors
  val iconBg = if (event.isPayment) ext.successContainer else ext.warningContainer
  val iconTint = if (event.isPayment) ext.onSuccessContainer else ext.onWarningContainer
  val iconVector =
    if (event.isPayment) Icons.Outlined.Payments else Icons.AutoMirrored.Outlined.ReceiptLong
  val amountColor = if (event.isPayment) ext.success else MaterialTheme.colorScheme.onSurface
  val amountPrefix = if (event.isPayment) "− " else "+ "
  val typeLabel = if (event.isPayment) "Diya" else "Bill"

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("passbook_card_${event.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.padding(top = 2.dp)
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = iconVector,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = event.material,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${event.party} · ${event.detail}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "${event.siteName} · ${event.timeLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (event.receiptImageBase64.isNotBlank()) {
          Spacer(Modifier.height(6.dp))
          Surface(
            onClick = onViewReceipt,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Screenshot Dekhein",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "$amountPrefix${formatInr(event.amount)}",
          style = SiteKhataMonoStyles.monoMd,
          color = amountColor,
        )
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
