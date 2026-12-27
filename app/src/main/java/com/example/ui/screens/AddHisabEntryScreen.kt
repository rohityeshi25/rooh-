@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ALL_UNITS
import com.example.data.CUSTOM_CATEGORY_OPTION
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.QUICK_PICK_CATEGORIES
import com.example.data.Site
import com.example.data.SubSite
import com.example.data.getUnitConfig
import com.example.ui.components.HeaderIconButton
import com.example.ui.components.PartyAutoSuggestChips
import com.example.ui.components.PaymentModeSelectorRow
import com.example.ui.components.SiteChipPill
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

@Composable
fun AddHisabEntryScreen(
  activeSite: Site?,
  subSites: List<SubSite>,
  allParties: List<String>,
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
    quantity: Double?,
    unit: String,
    note: String,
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

  // Starts EMPTY so client never accidentally saves Reti
  var selectedDropdownCategory by remember(initialCategory) {
    mutableStateOf(
      when {
        initialCategory.isNullOrBlank() -> ""
        initialCategory in DEFAULT_CATEGORIES -> initialCategory
        else -> CUSTOM_CATEGORY_OPTION
      }
    )
  }
  var customCategoryText by remember(initialCategory) {
    mutableStateOf(if (!initialCategory.isNullOrBlank() && initialCategory !in DEFAULT_CATEGORIES) initialCategory else "")
  }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var qtyText by remember { mutableStateOf("") }
  var unitText by remember(initialCategory) { mutableStateOf(if (!initialCategory.isNullOrBlank()) getUnitConfig(initialCategory).def else "") }
  var unitExpanded by remember { mutableStateOf(false) }
  var partyText by remember { mutableStateOf("") }
  var noteText by remember { mutableStateOf("") }
  var paidText by remember { mutableStateOf("") }
  var paymentMode by remember { mutableStateOf("CASH") }
  var receiptBase64 by remember { mutableStateOf("") }
  var entryTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  var selectedSubSiteId by remember(initialSubSiteId) { mutableStateOf(initialSubSiteId) }
  var isSubSiteMenuExpanded by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var isCompressingPhoto by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressingPhoto = true
        val compressed = compressUriToBase64(context, uri)
        isCompressingPhoto = false
        if (compressed != null) { receiptBase64 = compressed; validationError = null }
        else validationError = "Photo decode nahi ho saki, koi aur image chunein."
      }
    }
  }

  var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(receiptBase64) { previewBitmap = decodeBase64ToBitmap(receiptBase64) }

  val unitCfg = getUnitConfig(selectedDropdownCategory)
  val unitOptions = remember(selectedDropdownCategory) { (unitCfg.opts + ALL_UNITS).distinct() }

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).imePadding()) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
          HeaderIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.cd_back), onBackClick, "add_entry_back_button", onDarkHeader = true)
          Column {
            Text(stringResource(R.string.add_entry_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
            Text("Fast payment & material entry", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f), maxLines = 1)
          }
        }
        SiteChipPill(activeSite?.shortCode ?: "Site", Icons.Outlined.Apartment, onSwitchSiteClick, "add_entry_site_chip", onDarkHeader = true)
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
      Column(
        modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (activeSite != null) {
          ExposedDropdownMenuBox(expanded = isSubSiteMenuExpanded, onExpandedChange = { isSubSiteMenuExpanded = it }) {
            OutlinedTextField(
              value = subSites.firstOrNull { it.id == selectedSubSiteId }?.name ?: "Main Site / General",
              onValueChange = {},
              readOnly = true,
              label = { Text("Sub-Site") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isSubSiteMenuExpanded) },
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = isSubSiteMenuExpanded, onDismissRequest = { isSubSiteMenuExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
              DropdownMenuItem(text = { Text("Main Site / General") }, onClick = { selectedSubSiteId = null; isSubSiteMenuExpanded = false })
              subSites.forEach { ss -> DropdownMenuItem(text = { Text(ss.name) }, onClick = { selectedSubSiteId = ss.id; isSubSiteMenuExpanded = false }) }
            }
          }

          // Date Row with Aaj / Kal quick chips
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Entry Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(entryTimeMillis)), style = MaterialTheme.typography.titleMedium)
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { entryTimeMillis = System.currentTimeMillis() }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), shape = CircleShape) { Text("Aaj", style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(onClick = { entryTimeMillis = System.currentTimeMillis() - 86_400_000L }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), shape = CircleShape) { Text("Kal", style = MaterialTheme.typography.labelSmall) }
                OutlinedButton(onClick = { showDatePicker = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), shape = CircleShape) {
                  Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick date", modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }

        // Step 1: Category & Auto-Unit
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("1. Category / Work *", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              QUICK_PICK_CATEGORIES.forEach { (fullValue, shortLabel) ->
                val selected = selectedDropdownCategory == fullValue
                Surface(
                  onClick = {
                    selectedDropdownCategory = fullValue
                    unitText = getUnitConfig(fullValue).def
                    validationError = null
                  },
                  shape = CircleShape,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                  border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Text(shortLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
              }
            }

            ExposedDropdownMenuBox(expanded = dropdownExpanded, onExpandedChange = { dropdownExpanded = it }) {
              OutlinedTextField(
                value = selectedDropdownCategory,
                onValueChange = {},
                readOnly = true,
                placeholder = { Text("-- Category / Kaam Chunein --") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                shape = RoundedCornerShape(12.dp),
                colors = siteKhataTextFieldColors(),
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable).testTag("category_dropdown"),
              )
              ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                (DEFAULT_CATEGORIES + CUSTOM_CATEGORY_OPTION).forEach { cat ->
                  DropdownMenuItem(
                    text = { Text(cat, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                      selectedDropdownCategory = cat
                      unitText = getUnitConfig(cat).def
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
                onValueChange = { customCategoryText = it.take(80); validationError = null },
                label = { Text("Custom Kaam / Material Naam *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = siteKhataTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it.filter { c -> c.isDigit() || c == '.' }.take(10) },
                label = { Text("Quantity (Auto-Unit)") },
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
          }
        }

        // Step 2: Party (Auto-Suggest) & Extra Note
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("2. Party / Mistri & Note", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
              value = partyText,
              onValueChange = { partyText = it.take(80); validationError = null },
              label = { Text("Party / Person (Auto-Suggest)") },
              placeholder = { Text("Supplier / Mistri name") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("party_input"),
            )
            PartyAutoSuggestChips(query = partyText, allParties = allParties, onSelectParty = { partyText = it })

            OutlinedTextField(
              value = noteText,
              onValueChange = { noteText = it.take(160) },
              label = { Text("Extra Note (Optional)") },
              placeholder = { Text("e.g. UltraTech, 12mm, etc.") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        // Step 3: Kitna Diya (Blank default, NO Total Bill) & Mode
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("3. Kitna Diya & Payment Mode", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
              value = paidText,
              onValueChange = { raw -> paidText = raw.filter { it.isDigit() }.take(9); validationError = null },
              label = { Text("Kitna Diya (\u20B9) *") },
              placeholder = { Text("Amount likhein", style = SiteKhataMonoStyles.monoMd) },
              textStyle = SiteKhataMonoStyles.monoLg,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = siteKhataTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("paid_amount_input"),
            )
            PaymentModeSelectorRow(selectedMode = paymentMode, onSelectMode = { paymentMode = it })
          }
        }

        // Step 4: Optional Photo
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Receipt / Screenshot (Optional)", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (previewBitmap != null) {
                TextButton(onClick = { receiptBase64 = "" }) {
                  Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Hatayein")
                }
              }
            }
            previewBitmap?.let {
              Image(bitmap = it.asImageBitmap(), contentDescription = "Receipt", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)))
            }
            OutlinedButton(
              onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
              enabled = !isCompressingPhoto && !isSubmitting,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (isCompressingPhoto) "Compressing..." else if (previewBitmap == null) "Gallery se Photo Chunein" else "Photo Badlein", maxLines = 1)
            }
          }
        }

        validationError?.let {
          Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
          }
        }
        Spacer(Modifier.height(10.dp))
      }
    }

    // Bottom Save CTA
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
      Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
          Button(
            onClick = {
              val finalCategory = if (selectedDropdownCategory == CUSTOM_CATEGORY_OPTION) customCategoryText.trim() else selectedDropdownCategory.trim()
              val paidAmt = paidText.toLongOrNull() ?: 0L
              when {
                activeSite == null -> validationError = "Pehle ek Site banayein."
                finalCategory.isEmpty() -> validationError = "Pehle Category / Kaam chunein."
                paidAmt <= 0L -> validationError = "Kitna Diya \u20B90 se zyada hona chahiye."
                else -> {
                  var qStr = qtyText.trim()
                  var uStr = unitText.trim()
                  var nStr = noteText.trim()
                  if (qStr.isEmpty() && Regex("^\\d+(\\.\\d+)?$").matches(nStr)) {
                    qStr = nStr; nStr = ""
                    if (uStr.isEmpty()) uStr = getUnitConfig(selectedDropdownCategory).def
                  }
                  val qVal = qStr.toDoubleOrNull()?.takeIf { it > 0.0 }
                  val qtyLabel = if (qVal != null) "$qStr${if (uStr.isNotBlank()) " $uStr" else ""}" else ""
                  val detailFinal = listOf(qtyLabel, nStr).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
                  validationError = null
                  onSaveEntry(
                    activeSite,
                    finalCategory,
                    partyText.trim().ifEmpty { "Supplier" },
                    detailFinal,
                    qVal,
                    if (qVal != null) uStr else "",
                    nStr,
                    paidAmt,
                    paymentMode,
                    receiptBase64,
                    entryTimeMillis,
                    selectedSubSiteId,
                    subSites.firstOrNull { it.id == selectedSubSiteId }?.name,
                  ) { err -> validationError = err }
                }
              }
            },
            enabled = !isSubmitting && !isCompressingPhoto,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.extendedColors.success, contentColor = MaterialTheme.extendedColors.onSuccess),
            modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).heightIn(min = 50.dp).testTag("save_hisab_button"),
          ) {
            if (isSubmitting) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.extendedColors.onSuccess, strokeWidth = 2.dp)
              Spacer(Modifier.width(10.dp))
              Text("Saving...", style = MaterialTheme.typography.labelLarge)
            } else {
              Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(8.dp))
              Text(stringResource(R.string.action_save_hisab), style = MaterialTheme.typography.labelLarge)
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
        TextButton(onClick = {
          datePickerState.selectedDateMillis?.let { pickerMillis ->
            val selectedEntryMillis = entryTimeForPickerDate(pickerMillis)
            if (selectedEntryMillis <= System.currentTimeMillis() + 60_000L) {
              entryTimeMillis = selectedEntryMillis.coerceAtMost(System.currentTimeMillis())
              validationError = null
            } else {
              validationError = "Future date select nahi kar sakte."
            }
          }
          showDatePicker = false
        }) { Text("Select date") }
      },
      dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
    ) { DatePicker(state = datePickerState) }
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
    set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH), now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}