@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBusiness
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Foundation
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ALL_UNITS
import com.example.data.CUSTOM_CATEGORY_OPTION
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.HisabEntry
import com.example.data.PAYMENT_MODES
import com.example.data.SITE_ICON_TYPES
import com.example.data.Site
import com.example.data.SubSite
import com.example.data.WORK_MODES
import com.example.data.YOJANA_LEVELS
import com.example.data.calcTollAmount
import com.example.data.formatFullDateTime
import com.example.data.formatInr
import com.example.data.formatPaymentMode
import com.example.data.formatShortDate
import com.example.data.getUnitConfig
import com.example.data.normalizePaymentMode
import com.example.data.parseEntryQtyUnit
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.PdfExportConfig
import com.example.util.PdfProjectMeta
import com.example.util.compressUriToBase64
import com.example.util.decodeBase64ToBitmap
import com.example.util.utcPickerMillisToLocalDayRange
import java.util.Calendar
import kotlinx.coroutines.launch

fun siteIconVector(iconType: String): ImageVector =
  when (iconType) {
    "home_work" -> Icons.Outlined.HomeWork
    "construction" -> Icons.Outlined.Construction
    "foundation" -> Icons.Outlined.Foundation
    else -> Icons.Outlined.Apartment
  }

@Composable
fun SiteKhataHeaderLogoBox(
  icon: ImageVector,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.extendedColors.success),
    contentAlignment = Alignment.Center,
  ) {
    Icon(imageVector = icon, contentDescription = contentDescription, tint = MaterialTheme.extendedColors.onSuccess, modifier = Modifier.size(19.dp))
  }
}

@Composable
fun SyncedBadgePill(isSynced: Boolean, modifier: Modifier = Modifier) {
  val ext = MaterialTheme.extendedColors
  Surface(
    shape = CircleShape,
    color = if (isSynced) ext.successContainer else ext.warningContainer,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.CloudDone,
        contentDescription = null,
        tint = if (isSynced) ext.onSuccessContainer else ext.onWarningContainer,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = if (isSynced) "Synced" else "Syncing",
        style = MaterialTheme.typography.labelSmall,
        color = if (isSynced) ext.onSuccessContainer else ext.onWarningContainer,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
fun CashOnlineBreakdownStrip(
  cashPaid: Long,
  onlinePaid: Long,
  entryCount: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("Cash Diya", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatInr(cashPaid), style = SiteKhataMonoStyles.monoMd, color = MaterialTheme.colorScheme.onSurface)
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("$entryCount", style = SiteKhataMonoStyles.monoMd, color = MaterialTheme.colorScheme.primary)
      }
      Column(horizontalAlignment = Alignment.End) {
        Text("Online (UPI/Bank)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatInr(onlinePaid), style = SiteKhataMonoStyles.monoMd, color = MaterialTheme.colorScheme.onSurface)
      }
    }
  }
}

@Composable
fun SiteChipPill(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  onDarkHeader: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val bg = if (onDarkHeader) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
  val borderCol =
    if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)
    else MaterialTheme.colorScheme.outlineVariant
  val textCol = if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
  val iconTint = if (onDarkHeader) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = bg,
    border = BorderStroke(1.dp, borderCol),
    modifier = modifier.heightIn(min = 36.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = textCol, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
fun HeaderIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  testTag: String,
  onDarkHeader: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val bg = if (onDarkHeader) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
  val borderCol =
    if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)
    else MaterialTheme.colorScheme.outlineVariant
  val tint = if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

  Box(
    modifier = modifier.minimumInteractiveComponentSize().size(38.dp).clip(RoundedCornerShape(10.dp))
      .background(bg).border(1.dp, borderCol, RoundedCornerShape(10.dp)).clickable(onClick = onClick).testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
  }
}

@Composable
fun StatusBadge(
  text: String,
  isPending: Boolean,
  modifier: Modifier = Modifier,
  showIcon: Boolean = true,
  isError: Boolean = false,
) {
  val ext = MaterialTheme.extendedColors
  val containerColor = when {
    isError -> MaterialTheme.colorScheme.errorContainer
    isPending -> ext.warningContainer
    else -> ext.successContainer
  }
  val contentColor = when {
    isError -> MaterialTheme.colorScheme.onErrorContainer
    isPending -> ext.onWarningContainer
    else -> ext.onSuccessContainer
  }
  Surface(shape = CircleShape, color = containerColor, modifier = modifier) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showIcon) {
        Icon(
          imageVector = if (isPending || isError) Icons.Outlined.Schedule else Icons.Outlined.CheckCircle,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(13.dp),
        )
      }
      Text(text, style = MaterialTheme.typography.labelSmall, color = contentColor, maxLines = 1, softWrap = false)
    }
  }
}

