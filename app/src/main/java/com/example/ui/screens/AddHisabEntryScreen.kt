package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CUSTOM_CATEGORY_OPTION
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.QUICK_PICK_CATEGORIES
import com.example.data.Site
import com.example.data.SubSite
import com.example.data.formatInr
import com.example.ui.components.HeaderIconButton
import com.example.ui.components.PaymentModeSelectorRow
import com.example.ui.components.SiteChipPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.siteKhataTextFieldColors
import com.example.ui.theme.SiteKhataMonoStyles
import com.example.ui.theme.extendedColors
import com.example.util.compressUriToBase64
import com.example.util.decodeBase64ToBitmap
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddHisabEntryScreen(
  activeSite: Site?,
  subSites: List<SubSite>,
  initialSubSiteId: String?,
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
    paymentMode: String,
    receiptImageBase64: String,
    entryTimeMillis: Long,
    subSiteId: String?,
    subSiteName: String?,
    onFailed: (String) -> Unit,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var selectedDropdownCategory by remember(initialCategory) {
    mutableStateOf(
      when {
        initialCategory == null -> DEFAULT_CATEGORIES.first()
        initialCategory in DEFAULT_CATEGORIES -> initialCategory
        else -> CUSTOM_CATEGORY_OPTION
      }
    )
  }
  var customCategoryText by remember(initialCategory) {
    mutableStateOf(
      if (initialCategory != null && initialCategory !in DEFAULT_CATEGORIES) initialCategory else ""
    )
  }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var partyText by remember { mutableStateOf("") }
  var detailText by remember { mutableStateOf("") }
  var billText by remember { mutableStateOf("") }
  var paidText by remember { mutableStateOf("") }
  var paymentMode by remember { mutableStateOf("CASH") }
  var receiptBase64 by remember { mutableStateOf("") }
  var entryTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  var selectedSubSiteId by remember(initialSubSiteId) { mutableStateOf(initialSubSiteId) }
  var isSubSiteMenuExpanded by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var isCompressingPhoto by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        scope.launch {
          isCompressingPhoto = true
          val compressed = compressUriToBase64(context, uri)
          isCompressingPhoto = false
          if (compressed != null) {
            receiptBase64 = compressed
            validationError = null
          } else {
            validationError = "Photo decode nahi ho saki, kripya koi aur screenshot chunein."
          }
        }
      }
    }

  var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(receiptBase64) {
    previewBitmap = decodeBase64ToBitmap(receiptBase64)
  }

  val billAmount = billText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
  val rawPaidAmount = paidText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
  val effectivePaidAmount = rawPaidAmount.coerceAtMost(billAmount)
  val autoBaaki = maxOf(0L, billAmount - effectivePaidAmount)
  val isFullyPaid = billAmount > 0L && autoBaaki == 0L

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).imePadding(),
  ) {
    // Deep Navy Banking Header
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
          HeaderIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            onClick = onBackClick,
            onDarkHeader = true,
            testTag = "add_entry_back_button",
          )
          Column {
            Text(
              text = stringResource(R.string.add_entry_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.add_entry_subtitle),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
              maxLines = 1,
            )
          }
        }

        SiteChipPill(
          label = activeSite?.shortCode ?: "Site",
          icon = Icons.Outlined.Apartment,
          onClick = onSwitchSiteClick,
          onDarkHeader = true,
          testTag = "add_entry_site_chip",
        )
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
        if (activeSite != null) {
          ExposedDropdownMenuBox(
            expanded = isSubSiteMenuExpanded,
            onExpandedChange = { isSubSiteMenuExpanded = it },
          ) {
            OutlinedTextField(
              value = subSites.firstOrNull { it.id == selectedSubSiteId }?.name ?: "Main Site / General",
              onValueChange = {},
              readOnly = true,
              label = { Text("Sub-Site") },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = isSubSiteMenuExpanded)
              },
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
              expanded = isSubSiteMenuExpanded,
              onDismissRequest = { isSubSiteMenuExpanded = false },
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
              DropdownMenuItem(
                text = { Text("Main Site / General") },
                onClick = {
                  selectedSubSiteId = null
                  isSubSiteMenuExpanded = false
                },
              )
              subSites.forEach { subSite ->
                DropdownMenuItem(
                  text = { Text(subSite.name) },
                  onClick = {
                    selectedSubSiteId = subSite.id
                    isSubSiteMenuExpanded = false
                  },
                )
              }
            }
          }

          Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("entry_date_selector"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  "Entry Date",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  SimpleDateFormat("EEEE, dd MMM yyyy", Locale.ENGLISH).format(Date(entryTimeMillis)),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = "Choose entry date",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        // Step 1: Category / Role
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
                val selected = selectedDropdownCategory == fullValue
                Surface(
                  onClick = {
                    selectedDropdownCategory = fullValue
                    validationError = null
                  },
                  shape = CircleShape,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  border =
                    if (selected) null
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.testTag("quick_cat_$shortLabel"),
                ) {
                  Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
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
                value = selectedDropdownCategory,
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
                (DEFAULT_CATEGORIES + CUSTOM_CATEGORY_OPTION).forEach { cat ->
                  DropdownMenuItem(
                    text = { Text(cat, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                      selectedDropdownCategory = cat
                      dropdownExpanded = false
                      validationError = null
                    },
                  )
                }
              }
            }

            if (selectedDropdownCategory == CUSTOM_CATEGORY_OPTION) {
              OutlinedTextField(
                value = customCategoryText,
                onValueChange = {
                  customCategoryText = it.take(80)
                  validationError = null
                },
                label = { Text("Naya Kaam / Material Naam Likhein") },
                placeholder = { Text("e.g. Borewell, Security, Solar, Lift") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = siteKhataTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("custom_category_input"),
              )
            }
          }
        }

        // Step 2: Party & Detail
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
                onValueChange = { detailText = it.take(200) },
                placeholder = { Text(stringResource(R.string.add_entry_detail_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = siteKhataTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("detail_input"),
              )
            }
          }
        }

        // Step 3: Amounts & Payment Mode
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
                  maxLines = 1,
                  softWrap = false,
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

        // Step 4: Optional Receipt / Screenshot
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
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Payment Screenshot / Bill Photo",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Optional \u00B7 Auto-compress \u00B7 Bina photo ke bhi save hogi",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (previewBitmap != null) {
                TextButton(
                  onClick = { receiptBase64 = "" },
                  contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                  Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Hatayein", maxLines = 1, softWrap = false)
                }
              }
            }

            if (previewBitmap != null) {
              Image(
                bitmap = previewBitmap!!.asImageBitmap(),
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
              enabled = !isCompressingPhoto && !isSubmitting,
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
                  when {
                    isCompressingPhoto -> "Photo compress ho rahi hai..."
                    previewBitmap == null -> "Gallery se Screenshot / Photo Chunein"
                    else -> "Photo Badlein (Change Photo)"
                  },
                maxLines = 1,
                softWrap = false,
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

        Spacer(Modifier.height(12.dp))
      }
    }

    // Bottom Verified Save CTA
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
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
              val finalCategory =
                if (selectedDropdownCategory == CUSTOM_CATEGORY_OPTION) {
                  customCategoryText.trim()
                } else {
                  selectedDropdownCategory
                }
              when {
                activeSite == null -> validationError = "Please create or choose a site first."
                finalCategory.isEmpty() -> validationError = "Kripya kaam ya material ka naam likhein."
                billAmount <= 0L -> validationError = "Total Bill \u20B90 se zyada hona chahiye."
                else -> {
                  validationError = null
                  onSaveEntry(
                    activeSite,
                    finalCategory,
                    partyText.trim().ifEmpty { "Supplier" },
                    detailText.trim(),
                    billAmount,
                    effectivePaidAmount,
                    paymentMode,
                    receiptBase64,
                    entryTimeMillis,
                    selectedSubSiteId,
                    subSites.firstOrNull { it.id == selectedSubSiteId }?.name,
                  ) { err ->
                    validationError = err
                  }
                }
              }
            },
            enabled = !isSubmitting && !isCompressingPhoto,
            shape = RoundedCornerShape(10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.extendedColors.success,
                contentColor = MaterialTheme.extendedColors.onSuccess,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = 600.dp)
                .heightIn(min = 50.dp)
                .testTag("save_hisab_button"),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.extendedColors.onSuccess,
                strokeWidth = 2.dp,
              )
              Spacer(Modifier.width(10.dp))
              Text("Saving to Ledger...", style = MaterialTheme.typography.labelLarge)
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

  if (showDatePicker) {
    val selectedDateMillis = remember(entryTimeMillis) { localDateToUtcPickerMillis(entryTimeMillis) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { pickerMillis ->
              val selectedEntryMillis = entryTimeForPickerDate(pickerMillis)
              val selectedDay = Calendar.getInstance().apply {
                timeInMillis = selectedEntryMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }.timeInMillis
              val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }.timeInMillis
              if (selectedDay <= today) {
                entryTimeMillis = selectedEntryMillis
                validationError = null
              } else {
                validationError = "Entry date cannot be in the future."
              }
            }
            showDatePicker = false
          }
        ) { Text("Select date") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

private fun localDateToUtcPickerMillis(localMillis: Long): Long {
  val local = Calendar.getInstance().apply { timeInMillis = localMillis }
  return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
  }.timeInMillis
}

private fun entryTimeForPickerDate(pickerMillis: Long): Long {
  val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = pickerMillis }
  val now = Calendar.getInstance()
  return Calendar.getInstance().apply {
    set(Calendar.YEAR, picked.get(Calendar.YEAR))
    set(Calendar.MONTH, picked.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, picked.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
    set(Calendar.MINUTE, now.get(Calendar.MINUTE))
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}