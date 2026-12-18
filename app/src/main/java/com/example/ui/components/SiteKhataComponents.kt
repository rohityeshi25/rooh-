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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Foundation
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.data.CUSTOM_CATEGORY_OPTION
import com.example.data.CategorySummary
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.HisabEntry
import com.example.data.PAYMENT_MODES
import com.example.data.SITE_ICON_TYPES
import com.example.data.Site
import com.example.data.formatFullDateTime
import com.example.data.formatInr
import com.example.data.formatPaymentMode
import com.example.data.normalizePaymentMode
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.compressUriToBase64
import com.example.util.decodeBase64ToBitmap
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
    modifier =
      modifier
        .size(38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(MaterialTheme.extendedColors.success),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = MaterialTheme.extendedColors.onSuccess,
      modifier = Modifier.size(20.dp),
    )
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
    if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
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
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = textCol,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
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
    if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
    else MaterialTheme.colorScheme.outlineVariant
  val tint = if (onDarkHeader) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(40.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(bg)
        .border(1.dp, borderCol, RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
fun StatusBadge(
  text: String,
  isPending: Boolean,
  modifier: Modifier = Modifier,
  showIcon: Boolean = true,
) {
  val ext = MaterialTheme.extendedColors
  val containerColor = if (isPending) ext.warningContainer else ext.successContainer
  val contentColor = if (isPending) ext.onWarningContainer else ext.onSuccessContainer
  val icon = if (isPending) Icons.Outlined.Schedule else Icons.Outlined.CheckCircle

  Surface(
    shape = CircleShape,
    color = containerColor,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (showIcon) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        softWrap = false,
      )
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
  val containerColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceContainerLowest
  val contentColor =
    if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurfaceVariant
  val border =
    if (selected) null
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = containerColor,
    border = border,
    modifier = modifier.heightIn(min = 36.dp).testTag(testTag),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentModeSelectorRow(
  selectedMode: String,
  onSelectMode: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalized = normalizePaymentMode(selectedMode)
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = "Payment Mode",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      PAYMENT_MODES.forEach { (code, label) ->
        val selected = normalized == code
        Surface(
          onClick = { onSelectMode(code) },
          shape = CircleShape,
          color =
            if (selected) MaterialTheme.extendedColors.success
            else MaterialTheme.colorScheme.surfaceContainerLow,
          border =
            if (selected) null
            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
fun ZoomableReceiptDialog(
  bitmap: Bitmap,
  onDismiss: () -> Unit,
) {
  var scale by remember { mutableStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.96f)),
    ) {
      // Pinch-to-zoom + Pan + Double-tap zoom Image
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Zoomable Receipt Photo",
        contentScale = ContentScale.Fit,
        modifier =
          Modifier.fillMaxSize()
            .pointerInput(Unit) {
              detectTapGestures(
                onDoubleTap = {
                  if (scale > 1.2f) {
                    scale = 1f
                    offset = Offset.Zero
                  } else {
                    scale = 2.6f
                  }
                }
              )
            }
            .pointerInput(Unit) {
              detectTransformGestures { _, pan, zoom, _ ->
                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                scale = nextScale
                if (nextScale <= 1.02f) {
                  offset = Offset.Zero
                } else {
                  val limit = (nextScale - 1f) * 650f
                  offset =
                    Offset(
                      x = (offset.x + pan.x).coerceIn(-limit, limit),
                      y = (offset.y + pan.y).coerceIn(-limit, limit),
                    )
                }
              }
            }
            .graphicsLayer(
              scaleX = scale,
              scaleY = scale,
              translationX = offset.x,
              translationY = offset.y,
            ),
      )

      // Top Header Bar
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Receipt / Bill Photo",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          Text(
            text = "Pinch ya double-tap se zoom karein",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "Band Karein",
            tint = Color.White,
          )
        }
      }

      // Bottom Zoom Controls
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 20.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(
          onClick = {
            scale = (scale - 0.5f).coerceAtLeast(1f)
            if (scale <= 1.02f) offset = Offset.Zero
          },
          modifier = Modifier.size(36.dp),
        ) {
          Icon(Icons.Outlined.Remove, contentDescription = "Zoom Out", tint = Color.White)
        }
        TextButton(
          onClick = {
            scale = 1f
            offset = Offset.Zero
          },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = "${(scale * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
          )
        }
        IconButton(
          onClick = { scale = (scale + 0.5f).coerceAtMost(5f) },
          modifier = Modifier.size(36.dp),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = "Zoom In", tint = Color.White)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryDetailBottomSheet(
  entry: HisabEntry,
  onDismiss: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onLoadReceipt: (entryId: String, inlineFallback: String, onResult: (String?) -> Unit) -> Unit,
  onOpenFullScreenPhoto: (Bitmap) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val ext = MaterialTheme.extendedColors
  val isPaymentOnly = entry.entryType == "PAYMENT"
  val entryBaaki = entry.baakiAmount
  val statusLabel =
    when {
      isPaymentOnly -> "Direct Payment"
      entryBaaki == 0L -> "Full Paid"
      entry.paidAmount > 0L -> "Part Paid"
      else -> "Baaki Hai"
    }

  var loadedBase64 by remember(entry.id) { mutableStateOf<String?>(null) }
  var isLoadingPhoto by remember(entry.id) { mutableStateOf(false) }
  var receiptBmp by remember(entry.id) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(entry.id, entry.hasReceipt, entry.receiptImageBase64) {
    if (entry.hasAnyReceipt) {
      isLoadingPhoto = true
      onLoadReceipt(entry.id, entry.receiptImageBase64) { base64 ->
        loadedBase64 = base64
        isLoadingPhoto = false
      }
    } else {
      loadedBase64 = null
      receiptBmp = null
    }
  }

  LaunchedEffect(loadedBase64) {
    receiptBmp = decodeBase64ToBitmap(loadedBase64)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = entry.category,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${entry.siteName} \u00B7 ${formatFullDateTime(entry.entryTimeMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(
          text = statusLabel,
          isPending = !isPaymentOnly && entryBaaki > 0L,
        )
      }

      // 3-Stat Financial Summary
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Total Bill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(formatInr(entry.billAmount), style = SiteKhataMonoStyles.monoMd, color = MaterialTheme.colorScheme.onSurface)
          }
          VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Kitna Diya", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(formatInr(entry.paidAmount), style = SiteKhataMonoStyles.monoMd, color = ext.cashOut)
          }
          VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp))
          Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text("Baaki", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
              text = formatInr(entryBaaki),
              style = SiteKhataMonoStyles.monoMd,
              color = if (entryBaaki > 0L) ext.warning else ext.success,
            )
          }
        }
      }

      // Metadata Details Box
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DetailMetaRow(label = "Party / Person", value = entry.party)
          DetailMetaRow(label = "Site", value = entry.siteName)
          DetailMetaRow(
            label = "Payment Mode",
            value = if (isPaymentOnly || entry.paidAmount > 0L) formatPaymentMode(entry.paymentMode) else "-",
          )
          DetailMetaRow(
            label = "Detail / Note",
            value = entry.detail.ifBlank { "Koi extra note nahi" },
          )
        }
      }

      // Attached Photo Preview (Tap to Zoom)
      if (entry.hasAnyReceipt) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Attached Screenshot / Bill Photo",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          when {
            isLoadingPhoto -> {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.primary)
              }
            }
            receiptBmp != null -> {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { onOpenFullScreenPhoto(receiptBmp!!) },
              ) {
                Image(
                  bitmap = receiptBmp!!.asImageBitmap(),
                  contentDescription = "Receipt Preview",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Surface(
                  shape = CircleShape,
                  color = Color.Black.copy(alpha = 0.72f),
                  modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                      text = "Tap to Zoom",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
            }
            else -> {
              Text(
                text = "Photo load nahi ho saki.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Edit & Delete Actions
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onEditClick,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        ) {
          Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Edit Karein", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
          onClick = onDeleteClick,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
          modifier = Modifier.heightIn(min = 48.dp),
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
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(end = 12.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
          text = stringResource(R.string.new_site_sheet_title),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_new_site_sheet"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = siteName,
        onValueChange = {
          siteName = it.take(80)
          validationError = null
        },
        label = { Text(stringResource(R.string.new_site_name_label)) },
        placeholder = { Text(stringResource(R.string.new_site_name_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("new_site_name_input"),
      )

      OutlinedTextField(
        value = shortCode,
        onValueChange = { shortCode = it.take(24) },
        label = { Text(stringResource(R.string.new_site_code_label)) },
        placeholder = { Text(stringResource(R.string.new_site_code_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("new_site_code_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.new_site_icon_label),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SITE_ICON_TYPES.forEach { (key, label) ->
            val selected = selectedIcon == key
            Surface(
              onClick = { selectedIcon = key },
              shape = CircleShape,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerLow,
              border =
                if (selected) null
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.testTag("site_icon_option_$key"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = siteIconVector(key),
                  contentDescription = null,
                  tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }

      if (validationError != null) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          if (siteName.trim().isEmpty()) {
            validationError = "Please enter a site name."
          } else {
            val resolvedCode = shortCode.trim().ifEmpty {
              siteName.trim().split(" ").firstOrNull().orEmpty().ifEmpty { siteName.trim() }
            }
            onCreateSite(siteName.trim(), resolvedCode, selectedIcon)
          }
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(10.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.extendedColors.success,
            contentColor = MaterialTheme.extendedColors.onSuccess,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_new_site_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.extendedColors.onSuccess,
            strokeWidth = 2.dp,
          )
        } else {
          Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_create_site),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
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
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Site Chunein",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (includeAllSitesOption) {
        val isSelected = selectedSiteId == null
        Surface(
          onClick = {
            onSelectSite(null)
            onDismiss()
          },
          shape = RoundedCornerShape(12.dp),
          color =
            if (isSelected) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerLowest,
          border =
            BorderStroke(
              1.dp,
              if (isSelected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant,
            ),
          modifier = Modifier.fillMaxWidth().testTag("picker_site_all"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Construction,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "All Sites (Sabhi)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = MaterialTheme.extendedColors.success,
              )
            }
          }
        }
      }

      sites.forEach { site ->
        val isSelected = selectedSiteId == site.id
        Surface(
          onClick = {
            onSelectSite(site.id)
            onDismiss()
          },
          shape = RoundedCornerShape(12.dp),
          color =
            if (isSelected) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerLowest,
          border =
            BorderStroke(
              1.dp,
              if (isSelected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant,
            ),
          modifier = Modifier.fillMaxWidth().testTag("picker_site_${site.id}"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = siteIconVector(site.iconType),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = site.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (site.shortCode != site.name) {
                  Text(
                    text = "Code: ${site.shortCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = MaterialTheme.extendedColors.success,
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OutlinedButton(
        onClick = {
          onDismiss()
          onCreateNewSiteClick()
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("picker_add_new_site"),
      ) {
        Icon(
          imageVector = Icons.Outlined.AddBusiness,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_new_site),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayBaakiBottomSheet(
  category: CategorySummary,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirmPayment: (
    amount: Long,
    party: String,
    note: String,
    paymentMode: String,
    receiptBase64: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var amountText by remember(category.categoryName) { mutableStateOf(category.baaki.toString()) }
  var partyText by remember(category.categoryName) { mutableStateOf(category.lastParty) }
  var noteText by remember(category.categoryName) { mutableStateOf("") }
  var paymentMode by remember { mutableStateOf("CASH") }
  var receiptBase64 by remember { mutableStateOf("") }
  var isCompressing by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        scope.launch {
          isCompressing = true
          val encoded = compressUriToBase64(context, uri)
          isCompressing = false
          if (encoded != null) {
            receiptBase64 = encoded
            validationError = null
          } else {
            validationError = "Photo decode nahi ho saki, kripya koi aur image chunein."
          }
        }
      }
    }

  var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(receiptBase64) {
    previewBmp = decodeBase64ToBitmap(receiptBase64)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.pay_sheet_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = category.categoryName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_pay_sheet"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.pay_current_baaki),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatInr(category.baaki),
            style = SiteKhataMonoStyles.monoMd,
            color = MaterialTheme.extendedColors.warning,
          )
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { raw ->
          amountText = raw.filter { it.isDigit() }.take(10)
          validationError = null
        },
        label = { Text(stringResource(R.string.pay_amount_label)) },
        placeholder = { Text(stringResource(R.string.pay_amount_hint)) },
        textStyle = SiteKhataMonoStyles.monoMd,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("pay_amount_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val halfBaaki = maxOf(1L, category.baaki / 2L)
        if (category.baaki > 100L) {
          Surface(
            onClick = { amountText = halfBaaki.toString() },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text = "Half (${formatInr(halfBaaki)})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
        Surface(
          onClick = { amountText = category.baaki.toString() },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text(
            text = "Full (${formatInr(category.baaki)})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      PaymentModeSelectorRow(
        selectedMode = paymentMode,
        onSelectMode = { paymentMode = it },
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = partyText,
          onValueChange = { partyText = it.take(80) },
          label = { Text(stringResource(R.string.pay_party_label)) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.weight(1f).testTag("pay_party_input"),
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it.take(200) },
          label = { Text(stringResource(R.string.pay_note_label)) },
          placeholder = { Text("Optional note") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.weight(1f).testTag("pay_note_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        OutlinedButton(
          onClick = {
            photoLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = !isCompressing && !isSubmitting,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              when {
                isCompressing -> "Photo tayyar ho rahi hai..."
                previewBmp != null -> "Screenshot Badlein"
                else -> "Payment Screenshot (Optional)"
              },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (previewBmp != null) {
          Spacer(Modifier.width(8.dp))
          TextButton(onClick = { receiptBase64 = "" }) {
            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Hatayein", maxLines = 1, softWrap = false)
          }
        }
      }

      if (previewBmp != null) {
        Image(
          bitmap = previewBmp!!.asImageBitmap(),
          contentDescription = "Payment Screenshot",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(12.dp)),
        )
      }

      if (validationError != null) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          val amt = amountText.toLongOrNull() ?: 0L
          if (amt <= 0L) {
            validationError = "Please enter an amount greater than \u20B90."
          } else {
            onConfirmPayment(
              amt,
              partyText.trim().ifEmpty { "Payment Settled" },
              noteText.trim().ifEmpty { "Baaki payment" },
              paymentMode,
              receiptBase64,
            )
          }
        },
        enabled = !isSubmitting && !isCompressing,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.extendedColors.success,
            contentColor = MaterialTheme.extendedColors.onSuccess,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("confirm_pay_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.extendedColors.onSuccess,
            strokeWidth = 2.dp,
          )
        } else {
          Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_save_payment),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEntryBottomSheet(
  entry: HisabEntry,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSaveEdit: (
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    paymentMode: String,
    newReceiptBase64: String?,
    removeReceipt: Boolean,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isBill = entry.entryType == "BILL"
  val isKnownCategory = entry.category in DEFAULT_CATEGORIES
  var selectedDropdownCat by remember(entry.id) {
    mutableStateOf(if (isKnownCategory) entry.category else CUSTOM_CATEGORY_OPTION)
  }
  var customCategoryText by remember(entry.id) {
    mutableStateOf(if (isKnownCategory) "" else entry.category)
  }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var partyText by remember(entry.id) { mutableStateOf(entry.party) }
  var detailText by remember(entry.id) { mutableStateOf(entry.detail) }
  var billText by remember(entry.id) { mutableStateOf(entry.billAmount.toString()) }
  var paidText by remember(entry.id) { mutableStateOf(entry.paidAmount.toString()) }
  var paymentMode by remember(entry.id) { mutableStateOf(normalizePaymentMode(entry.paymentMode)) }
  var newReceiptBase64 by remember(entry.id) { mutableStateOf<String?>(null) }
  var removeReceipt by remember(entry.id) { mutableStateOf(false) }
  var isCompressing by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        scope.launch {
          isCompressing = true
          val encoded = compressUriToBase64(context, uri)
          isCompressing = false
          if (encoded != null) {
            newReceiptBase64 = encoded
            removeReceipt = false
            validationError = null
          } else {
            validationError = "Photo decode nahi ho saki, koi aur image chunein."
          }
        }
      }
    }

  var newPreviewBmp by remember(entry.id) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(newReceiptBase64) {
    newPreviewBmp = decodeBase64ToBitmap(newReceiptBase64)
  }

  val hasEffectiveReceipt = (!removeReceipt && entry.hasAnyReceipt) || !newReceiptBase64.isNullOrBlank()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Entry Sudharein (Edit)",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
        }
      }

      ExposedDropdownMenuBox(
        expanded = dropdownExpanded,
        onExpandedChange = { dropdownExpanded = it },
      ) {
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
        ExposedDropdownMenu(
          expanded = dropdownExpanded,
          onDismissRequest = { dropdownExpanded = false },
          containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
          (DEFAULT_CATEGORIES + CUSTOM_CATEGORY_OPTION).forEach { cat ->
            DropdownMenuItem(
              text = { Text(cat, style = MaterialTheme.typography.bodyMedium) },
              onClick = {
                selectedDropdownCat = cat
                dropdownExpanded = false
              },
            )
          }
        }
      }

      if (selectedDropdownCat == CUSTOM_CATEGORY_OPTION) {
        OutlinedTextField(
          value = customCategoryText,
          onValueChange = { customCategoryText = it.take(80) },
          label = { Text("Custom Kaam / Material Naam") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      OutlinedTextField(
        value = partyText,
        onValueChange = { partyText = it.take(80) },
        label = { Text("Party / Naam") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = detailText,
        onValueChange = { detailText = it.take(200) },
        label = { Text("Detail (Trip, Bora, Din)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = siteKhataTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )

      if (isBill) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = billText,
            onValueChange = { billText = it.filter { c -> c.isDigit() }.take(9) },
            label = { Text("Total Bill (\u20B9)") },
            textStyle = SiteKhataMonoStyles.monoMd,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = siteKhataTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = paidText,
            onValueChange = { paidText = it.filter { c -> c.isDigit() }.take(9) },
            label = { Text("Kitna Diya (\u20B9)") },
            textStyle = SiteKhataMonoStyles.monoMd,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = siteKhataTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        OutlinedTextField(
          value = paidText,
          onValueChange = { paidText = it.filter { c -> c.isDigit() }.take(9) },
          label = { Text("Diya Amount (\u20B9)") },
          textStyle = SiteKhataMonoStyles.monoMd,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = siteKhataTextFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      PaymentModeSelectorRow(
        selectedMode = paymentMode,
        onSelectMode = { paymentMode = it },
      )

      // Optional Photo Add / Replace / Remove
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        OutlinedButton(
          onClick = {
            photoLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = !isCompressing && !isSubmitting,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              when {
                isCompressing -> "Photo tayyar ho rahi hai..."
                hasEffectiveReceipt -> "Photo Badlein"
                else -> "Photo / Screenshot Jodein"
              },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (hasEffectiveReceipt) {
          Spacer(Modifier.width(8.dp))
          TextButton(
            onClick = {
              newReceiptBase64 = null
              removeReceipt = true
            }
          ) {
            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Hatayein", maxLines = 1, softWrap = false)
          }
        }
      }

      if (newPreviewBmp != null) {
        Image(
          bitmap = newPreviewBmp!!.asImageBitmap(),
          contentDescription = "Updated Receipt",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)),
        )
      }

      if (validationError != null) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          val resolvedCat =
            if (selectedDropdownCat == CUSTOM_CATEGORY_OPTION) customCategoryText.trim()
            else selectedDropdownCat
          val bAmt = billText.toLongOrNull() ?: 0L
          val pAmt = paidText.toLongOrNull() ?: 0L
          when {
            resolvedCat.isEmpty() -> validationError = "Category naam khali nahi ho sakta."
            isBill && bAmt <= 0L -> validationError = "Total Bill \u20B90 se zyada hona chahiye."
            !isBill && pAmt <= 0L -> validationError = "Payment amount \u20B90 se zyada hona chahiye."
            else -> {
              onSaveEdit(
                resolvedCat,
                partyText.trim().ifEmpty { "Supplier" },
                detailText.trim(),
                bAmt,
                if (isBill) pAmt.coerceAtMost(bAmt) else pAmt,
                paymentMode,
                newReceiptBase64,
                removeReceipt,
              )
            }
          }
        },
        enabled = !isSubmitting && !isCompressing,
        shape = RoundedCornerShape(10.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.extendedColors.success,
            contentColor = MaterialTheme.extendedColors.onSuccess,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.extendedColors.onSuccess, strokeWidth = 2.dp)
        } else {
          Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Changes Save Karein", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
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