package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.QUICK_PICK_CATEGORIES
import com.example.data.Site
import com.example.data.formatInr
import com.example.ui.components.HeaderIconButton
import com.example.ui.components.SiteChipPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.siteKhataTextFieldColors
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.compressUriToBase64
import com.example.util.decodeBase64ToBitmap

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddHisabEntryScreen(
  activeSite: Site?,
  initialCategory: String?,
  isSubmitting: Boolean,
  onBackClick: () -> Unit,
  onSwitchSiteClick: () -> Unit,
  onSaveEntry: (
    site: Site,
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    receiptImageBase64: String,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedCategory by remember(initialCategory) {
    mutableStateOf(
      initialCategory?.takeIf { it in DEFAULT_CATEGORIES } ?: DEFAULT_CATEGORIES.first()
    )
  }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var partyText by remember { mutableStateOf("") }
  var detailText by remember { mutableStateOf("") }
  var billText by remember { mutableStateOf("") }
  var paidText by remember { mutableStateOf("") }
  var receiptBase64 by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }
  var savedSuccessBanner by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        val compressed = compressUriToBase64(context, uri)
        if (compressed != null) {
          receiptBase64 = compressed
          validationError = null
        } else {
          validationError = "Photo bahut badi hai, kripya koi aur screenshot chunein."
        }
      }
    }

  val previewBitmap = remember(receiptBase64) { decodeBase64ToBitmap(receiptBase64) }

  val billAmount = billText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
  val rawPaidAmount = paidText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
  val effectivePaidAmount = rawPaidAmount.coerceAtMost(billAmount)
  val autoBaaki = maxOf(0L, billAmount - effectivePaidAmount)
  val isFullyPaid = billAmount > 0L && autoBaaki == 0L

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).imePadding(),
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
            HeaderIconButton(
              icon = Icons.AutoMirrored.Outlined.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              onClick = onBackClick,
              testTag = "add_entry_back_button",
            )
            Column {
              Text(
                text = stringResource(R.string.add_entry_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
              Text(
                text = stringResource(R.string.add_entry_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
          }

          SiteChipPill(
            label = activeSite?.shortCode ?: "Site",
            icon = Icons.Outlined.Apartment,
            onClick = onSwitchSiteClick,
            testTag = "add_entry_site_chip",
          )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    }

    Box(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.add_entry_step_category),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QUICK_PICK_CATEGORIES.forEach { (fullValue, shortLabel) ->
              val selected = selectedCategory == fullValue
              Surface(
                onClick = {
                  selectedCategory = fullValue
                  savedSuccessBanner = false
                },
                shape = CircleShape,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surfaceContainerLowest,
                border =
                  if (selected) null
                  else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("quick_cat_$shortLabel"),
              ) {
                Text(
                  text = shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
              }
            }
          }

          ExposedDropdownMenuBox(
            expanded = dropdownExpanded,
            onExpandedChange = { dropdownExpanded = it },
          ) {
            OutlinedTextField(
              value = selectedCategory,
              onValueChange = {},
              readOnly = true,
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                  .testTag("category_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = dropdownExpanded,
              onDismissRequest = { dropdownExpanded = false },
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
              DEFAULT_CATEGORIES.forEach { cat ->
                DropdownMenuItem(
                  text = { Text(cat, style = MaterialTheme.typography.bodyMedium) },
                  onClick = {
                    selectedCategory = cat
                    dropdownExpanded = false
                    savedSuccessBanner = false
                  },
                )
              }
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.add_entry_step_party),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
              value = partyText,
              onValueChange = {
                partyText = it.take(80)
                validationError = null
                savedSuccessBanner = false
              },
              placeholder = { Text(stringResource(R.string.add_entry_party_hint)) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("party_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.add_entry_detail_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedTextField(
                value = detailText,
                onValueChange = {
                  detailText = it.take(200)
                  savedSuccessBanner = false
                },
                placeholder = { Text(stringResource(R.string.add_entry_detail_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = siteKhataTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("detail_input"),
              )
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.add_entry_step_amounts),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = stringResource(R.string.add_entry_total_bill),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                  value = billText,
                  onValueChange = { raw ->
                    billText = raw.filter { it.isDigit() }.take(9)
                    validationError = null
                    savedSuccessBanner = false
                  },
                  placeholder = { Text("10000", style = SiteKhataMonoStyles.monoMd) },
                  textStyle = SiteKhataMonoStyles.monoMd,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors = siteKhataTextFieldColors(),
                  modifier = Modifier.fillMaxWidth().testTag("bill_amount_input"),
                )
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = stringResource(R.string.add_entry_kitna_diya),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                  value = paidText,
                  onValueChange = { raw ->
                    paidText = raw.filter { it.isDigit() }.take(9)
                    validationError = null
                    savedSuccessBanner = false
                  },
                  placeholder = { Text("0", style = SiteKhataMonoStyles.monoMd) },
                  textStyle = SiteKhataMonoStyles.monoMd,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors = siteKhataTextFieldColors(),
                  modifier = Modifier.fillMaxWidth().testTag("paid_amount_input"),
                )
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                onClick = { paidText = "0" },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("fill_zero_chip"),
              ) {
                Text(
                  text = stringResource(R.string.chip_zero_paid),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
              Surface(
                onClick = { paidText = billAmount.toString() },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("fill_full_chip"),
              ) {
                Text(
                  text = stringResource(R.string.chip_full_paid),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().testTag("live_baaki_box"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.label_auto_baaki),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = formatInr(autoBaaki),
                    style = SiteKhataMonoStyles.headlineLg,
                    color =
                      if (isFullyPaid) MaterialTheme.extendedColors.success
                      else MaterialTheme.colorScheme.primary,
                  )
                }
                StatusBadge(
                  text =
                    if (isFullyPaid) stringResource(R.string.badge_paid)
                    else stringResource(R.string.badge_baaki_hai),
                  isPending = !isFullyPaid,
                )
              }
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "Payment Screenshot / Bill Photo",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Optional · Bina photo ke bhi entry save hogi",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (previewBitmap != null) {
                TextButton(onClick = { receiptBase64 = "" }) {
                  Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Hatayein")
                }
              }
            }

            if (previewBitmap != null) {
              Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Payment Screenshot",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(12.dp)),
              )
            }

            OutlinedButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(
                imageVector = Icons.Outlined.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text =
                  if (previewBitmap == null) "Gallery se Screenshot / Photo Chunein"
                  else "Photo Badlein (Change Photo)",
              )
            }
          }
        }

        if (validationError != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        AnimatedVisibility(visible = savedSuccessBanner) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.extendedColors.successContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.extendedColors.onSuccessContainer,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "Hisab saved! ${activeSite?.name ?: "Site"} ledger updated.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.extendedColors.onSuccessContainer,
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 16.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Button(
            onClick = {
              when {
                activeSite == null -> validationError = "Please create or choose a site first."
                billAmount <= 0L -> validationError = "Total Bill ₹0 se zyada hona chahiye."
                else -> {
                  validationError = null
                  savedSuccessBanner = true
                  onSaveEntry(
                    activeSite,
                    selectedCategory,
                    partyText.trim().ifEmpty { "Supplier" },
                    detailText.trim(),
                    billAmount,
                    effectivePaidAmount,
                    receiptBase64,
                  )
                }
              }
            },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(8.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = 600.dp)
                .heightIn(min = 48.dp)
                .testTag("save_hisab_button"),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.action_save_hisab),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}