@Composable
fun FilterPillChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.heightIn(min = 36.dp).testTag(testTag),
  ) {
    Box(modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
fun PaymentModeSelectorRow(
  selectedMode: String,
  onSelectMode: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalized = normalizePaymentMode(selectedMode)
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text("Payment Mode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      PAYMENT_MODES.forEach { (code, label) ->
        val selected = normalized == code
        Surface(
          onClick = { onSelectMode(code) },
          shape = CircleShape,
          color = if (selected) MaterialTheme.extendedColors.success else MaterialTheme.colorScheme.surfaceContainerLow,
          border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.testTag("mode_chip_$code"),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.extendedColors.onSuccess else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
fun PartyAutoSuggestChips(
  query: String,
  allParties: List<String>,
  onSelectParty: (String) -> Unit,
) {
  val q = query.trim().lowercase()
  val matches = remember(q, allParties) {
    allParties.filter { p -> (q.isEmpty() || p.lowercase().contains(q)) && p.lowercase() != q }.take(8)
  }
  if (matches.isEmpty()) return
  Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    matches.forEach { p ->
      Surface(
        onClick = { onSelectParty(p) },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Text(p, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
      }
    }
  }
}

@Composable
fun ZoomableReceiptDialog(bitmap: Bitmap, onDismiss: () -> Unit) {
  var scale by remember { mutableStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.96f))) {
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Zoomable Receipt Photo",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
          .pointerInput(Unit) {
            detectTapGestures(onDoubleTap = {
              if (scale > 1.2f) { scale = 1f; offset = Offset.Zero } else scale = 2.6f
            })
          }
          .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
              val nextScale = (scale * zoom).coerceIn(1f, 5f)
              scale = nextScale
              if (nextScale <= 1.02f) offset = Offset.Zero
              else {
                val limit = (nextScale - 1f) * 650f
                offset = Offset((offset.x + pan.x).coerceIn(-limit, limit), (offset.y + pan.y).coerceIn(-limit, limit))
              }
            }
          }
          .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
      )
      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).statusBarsPadding()
          .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Receipt / Bill Photo", style = MaterialTheme.typography.titleMedium, color = Color.White)
          Text("Pinch ya double-tap se zoom karein", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
        }
        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White) }
      }
      Row(
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp)
          .clip(CircleShape).background(Color.Black.copy(alpha = 0.72f))
          .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(onClick = { scale = (scale - 0.5f).coerceAtLeast(1f); if (scale <= 1.02f) offset = Offset.Zero }, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Outlined.Remove, contentDescription = "Zoom Out", tint = Color.White)
        }
        TextButton(onClick = { scale = 1f; offset = Offset.Zero }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
          Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("${(scale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
        IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(5f) }, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Outlined.Add, contentDescription = "Zoom In", tint = Color.White)
        }
      }
    }
  }
}

@Composable
fun EntryDetailBottomSheet(
  entry: HisabEntry,
  onDismiss: () -> Unit,
  onWhatsAppClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onLoadReceipt: (entryId: String, inlineFallback: String, onResult: (String?) -> Unit) -> Unit,
  onOpenFullScreenPhoto: (Bitmap) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val ext = MaterialTheme.extendedColors
  var loadedBase64 by remember(entry.id) { mutableStateOf<String?>(null) }
  var isLoadingPhoto by remember(entry.id) { mutableStateOf(false) }
  var receiptBmp by remember(entry.id) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(entry.id, entry.hasReceipt, entry.receiptImageBase64) {
    if (entry.hasAnyReceipt) {
      isLoadingPhoto = true
      onLoadReceipt(entry.id, entry.receiptImageBase64) { b64 -> loadedBase64 = b64; isLoadingPhoto = false }
    } else {
      loadedBase64 = null; receiptBmp = null
    }
  }
  LaunchedEffect(loadedBase64) { receiptBmp = decodeBase64ToBitmap(loadedBase64) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(entry.category, style = MaterialTheme.typography.headlineMedium)
          Text("${entry.siteName}${entry.subSiteName?.let { " / $it" } ?: ""} \u00B7 ${formatFullDateTime(entry.entryTimeMillis)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusBadge(text = formatPaymentMode(entry.paymentMode), isPending = false, showIcon = false)
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Kitna Diya (Paid)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(formatInr(entry.paidAmount), style = SiteKhataMonoStyles.headlineLg, color = ext.cashOut)
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          DetailMetaRow("Party / Person", entry.party)
          DetailMetaRow("Site / Sub-Site", "${entry.siteName} \u00B7 ${entry.subSiteName ?: "Main / General"}")
          DetailMetaRow("Payment Mode", formatPaymentMode(entry.paymentMode))
          DetailMetaRow("Detail / Qty", entry.detail.ifBlank { "-" })
        }
      }

      if (entry.hasAnyReceipt) {
        when {
          isLoadingPhoto -> Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
          }
          receiptBmp != null -> {
            Box(
              modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                .clickable { onOpenFullScreenPhoto(receiptBmp!!) },
            ) {
              Image(bitmap = receiptBmp!!.asImageBitmap(), contentDescription = "Receipt", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
              Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                  Text("Tap to Zoom", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
              }
            }
          }
        }
      }

      Button(
        onClick = onWhatsAppClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ext.success, contentColor = ext.onSuccess),
        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
      ) {
        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("WhatsApp Payment Slip Bhejein", style = MaterialTheme.typography.labelLarge)
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onEditClick,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
          modifier = Modifier.weight(1f).heightIn(min = 46.dp),
        ) {
          Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Edit", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onDeleteClick,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
          modifier = Modifier.heightIn(min = 46.dp),
        ) {
          Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Delete", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
    Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
  }
}

