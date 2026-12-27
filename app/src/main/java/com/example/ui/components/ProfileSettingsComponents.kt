@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HisabEntry
import com.example.data.Site
import com.example.data.SubSite
import com.example.data.formatFullDateTime
import com.example.data.formatInr

@Composable
fun ProfileSettingsBottomSheet(
  userEmail: String?,
  firmName: String,
  onSaveFirmName: (String) -> Unit,
  isDarkTheme: Boolean,
  onDarkThemeChange: (Boolean) -> Unit,
  onOpenRecycleBin: () -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showEditFirmDialog by remember { mutableStateOf(false) }
  var firmDraft by remember(firmName) { mutableStateOf(firmName) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("Profile / Settings", style = MaterialTheme.typography.headlineMedium)
          if (!userEmail.isNullOrBlank()) {
            Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Outlined.Close, contentDescription = "Close settings")
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Firm / PDF Prepared By Name", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(firmName, style = MaterialTheme.typography.titleMedium)
          }
          OutlinedButton(onClick = { showEditFirmDialog = true }, shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(4.dp))
            Text("Edit")
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Icon(
            imageVector = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(if (isDarkTheme) "Dark Mode" else "Light Mode", style = MaterialTheme.typography.titleMedium)
            Text("Use the selected theme throughout SiteKhata", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        Switch(checked = isDarkTheme, onCheckedChange = onDarkThemeChange)
      }

      Button(
        onClick = onOpenRecycleBin,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(Icons.Outlined.Recycling, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text("Recycle Bin")
      }

      TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.size(8.dp))
        Text("Sign out", color = MaterialTheme.colorScheme.error)
      }
    }
  }

  if (showEditFirmDialog) {
    AlertDialog(
      onDismissRequest = { showEditFirmDialog = false },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Firm / PDF Name") },
      text = {
        OutlinedTextField(
          value = firmDraft,
          onValueChange = { firmDraft = it.take(80) },
          label = { Text("Naam / Firm Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            if (firmDraft.isNotBlank()) {
              onSaveFirmName(firmDraft.trim())
              showEditFirmDialog = false
            }
          }
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showEditFirmDialog = false }) { Text("Cancel") }
      },
    )
  }
}

private enum class RecycleBinTab { SITES, SUB_SITES, ENTRIES }

@Composable
fun RecycleBinBottomSheet(
  deletedSites: List<Site>,
  deletedSubSites: List<SubSite>,
  deletedEntries: List<HisabEntry>,
  siteNames: Map<String, String>,
  onRestoreSite: (String) -> Unit,
  onRestoreSubSite: (String) -> Unit,
  onRestoreEntry: (String) -> Unit,
  onDeleteSiteForever: (String) -> Unit,
  onDeleteSubSiteForever: (String) -> Unit,
  onDeleteEntryForever: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableStateOf(RecycleBinTab.ENTRIES) }
  var pendingConfirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Recycle Bin", style = MaterialTheme.typography.headlineMedium)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Outlined.Close, contentDescription = "Close recycle bin")
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = selectedTab == RecycleBinTab.ENTRIES,
          onClick = { selectedTab = RecycleBinTab.ENTRIES },
          label = { Text("Entries (${deletedEntries.size})") },
        )
        FilterChip(
          selected = selectedTab == RecycleBinTab.SITES,
          onClick = { selectedTab = RecycleBinTab.SITES },
          label = { Text("Sites (${deletedSites.size})") },
        )
        FilterChip(
          selected = selectedTab == RecycleBinTab.SUB_SITES,
          onClick = { selectedTab = RecycleBinTab.SUB_SITES },
          label = { Text("Sub-Sites (${deletedSubSites.size})") },
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(440.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        when (selectedTab) {
          RecycleBinTab.SITES -> {
            if (deletedSites.isEmpty()) item { EmptyRecycleBinMessage() }
            items(deletedSites, key = { "deleted_site_${it.id}" }) { site ->
              RecycleBinItemCard(
                title = site.name,
                detail = "Site \u00B7 ${site.shortCode}",
                deletedAt = site.deletedAt,
                onRestore = { onRestoreSite(site.id) },
                onDeleteForever = {
                  pendingConfirmation = "Permanently delete ${site.name} and all its sub-sites and entries?" to
                    { onDeleteSiteForever(site.id) }
                },
              )
            }
          }
          RecycleBinTab.SUB_SITES -> {
            if (deletedSubSites.isEmpty()) item { EmptyRecycleBinMessage() }
            items(deletedSubSites, key = { "deleted_sub_site_${it.id}" }) { subSite ->
              RecycleBinItemCard(
                title = subSite.name,
                detail = "Sub-site \u00B7 ${siteNames[subSite.parentSiteId] ?: "Site"}",
                deletedAt = subSite.deletedAt,
                onRestore = { onRestoreSubSite(subSite.id) },
                onDeleteForever = {
                  pendingConfirmation = "Permanently delete ${subSite.name} and its entries?" to
                    { onDeleteSubSiteForever(subSite.id) }
                },
              )
            }
          }
          RecycleBinTab.ENTRIES -> {
            if (deletedEntries.isEmpty()) item { EmptyRecycleBinMessage() }
            items(deletedEntries, key = { "deleted_entry_${it.id}" }) { entry ->
              val amount = if (entry.paidAmount > 0L) entry.paidAmount else entry.billAmount
              RecycleBinItemCard(
                title = "${entry.category} \u00B7 ${entry.party}",
                detail = "${entry.siteName} \u00B7 ${formatInr(amount)}",
                deletedAt = entry.deletedAt,
                onRestore = { onRestoreEntry(entry.id) },
                onDeleteForever = {
                  pendingConfirmation = "Permanently delete this ${formatInr(amount)} entry?" to
                    { onDeleteEntryForever(entry.id) }
                },
              )
            }
          }
        }
      }
    }
  }

  pendingConfirmation?.let { (message, action) ->
    AlertDialog(
      onDismissRequest = { pendingConfirmation = null },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      title = { Text("Delete forever?") },
      text = { Text("$message This cannot be undone.") },
      confirmButton = {
        TextButton(
          onClick = {
            action()
            pendingConfirmation = null
          },
        ) { Text("Delete Forever", color = MaterialTheme.colorScheme.error) }
      },
      dismissButton = {
        TextButton(onClick = { pendingConfirmation = null }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun RecycleBinItemCard(
  title: String,
  detail: String,
  deletedAt: Long?,
  onRestore: () -> Unit,
  onDeleteForever: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
      Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        deletedAt?.let { "Deleted ${formatFullDateTime(it)}" } ?: "Deleted date unavailable",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onRestore) {
          Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.size(4.dp))
          Text("Restore")
        }
        TextButton(onClick = onDeleteForever) {
          Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
          Spacer(Modifier.size(4.dp))
          Text("Delete Forever", color = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@Composable
private fun EmptyRecycleBinMessage() {
  Text(
    "Nothing in this section.",
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
  )
}