@Composable
fun CreateSiteBottomSheet(
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onCreateSite: (name: String, shortCode: String, iconType: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var siteName by remember { mutableStateOf("") }
  var shortCode by remember { mutableStateOf("") }
  var selectedIcon by remember { mutableStateOf("apartment") }
  var validationError by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(R.string.new_site_sheet_title), style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
      }
      OutlinedTextField(
        value = siteName,
        onValueChange = { siteName = it.take(80); validationError = null },
        label = { Text(stringResource(R.string.new_site_name_label)) },
        placeholder = { Text("e.g. Shirpur, Boradi") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = shortCode,
        onValueChange = { shortCode = it.take(24) },
        label = { Text(stringResource(R.string.new_site_code_label)) },
        placeholder = { Text("e.g. SHR") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SITE_ICON_TYPES.forEach { (key, label) ->
          val selected = selectedIcon == key
          Surface(
            onClick = { selectedIcon = key },
            shape = CircleShape,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(siteIconVector(key), contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
              Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
          }
        }
      }
      validationError?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
      Button(
        onClick = {
          if (siteName.trim().isEmpty()) validationError = "Site ka naam likhein."
          else {
            val resolvedCode = shortCode.trim().ifEmpty { siteName.trim().split(" ").firstOrNull().orEmpty().ifEmpty { siteName.trim() } }
            onCreateSite(siteName.trim(), resolvedCode, selectedIcon)
          }
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.extendedColors.success, contentColor = MaterialTheme.extendedColors.onSuccess),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_create_site), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun SubSiteEditorBottomSheet(
  existing: SubSite?,
  allParties: List<String>,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSave: (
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
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
  var ekunText by remember(existing?.id) { mutableStateOf(if ((existing?.ekunAmount ?: 0L) > 0L) existing!!.ekunAmount.toString() else "") }
  var estimatedText by remember(existing?.id) { mutableStateOf(existing?.estimatedCost.orEmpty()) }
  var gaavSite by remember(existing?.id) { mutableStateOf(existing?.gaavSite.orEmpty()) }
  var yojanaLevel by remember(existing?.id) { mutableStateOf(existing?.yojanaLevel.orEmpty()) }
  var yojanaName by remember(existing?.id) { mutableStateOf(existing?.yojanaName.orEmpty()) }
  var workName by remember(existing?.id) { mutableStateOf(existing?.workName.orEmpty()) }
  var workDetail by remember(existing?.id) { mutableStateOf(existing?.workDetail.orEmpty()) }
  var tollText by remember(existing?.id) { mutableStateOf(if ((existing?.tollPercent ?: 0.0) > 0.0) existing!!.tollPercent.toString() else "") }
  var mistriName by remember(existing?.id) { mutableStateOf(existing?.mistriName.orEmpty()) }
  var workMode by remember(existing?.id) { mutableStateOf(existing?.workMode.orEmpty()) }
  var error by remember { mutableStateOf<String?>(null) }

  val ekunVal = ekunText.toLongOrNull() ?: 0L
  val tollVal = tollText.toDoubleOrNull() ?: 0.0
  val tollAmt = calcTollAmount(ekunVal, tollVal)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(if (existing == null) "Add Sub-Site & Project" else "Edit Sub-Site & Project", style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(80); error = null },
        label = { Text("Sub-Site / गाव नाव *") },
        placeholder = { Text("e.g. शेमल्या, Kharde, Boradi") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = ekunText,
          onValueChange = { ekunText = it.filter { c -> c.isDigit() }.take(10) },
          label = { Text("एकूण अमाऊंट (\u20B9)") },
          placeholder = { Text("130000") },
          textStyle = SiteKhataMonoStyles.monoMd,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = estimatedText,
          onValueChange = { estimatedText = it.take(40) },
          label = { Text("ESTIMATED COST") },
          placeholder = { Text("200000") },
          textStyle = SiteKhataMonoStyles.monoMd,
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.weight(1f),
        )
      }

      Text("राज्यशासन - योजना स्तर", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        YOJANA_LEVELS.forEach { lvl ->
          FilterPillChip(lvl, yojanaLevel == lvl, { yojanaLevel = if (yojanaLevel == lvl) "" else lvl }, "sub_lvl_$lvl")
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = yojanaName, onValueChange = { yojanaName = it.take(120) }, label = { Text("योजना नाव") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
        OutlinedTextField(value = workName, onValueChange = { workName = it.take(120) }, label = { Text("कामाचे नाव") }, placeholder = { Text("अंगणवाडी बांधकाम") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = workDetail, onValueChange = { workDetail = it.take(120) }, label = { Text("काम - टक्केवारी") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
        OutlinedTextField(
          value = tollText,
          onValueChange = { tollText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
          label = { Text("Toll (%)") },
          textStyle = SiteKhataMonoStyles.monoMd,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.weight(1f),
        )
      }
      if (tollAmt > 0L) {
        Text("Auto-calculated Toll: $tollVal% = ${formatInr(tollAmt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
      }

      OutlinedTextField(value = mistriName, onValueChange = { mistriName = it.take(80) }, label = { Text("मिस्त्री / ठेकेदार नाव") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth())
      PartyAutoSuggestChips(mistriName, allParties) { mistriName = it }

      Text("काम - ठेकादारी दिली (Material Option)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WORK_MODES.forEach { mode ->
          FilterPillChip(mode, workMode == mode, { workMode = if (workMode == mode) "" else mode }, "sub_mode_$mode")
        }
      }

      error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }

      Button(
        onClick = {
          if (name.trim().isEmpty()) error = "Sub-site ka naam likhein."
          else onSave(name.trim(), ekunVal, estimatedText.trim(), gaavSite.trim(), yojanaLevel, yojanaName.trim(), workName.trim(), workDetail.trim(), tollVal, mistriName.trim(), workMode)
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.extendedColors.success, contentColor = MaterialTheme.extendedColors.onSuccess),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (existing == null) "Create Sub-Site" else "Save Sub-Site Changes", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun SitePickerBottomSheet(
  sites: List<Site>,
  selectedSiteId: String?,
  includeAllSitesOption: Boolean,
  onDismiss: () -> Unit,
  onSelectSite: (String?) -> Unit,
  onCreateNewSiteClick: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Site Chunein", style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
      }
      if (includeAllSitesOption) {
        val isSelected = selectedSiteId == null
        Surface(
          onClick = { onSelectSite(null); onDismiss() },
          shape = RoundedCornerShape(12.dp),
          color = if (isSelected) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(Icons.Outlined.Construction, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
              Text("All Sites (Sabhi)", style = MaterialTheme.typography.titleMedium)
            }
            if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.extendedColors.success)
          }
        }
      }
      sites.forEach { site ->
        val isSelected = selectedSiteId == site.id
        Surface(
          onClick = { onSelectSite(site.id); onDismiss() },
          shape = RoundedCornerShape(12.dp),
          color = if (isSelected) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Icon(siteIconVector(site.iconType), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
              Column {
                Text(site.name, style = MaterialTheme.typography.titleMedium)
                if (site.shortCode != site.name) Text("Code: ${site.shortCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.extendedColors.success)
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      OutlinedButton(
        onClick = { onDismiss(); onCreateNewSiteClick() },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        Icon(Icons.Outlined.AddBusiness, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_new_site), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      }
    }
  }
}

@Composable
fun EditEntryBottomSheet(
  entry: HisabEntry,
  allParties: List<String>,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSaveEdit: (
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
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isKnownCategory = entry.category in DEFAULT_CATEGORIES
  val parsed = remember(entry.id) { parseEntryQtyUnit(entry) }

  var selectedDropdownCat by remember(entry.id) { mutableStateOf(if (isKnownCategory) entry.category else CUSTOM_CATEGORY_OPTION) }
  var customCategoryText by remember(entry.id) { mutableStateOf(if (isKnownCategory) "" else entry.category) }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var qtyText by remember(entry.id) { mutableStateOf(parsed.qty) }
  var unitText by remember(entry.id) { mutableStateOf(parsed.unit) }
  var unitExpanded by remember { mutableStateOf(false) }
  var noteText by remember(entry.id) { mutableStateOf(parsed.note) }
  var partyText by remember(entry.id) { mutableStateOf(entry.party) }
  var paidText by remember(entry.id) { mutableStateOf(if (entry.paidAmount > 0L) entry.paidAmount.toString() else "") }
  var paymentMode by remember(entry.id) { mutableStateOf(normalizePaymentMode(entry.paymentMode)) }
  var newReceiptBase64 by remember(entry.id) { mutableStateOf<String?>(null) }
  var removeReceipt by remember(entry.id) { mutableStateOf(false) }
  var isCompressing by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressing = true
        val encoded = compressUriToBase64(context, uri)
        isCompressing = false
        if (encoded != null) { newReceiptBase64 = encoded; removeReceipt = false } else validationError = "Photo decode nahi ho saki."
      }
    }
  }
  var newPreviewBmp by remember(entry.id) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(newReceiptBase64) { newPreviewBmp = decodeBase64ToBitmap(newReceiptBase64) }
  val hasEffectiveReceipt = (!removeReceipt && entry.hasAnyReceipt) || !newReceiptBase64.isNullOrBlank()
  val unitCfg = getUnitConfig(selectedDropdownCat)
  val unitOptions = remember(selectedDropdownCat) { (unitCfg.opts + ALL_UNITS).distinct() }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Entry Sudharein (Edit)", style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
      }

      ExposedDropdownMenuBox(expanded = dropdownExpanded, onExpandedChange = { dropdownExpanded = it }) {
        OutlinedTextField(
          value = selectedDropdownCat,
          onValueChange = {},
          readOnly = true,
          label = { Text("Category / Kaam") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
          (DEFAULT_CATEGORIES + CUSTOM_CATEGORY_OPTION).forEach { cat ->
            DropdownMenuItem(text = { Text(cat) }, onClick = { selectedDropdownCat = cat; unitText = getUnitConfig(cat).def; dropdownExpanded = false })
          }
        }
      }

      if (selectedDropdownCat == CUSTOM_CATEGORY_OPTION) {
        OutlinedTextField(value = customCategoryText, onValueChange = { customCategoryText = it.take(80) }, label = { Text("Custom Category Name") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth())
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = qtyText,
          onValueChange = { qtyText = it.filter { c -> c.isDigit() || c == '.' }.take(10) },
          label = { Text("Quantity") },
          placeholder = { Text(unitCfg.ph) },
          textStyle = SiteKhataMonoStyles.monoMd,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.weight(1f),
        )
        ExposedDropdownMenuBox(expanded = unitExpanded, onExpandedChange = { unitExpanded = it }, modifier = Modifier.width(135.dp)) {
          OutlinedTextField(
            value = unitText.ifBlank { "Unit" },
            onValueChange = {},
            readOnly = true,
            label = { Text("Unit") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
            shape = RoundedCornerShape(12.dp),
            colors = siteKhataTextFieldColors(),
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
          )
          ExposedDropdownMenu(expanded = unitExpanded, onDismissRequest = { unitExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            unitOptions.forEach { u -> DropdownMenuItem(text = { Text(u) }, onClick = { unitText = u; unitExpanded = false }) }
          }
        }
      }

      OutlinedTextField(value = partyText, onValueChange = { partyText = it.take(80) }, label = { Text("Party / Person") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth())
      PartyAutoSuggestChips(partyText, allParties) { partyText = it }

      OutlinedTextField(
        value = paidText,
        onValueChange = { paidText = it.filter { c -> c.isDigit() }.take(9); validationError = null },
        label = { Text("Kitna Diya (\u20B9) *") },
        placeholder = { Text("Amount likhein") },
        textStyle = SiteKhataMonoStyles.monoMd,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(value = noteText, onValueChange = { noteText = it.take(160) }, label = { Text("Extra Note (Optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth())

      PaymentModeSelectorRow(selectedMode = paymentMode, onSelectMode = { paymentMode = it })

      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        OutlinedButton(
          onClick = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          enabled = !isCompressing && !isSubmitting,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isCompressing) "Compressing..." else if (hasEffectiveReceipt) "Photo Badlein" else "Photo Jodein", maxLines = 1)
        }
        if (hasEffectiveReceipt) {
          Spacer(Modifier.width(8.dp))
          TextButton(onClick = { newReceiptBase64 = null; removeReceipt = true }) { Text("Hatayein") }
        }
      }
      newPreviewBmp?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "Updated Receipt", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))) }
      validationError?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }

      Button(
        onClick = {
          val resolvedCat = if (selectedDropdownCat == CUSTOM_CATEGORY_OPTION) customCategoryText.trim() else selectedDropdownCat
          val pAmt = paidText.toLongOrNull() ?: 0L
          when {
            resolvedCat.isEmpty() -> validationError = "Category chunein."
            pAmt <= 0L -> validationError = "Kitna Diya \u20B90 se zyada hona chahiye."
            else -> {
              val qVal = qtyText.toDoubleOrNull()?.takeIf { it > 0.0 }
              val qtyLabel = if (qVal != null) "${qtyText.trim()}${if (unitText.isNotBlank()) " $unitText" else ""}" else ""
              val combinedDetail = listOf(qtyLabel, noteText.trim()).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
              onSaveEdit(resolvedCat, partyText.trim().ifEmpty { "Supplier" }, combinedDetail, qVal, if (qVal != null) unitText.trim() else "", noteText.trim(), pAmt, paymentMode, newReceiptBase64, removeReceipt)
            }
          }
        },
        enabled = !isSubmitting && !isCompressing,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.extendedColors.success, contentColor = MaterialTheme.extendedColors.onSuccess),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Changes Save Karein", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun PdfBuilderBottomSheet(
  sites: List<Site>,
  allSubSites: List<SubSite>,
  allEntries: List<HisabEntry>,
  allParties: List<String>,
  allUsedCategories: List<String>,
  firmName: String,
  initialSiteId: String?,
  initialSubSiteId: String?,
  initialParty: String?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onExportCsv: (entries: List<HisabEntry>, tag: String) -> Unit,
  onGeneratePdf: (
    config: PdfExportConfig,
    entries: List<HisabEntry>,
    saveSiteId: String?,
    saveSubSiteId: String?,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var siteId by remember { mutableStateOf(initialSiteId) }
  var subSiteId by remember { mutableStateOf(initialSubSiteId) }
  var partyFilter by remember { mutableStateOf(initialParty.orEmpty()) }
  var catFilter by remember { mutableStateOf("") }
  var modeFilter by remember { mutableStateOf("ALL") }
  var fromMillis by remember { mutableStateOf<Long?>(null) }
  var toMillis by remember { mutableStateOf<Long?>(null) }
  var showCustomDate by remember { mutableStateOf(false) }

  var siteDropdown by remember { mutableStateOf(false) }
  var subDropdown by remember { mutableStateOf(false) }
  var partyDropdown by remember { mutableStateOf(false) }
  var catDropdown by remember { mutableStateOf(false) }

  val siteObj = sites.firstOrNull { it.id == siteId }
  val siteSubs = remember(siteId, allSubSites) { if (siteId == null) emptyList() else allSubSites.filter { it.parentSiteId == siteId } }
  val subObj = siteSubs.firstOrNull { it.id == subSiteId }

  fun defaultHeadline(): String = when {
    siteObj != null && subObj != null -> "${siteObj.name} — ${subObj.name}"
    siteObj != null && partyFilter.isNotBlank() -> "${siteObj.name} — $partyFilter"
    siteObj != null -> siteObj.name
    partyFilter.isNotBlank() -> "$partyFilter — Hisab Statement"
    else -> "$firmName — All Sites Hisab"
  }

  var headline by remember { mutableStateOf(defaultHeadline()) }
  var headlineTouched by remember { mutableStateOf(false) }

  var gaavSite by remember { mutableStateOf("") }
  var estimatedCost by remember { mutableStateOf("") }
  var ekunText by remember { mutableStateOf("") }
  var yojanaLevel by remember { mutableStateOf("") }
  var yojanaName by remember { mutableStateOf("") }
  var workName by remember { mutableStateOf("") }
  var workDetail by remember { mutableStateOf("") }
  var tollText by remember { mutableStateOf("") }
  var mistriName by remember { mutableStateOf("") }
  var workMode by remember { mutableStateOf("") }

  LaunchedEffect(siteId, subSiteId, partyFilter) {
    if (!headlineTouched) headline = defaultHeadline()
    val s = sites.firstOrNull { it.id == siteId }
    val ss = if (siteId != null) allSubSites.firstOrNull { it.id == subSiteId && it.parentSiteId == siteId } else null
    val subSum = if (ss == null && s != null) allSubSites.filter { it.parentSiteId == s.id }.sumOf { it.ekunAmount } else 0L
    gaavSite = ss?.gaavSite?.ifBlank { "${s?.name.orEmpty()} - ${ss.name}" } ?: s?.gaavSite?.ifBlank { s.name } ?: ""
    estimatedCost = ss?.estimatedCost ?: s?.estimatedCost ?: ""
    val ek = ss?.ekunAmount ?: (if (subSum > 0L) subSum else (s?.ekunAmount ?: 0L))
    ekunText = if (ek > 0L) ek.toString() else ""
    yojanaLevel = ss?.yojanaLevel ?: s?.yojanaLevel ?: ""
    yojanaName = ss?.yojanaName ?: s?.yojanaName ?: ""
    workName = ss?.workName ?: s?.workName ?: ""
    workDetail = ss?.workDetail ?: s?.workDetail ?: ""
    val tl = ss?.tollPercent ?: s?.tollPercent ?: 0.0
    tollText = if (tl > 0.0) tl.toString() else ""
    mistriName = ss?.mistriName ?: s?.mistriName ?: ""
    workMode = ss?.workMode ?: s?.workMode ?: ""
  }

  var showMarathiBox by remember { mutableStateOf(true) }
  var showSummaryCards by remember { mutableStateOf(true) }
  var showCashOnline by remember { mutableStateOf(true) }
  var showSubSiteCol by remember { mutableStateOf(true) }
  var showModeCol by remember { mutableStateOf(true) }
  var showRunningBaaki by remember { mutableStateOf(true) }

  val filteredEntries = remember(allEntries, siteId, subSiteId, partyFilter, catFilter, modeFilter, fromMillis, toMillis) {
    allEntries.filter { e ->
      (siteId == null || e.siteId == siteId) &&
        (subSiteId == null || e.subSiteId == subSiteId) &&
        (partyFilter.isBlank() || e.party.trim().equals(partyFilter.trim(), ignoreCase = true)) &&
        (catFilter.isBlank() || e.category == catFilter) &&
        (modeFilter == "ALL" || normalizePaymentMode(e.paymentMode) == modeFilter) &&
        (fromMillis == null || e.entryTimeMillis >= fromMillis!!) &&
        (toMillis == null || e.entryTimeMillis <= toMillis!!)
    }.sortedBy { it.entryTimeMillis }
  }
  val previewPaid = filteredEntries.sumOf { it.paidAmount }
  val periodText = if (fromMillis != null || toMillis != null) {
    "${fromMillis?.let { formatShortDate(it) } ?: "Start"} - ${toMillis?.let { formatShortDate(it) } ?: "Today"}"
  } else "All Dates"

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("PDF Report Options", style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (siteObj != null) {
          FilterPillChip("Puri Site: ${siteObj.name}", subSiteId == null && partyFilter.isBlank(), { subSiteId = null; partyFilter = ""; catFilter = ""; modeFilter = "ALL"; fromMillis = null; toMillis = null; headlineTouched = false }, "pdf_full_site")
        }
        FilterPillChip("All Sites", siteId == null, { siteId = null; subSiteId = null; headlineTouched = false }, "pdf_all_sites")
      }

      OutlinedTextField(value = headline, onValueChange = { headline = it.take(120); headlineTouched = true }, label = { Text("PDF Headline (Upar bada naam)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth())

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(expanded = siteDropdown, onExpandedChange = { siteDropdown = it }, modifier = Modifier.weight(1f)) {
          OutlinedTextField(value = siteObj?.name ?: "All Sites", onValueChange = {}, readOnly = true, label = { Text("Site") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = siteDropdown) }, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
          ExposedDropdownMenu(expanded = siteDropdown, onDismissRequest = { siteDropdown = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            DropdownMenuItem(text = { Text("All Sites") }, onClick = { siteId = null; subSiteId = null; headlineTouched = false; siteDropdown = false })
            sites.forEach { s -> DropdownMenuItem(text = { Text(s.name) }, onClick = { siteId = s.id; subSiteId = null; headlineTouched = false; siteDropdown = false }) }
          }
        }
        ExposedDropdownMenuBox(expanded = subDropdown, onExpandedChange = { if (siteId != null) subDropdown = it }, modifier = Modifier.weight(1f)) {
          OutlinedTextField(value = subObj?.name ?: "All Sub-Sites", onValueChange = {}, readOnly = true, enabled = siteId != null, label = { Text("Sub-Site") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subDropdown) }, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
          ExposedDropdownMenu(expanded = subDropdown, onDismissRequest = { subDropdown = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            DropdownMenuItem(text = { Text("All Sub-Sites (Puri Site)") }, onClick = { subSiteId = null; headlineTouched = false; subDropdown = false })
            siteSubs.forEach { ss -> DropdownMenuItem(text = { Text(ss.name) }, onClick = { subSiteId = ss.id; headlineTouched = false; subDropdown = false }) }
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(expanded = partyDropdown, onExpandedChange = { partyDropdown = it }, modifier = Modifier.weight(1f)) {
          OutlinedTextField(value = partyFilter.ifBlank { "All Parties" }, onValueChange = {}, readOnly = true, label = { Text("Party / Mistri") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyDropdown) }, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
          ExposedDropdownMenu(expanded = partyDropdown, onDismissRequest = { partyDropdown = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            DropdownMenuItem(text = { Text("All Parties") }, onClick = { partyFilter = ""; headlineTouched = false; partyDropdown = false })
            allParties.forEach { p -> DropdownMenuItem(text = { Text(p) }, onClick = { partyFilter = p; headlineTouched = false; partyDropdown = false }) }
          }
        }
        ExposedDropdownMenuBox(expanded = catDropdown, onExpandedChange = { catDropdown = it }, modifier = Modifier.weight(1f)) {
          OutlinedTextField(value = catFilter.ifBlank { "All Categories" }, onValueChange = {}, readOnly = true, label = { Text("Category") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catDropdown) }, shape = RoundedCornerShape(12.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable))
          ExposedDropdownMenu(expanded = catDropdown, onDismissRequest = { catDropdown = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            DropdownMenuItem(text = { Text("All Categories") }, onClick = { catFilter = ""; catDropdown = false })
            allUsedCategories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { catFilter = c; catDropdown = false }) }
          }
        }
      }

      // Quick Date + Mode
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterPillChip("All Dates", fromMillis == null && toMillis == null, { fromMillis = null; toMillis = null }, "pdate_all")
        FilterPillChip("Is Mahine", false, {
          val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
          fromMillis = cal.timeInMillis; toMillis = System.currentTimeMillis()
        }, "pdate_month")
        FilterPillChip("7 Days", false, { fromMillis = System.currentTimeMillis() - 6L * 86_400_000L; toMillis = System.currentTimeMillis() }, "pdate_7d")
        FilterPillChip("Custom Date", fromMillis != null, { showCustomDate = true }, "pdate_custom")
      }
      if (fromMillis != null || toMillis != null) {
        Text("Selected: $periodText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("ALL" to "All Modes", "CASH" to "Cash", "UPI" to "UPI", "BANK" to "Bank", "CHEQUE" to "Cheque").forEach { (k, lbl) ->
          FilterPillChip(lbl, modeFilter == k, { modeFilter = k }, "pmode_$k")
        }
      }

      // MARATHI PROJECT BOX EDITOR
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("PDF Marathi Project Box (Auto-Save hoga)", style = MaterialTheme.typography.titleSmall)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = gaavSite, onValueChange = { gaavSite = it.take(120) }, label = { Text("गाव - Site") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
            OutlinedTextField(value = estimatedCost, onValueChange = { estimatedCost = it.take(40) }, label = { Text("ESTIMATED COST") }, singleLine = true, textStyle = SiteKhataMonoStyles.monoMd, shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = mistriName, onValueChange = { mistriName = it.take(80) }, label = { Text("मिस्त्री / ठेकेदार") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
            OutlinedTextField(value = ekunText, onValueChange = { ekunText = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("एकूण अमाऊंट (\u20B9)") }, singleLine = true, textStyle = SiteKhataMonoStyles.monoMd, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            YOJANA_LEVELS.forEach { lvl -> FilterPillChip(lvl, yojanaLevel == lvl, { yojanaLevel = if (yojanaLevel == lvl) "" else lvl }, "plvl_$lvl") }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = yojanaName, onValueChange = { yojanaName = it.take(120) }, label = { Text("योजना नाव") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
            OutlinedTextField(value = workName, onValueChange = { workName = it.take(120) }, label = { Text("कामाचे नाव") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = workDetail, onValueChange = { workDetail = it.take(120) }, label = { Text("टक्केवारी / तपशील") }, singleLine = true, shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
            OutlinedTextField(value = tollText, onValueChange = { tollText = it.filter { c -> c.isDigit() || c == '.' }.take(6) }, label = { Text("Toll (%)") }, singleLine = true, textStyle = SiteKhataMonoStyles.monoMd, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(10.dp), colors = siteKhataTextFieldColors(), modifier = Modifier.weight(1f))
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WORK_MODES.forEach { m -> FilterPillChip(m, workMode == m, { workMode = if (workMode == m) "" else m }, "pwmode_$m") }
          }
        }
      }

      // Section Toggles
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("PDF Mein Kya Dikhana Hai:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth()) {
          PdfToggleItem("Marathi Box", showMarathiBox, { showMarathiBox = it }, Modifier.weight(1f))
          PdfToggleItem("Summary (Niche)", showSummaryCards, { showSummaryCards = it }, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth()) {
          PdfToggleItem("Cash / Online", showCashOnline, { showCashOnline = it }, Modifier.weight(1f))
          PdfToggleItem("Sub-Site Col", showSubSiteCol, { showSubSiteCol = it }, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth()) {
          PdfToggleItem("Mode Col", showModeCol, { showModeCol = it }, Modifier.weight(1f))
          PdfToggleItem("Running Baaki", showRunningBaaki, { showRunningBaaki = it }, Modifier.weight(1f))
        }
      }

      Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("${filteredEntries.size} entries ready", style = MaterialTheme.typography.titleSmall)
          Text("Diya: ${formatInr(previewPaid)}", style = SiteKhataMonoStyles.monoMd, color = MaterialTheme.extendedColors.cashOut)
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = { onExportCsv(filteredEntries, headline.ifBlank { "Report" }) },
          enabled = filteredEntries.isNotEmpty() && !isBusy,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
          Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Excel CSV", maxLines = 1)
        }
        Button(
          onClick = {
            val subtitle = listOfNotNull(
              "Period: $periodText",
              partyFilter.takeIf { it.isNotBlank() }?.let { "Party: $it" },
              catFilter.takeIf { it.isNotBlank() }?.let { "Category: $it" },
              modeFilter.takeIf { it != "ALL" }?.let { "Mode: $it" },
            ).joinToString(" | ")
            val cfg = PdfExportConfig(
              headline = headline.trim().ifEmpty { defaultHeadline() },
              filterSubtitle = subtitle,
              meta = PdfProjectMeta(
                gaavSite = gaavSite.trim(),
                estimatedCost = estimatedCost.trim(),
                ekunAmount = ekunText.toLongOrNull() ?: 0L,
                yojanaLevel = yojanaLevel,
                yojanaName = yojanaName.trim(),
                workName = workName.trim(),
                workDetail = workDetail.trim(),
                tollPercent = tollText.toDoubleOrNull() ?: 0.0,
                mistriName = mistriName.trim(),
                workMode = workMode,
              ),
              showMarathiBox = showMarathiBox,
              showSummaryCards = showSummaryCards,
              showCashOnline = showCashOnline,
              showSubSiteCol = showSubSiteCol,
              showModeCol = showModeCol,
              showRunningBaaki = showRunningBaaki,
              siteObj = siteObj,
              subSitesForSite = siteSubs,
              selectedSubSite = subObj,
              isPartyFiltered = partyFilter.isNotBlank(),
              isCategoryFiltered = catFilter.isNotBlank(),
            )
            onGeneratePdf(cfg, filteredEntries, siteId, subSiteId)
          },
          enabled = filteredEntries.isNotEmpty() && !isBusy,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.extendedColors.success, contentColor = MaterialTheme.extendedColors.onSuccess),
          modifier = Modifier.weight(1.3f).heightIn(min = 48.dp),
        ) {
          if (isBusy) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.extendedColors.onSuccess, strokeWidth = 2.dp)
          } else {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share A4 PDF", maxLines = 1)
          }
        }
      }
    }
  }

  if (showCustomDate) {
    val rangeState = rememberDateRangePickerState()
    AlertDialog(
      onDismissRequest = { showCustomDate = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      confirmButton = {
        TextButton(
          onClick = {
            rangeState.selectedStartDateMillis?.let { sUtc ->
              val (s, e) = utcPickerMillisToLocalDayRange(sUtc, rangeState.selectedEndDateMillis)
              fromMillis = s; toMillis = e
            }
            showCustomDate = false
          },
          enabled = rangeState.selectedStartDateMillis != null,
        ) { Text("Apply") }
      },
      dismissButton = { TextButton(onClick = { showCustomDate = false }) { Text("Cancel") } },
      text = { DateRangePicker(state = rangeState, modifier = Modifier.height(420.dp)) },
    )
  }
}

@Composable
private fun PdfToggleItem(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
  Row(modifier = modifier.clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
    Checkbox(checked = checked, onCheckedChange = onChange)
    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
fun siteKhataTextFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
  )