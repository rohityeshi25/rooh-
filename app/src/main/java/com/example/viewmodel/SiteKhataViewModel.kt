package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategorySummary
import com.example.data.DEFAULT_CATEGORIES
import com.example.data.HisabEntry
import com.example.data.PartyBalance
import com.example.data.PassbookEvent
import com.example.data.Site
import com.example.data.SiteKhataRepository
import com.example.data.SiteSummary
import com.example.data.SubSite
import com.example.data.formatDateGroup
import com.example.data.formatInr
import com.example.data.formatTimeLabel
import com.example.data.shortCategoryName
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LedgerDataState {
  data object Loading : LedgerDataState

  data class Ready(
    val sites: List<Site>,
    val entries: List<HisabEntry>,
    val subSites: List<SubSite>,
  ) : LedgerDataState

  data class Error(val message: String) : LedgerDataState
}

data class StatusBanner(
  val message: String,
  val isSuccess: Boolean = true,
  val timestampMillis: Long = System.currentTimeMillis(),
)

enum class LedgerTab {
  MATERIALS,
  ENTRIES,
}

enum class CategoryFilter {
  BAAKI_ONLY,
  ALL,
  PAID_ONLY,
}

enum class CategorySort {
  DEFAULT,
  HIGHEST_BAAKI,
  HIGHEST_BILL,
}

enum class HistoryTypeFilter {
  ALL,
  BILL,
  PAYMENT,
}

data class SiteKhataUiState(
  val dataState: LedgerDataState = LedgerDataState.Loading,
  val selectedSiteId: String? = null,
  val selectedSubSiteId: String? = null,
  val ledgerTab: LedgerTab = LedgerTab.MATERIALS,
  val categoryFilter: CategoryFilter = CategoryFilter.BAAKI_ONLY,
  val categorySort: CategorySort = CategorySort.DEFAULT,
  val historySiteId: String? = null,
  val historyTypeFilter: HistoryTypeFilter = HistoryTypeFilter.ALL,
  val historySearchQuery: String = "",
  val homeSearchQuery: String = "",
  val isHomeSearchVisible: Boolean = false,
  val isSubmitting: Boolean = false,
  val statusBanner: StatusBanner? = null,
) {
  val sites: List<Site>
    get() = (dataState as? LedgerDataState.Ready)?.sites.orEmpty().filter { it.isDeleted != true }

  val deletedSites: List<Site>
    get() = (dataState as? LedgerDataState.Ready)?.sites.orEmpty().filter { it.isDeleted == true }

  val entries: List<HisabEntry>
    get() =
      (dataState as? LedgerDataState.Ready)?.entries.orEmpty()
        .filter { it.isDeleted != true && sites.any { site -> site.id == it.siteId } }

  val deletedEntries: List<HisabEntry>
    get() = (dataState as? LedgerDataState.Ready)?.entries.orEmpty().filter { it.isDeleted == true }

  val subSites: List<SubSite>
    get() =
      (dataState as? LedgerDataState.Ready)?.subSites.orEmpty()
        .filter { it.isDeleted != true && sites.any { site -> site.id == it.parentSiteId } }

  val deletedSubSites: List<SubSite>
    get() = (dataState as? LedgerDataState.Ready)?.subSites.orEmpty().filter { it.isDeleted == true }

  val activeSite: Site?
    get() = sites.firstOrNull { it.id == selectedSiteId } ?: sites.firstOrNull()

  val allSitesTotalBill: Long
    get() = entries.sumOf { it.billAmount }

  val allSitesTotalPaid: Long
    get() = entries.sumOf { it.paidAmount }

  val allSitesBaaki: Long
    get() = maxOf(0L, allSitesTotalBill - allSitesTotalPaid)

  val siteSummaries: List<SiteSummary>
    get() {
      val q = homeSearchQuery.trim().lowercase()
      return sites
        .map { site ->
          val siteEntries = entries.filter { it.siteId == site.id }
          val totalBill = siteEntries.sumOf { it.billAmount }
          val totalPaid = siteEntries.sumOf { it.paidAmount }
          val baaki = maxOf(0L, totalBill - totalPaid)
          val distinctCats =
            siteEntries
              .map { shortCategoryName(it.category) }
              .distinct()
              .take(3)
              .joinToString(", ")
          val subtitle =
            if (siteEntries.isEmpty()) {
              "Abhi koi entry nahi"
            } else {
              val entryWord = if (siteEntries.size == 1) "entry" else "entries"
              "$distinctCats \u00B7 ${siteEntries.size} $entryWord"
            }
          SiteSummary(
            site = site,
            totalBill = totalBill,
            totalPaid = totalPaid,
            baaki = baaki,
            entryCount = siteEntries.size,
            subtitle = subtitle,
          )
        }
        .filter { summary ->
          q.isEmpty() ||
            summary.site.name.lowercase().contains(q) ||
            summary.site.shortCode.lowercase().contains(q) ||
            summary.subtitle.lowercase().contains(q)
        }
    }

  val partyBalances: List<PartyBalance>
    get() {
      val q = homeSearchQuery.trim().lowercase()
      val grouped = entries.groupBy { Triple(it.siteId, it.category, it.party) }
      return grouped.values
        .mapNotNull { group ->
          val first = group.firstOrNull() ?: return@mapNotNull null
          val totalBill = group.sumOf { it.billAmount }
          val totalPaid = group.sumOf { it.paidAmount }
          val baaki = maxOf(0L, totalBill - totalPaid)
          if (baaki <= 0L) return@mapNotNull null
          val latestBillDetail =
            group.firstOrNull { it.entryType == "BILL" && it.detail.isNotBlank() }?.detail.orEmpty()
          val detailSummary =
            buildString {
              append(first.siteName)
              append(" \u00B7 ")
              append(first.category)
              if (latestBillDetail.isNotBlank() && !latestBillDetail.equals("khadi supply", true)) {
                val cleaned =
                  latestBillDetail.removePrefix("reti ").removePrefix("Reti ").trim()
                if (cleaned.isNotBlank()) {
                  append(" \u00B7 ")
                  append(cleaned)
                }
              }
            }
          PartyBalance(
            party = first.party,
            siteId = first.siteId,
            siteName = first.siteName,
            category = first.category,
            detailSummary = detailSummary,
            totalBill = totalBill,
            totalPaid = totalPaid,
            baaki = baaki,
          )
        }
        .sortedByDescending { it.baaki }
        .filter { pb ->
          q.isEmpty() ||
            pb.party.lowercase().contains(q) ||
            pb.category.lowercase().contains(q) ||
            pb.siteName.lowercase().contains(q) ||
            pb.detailSummary.lowercase().contains(q)
        }
    }

  val pendingCountAllSites: Int
    get() = partyBalances.size

  val activeSiteEntries: List<HisabEntry>
    get() {
      val siteId = activeSite?.id ?: return emptyList()
      return entries.filter {
        it.siteId == siteId && (selectedSubSiteId == null || it.subSiteId == selectedSubSiteId)
      }
    }

  val activeSiteSubSites: List<SubSite>
    get() = subSites.filter { it.parentSiteId == activeSite?.id }

  val activeSubSite: SubSite?
    get() = activeSiteSubSites.firstOrNull { it.id == selectedSubSiteId }

  val activeSiteTotalBill: Long
    get() = activeSiteEntries.sumOf { it.billAmount }

  val activeSiteTotalPaid: Long
    get() = activeSiteEntries.sumOf { it.paidAmount }

  val activeSiteBaaki: Long
    get() = maxOf(0L, activeSiteTotalBill - activeSiteTotalPaid)

  val activeSiteCategorySummaries: List<CategorySummary>
    get() {
      val siteEntries = activeSiteEntries
      val allCategoryNames =
        (DEFAULT_CATEGORIES + siteEntries.map { it.category }).distinct()
      return allCategoryNames.map { catName ->
        val catEntries = siteEntries.filter { it.category == catName }
        val total = catEntries.sumOf { it.billAmount }
        val paid = catEntries.sumOf { it.paidAmount }
        val baaki = maxOf(0L, total - paid)
        val pct =
          if (total > 0L) ((paid.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
          else 0
        val lastParty =
          catEntries.firstOrNull { it.entryType == "BILL" }?.party
            ?: catEntries.firstOrNull()?.party
            ?: "Supplier"
        CategorySummary(
          categoryName = catName,
          totalBill = total,
          totalPaid = paid,
          baaki = baaki,
          paidPercent = pct,
          lastParty = lastParty,
        )
      }
    }

  val filteredActiveSiteCategories: List<CategorySummary>
    get() {
      val filtered =
        when (categoryFilter) {
          CategoryFilter.BAAKI_ONLY -> activeSiteCategorySummaries.filter { it.baaki > 0L }
          CategoryFilter.PAID_ONLY ->
            activeSiteCategorySummaries.filter { it.totalBill > 0L && it.baaki == 0L }
          CategoryFilter.ALL -> activeSiteCategorySummaries
        }
      return when (categorySort) {
        CategorySort.DEFAULT -> filtered
        CategorySort.HIGHEST_BAAKI -> filtered.sortedByDescending { it.baaki }
        CategorySort.HIGHEST_BILL -> filtered.sortedByDescending { it.totalBill }
      }
    }

  val activeSiteBaakiCategoryCount: Int
    get() = activeSiteCategorySummaries.count { it.baaki > 0L }

  val historyActiveSite: Site?
    get() = if (historySiteId == null) null else sites.firstOrNull { it.id == historySiteId }

  val historyScopedEntries: List<HisabEntry>
    get() {
      if (historySiteId == null) return entries
      val siteEntries = entries.filter { it.siteId == historySiteId }
      return if (historySiteId == selectedSiteId && selectedSubSiteId != null) {
        siteEntries.filter { it.subSiteId == selectedSubSiteId }
      } else {
        siteEntries
      }
    }

  val historySubSiteName: String?
    get() = activeSubSite?.takeIf { historySiteId == selectedSiteId }?.name

  val historyTotalBill: Long
    get() = historyScopedEntries.sumOf { it.billAmount }

  val historyTotalPaid: Long
    get() = historyScopedEntries.sumOf { it.paidAmount }

  val historyTotalBaaki: Long
    get() = maxOf(0L, historyTotalBill - historyTotalPaid)

  val allPassbookEvents: List<PassbookEvent>
    get() {
      val chronological = historyScopedEntries.sortedBy { it.entryTimeMillis }
      val runningNetByKey = mutableMapOf<Pair<String, String>, Long>()
      val events = mutableListOf<PassbookEvent>()

      chronological.forEach { entry ->
        val key = entry.siteId to entry.category
        val prevNet = runningNetByKey[key] ?: 0L
        val nextNet = prevNet + entry.billAmount - entry.paidAmount
        runningNetByKey[key] = nextNet
        val baakiAfter = maxOf(0L, nextNet)
        val isPaymentOnly = entry.entryType == "PAYMENT"

        val displayDetail =
          when {
            isPaymentOnly ->
              entry.detail.ifBlank {
                if (baakiAfter == 0L) "Full payment diya" else "Direct payment / advance"
              }
            entry.paidAmount >= entry.billAmount ->
              if (entry.detail.isNotBlank()) "${entry.detail} \u00B7 Full paid" else "Full paid"
            entry.paidAmount > 0L ->
              if (entry.detail.isNotBlank()) {
                "${entry.detail} \u00B7 Diya ${formatInr(entry.paidAmount)}"
              } else {
                "Bill \u00B7 Diya ${formatInr(entry.paidAmount)}"
              }
            else ->
              if (entry.detail.isNotBlank()) "${entry.detail} \u00B7 Naya bill" else "Naya bill"
          }

        events.add(
          PassbookEvent(
            id = entry.id,
            sourceEntryId = entry.id,
            dateGroup = formatDateGroup(entry.entryTimeMillis),
            entryType = entry.entryType,
            isPayment = isPaymentOnly,
            material = entry.category,
            party = entry.party,
            siteId = entry.siteId,
            siteName = entry.siteName,
            subSiteName = entry.subSiteName,
            detail = displayDetail,
            billAmount = entry.billAmount,
            paidAmount = entry.paidAmount,
            amount = if (isPaymentOnly) entry.paidAmount else entry.billAmount,
            baakiAfter = baakiAfter,
            paymentMode = entry.paymentMode,
            timeLabel = formatTimeLabel(entry.entryTimeMillis),
            sortMillis = entry.entryTimeMillis,
            hasReceipt = entry.hasReceipt,
            receiptImageBase64 = entry.receiptImageBase64,
          )
        )
      }

      return events.sortedByDescending { it.sortMillis }
    }

  val filteredPassbookEvents: List<PassbookEvent>
    get() {
      val q = historySearchQuery.trim().lowercase()
      return allPassbookEvents.filter { ev ->
        val matchesType =
          when (historyTypeFilter) {
            HistoryTypeFilter.ALL -> true
            HistoryTypeFilter.BILL -> ev.entryType == "BILL"
            HistoryTypeFilter.PAYMENT -> ev.paidAmount > 0L
          }
        val matchesQuery =
          q.isEmpty() ||
            ev.material.lowercase().contains(q) ||
            ev.party.lowercase().contains(q) ||
            ev.detail.lowercase().contains(q) ||
            ev.siteName.lowercase().contains(q) ||
            ev.subSiteName.orEmpty().lowercase().contains(q) ||
            ev.paymentMode.lowercase().contains(q)
        matchesType && matchesQuery
      }
    }
}
class SiteKhataViewModel(
  private val repository: SiteKhataRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _selectedSiteId = MutableStateFlow<String?>(null)
  private val _selectedSubSiteId = MutableStateFlow<String?>(null)
  private val _ledgerTab = MutableStateFlow(LedgerTab.MATERIALS)
  private val _categoryFilter = MutableStateFlow(CategoryFilter.BAAKI_ONLY)
  private val _categorySort = MutableStateFlow(CategorySort.DEFAULT)
  private val _historySiteId = MutableStateFlow<String?>(null)
  private val _historyTypeFilter = MutableStateFlow(HistoryTypeFilter.ALL)
  private val _historySearchQuery = MutableStateFlow("")
  private val _homeSearchQuery = MutableStateFlow("")
  private val _isHomeSearchVisible = MutableStateFlow(false)
  private val _isSubmitting = MutableStateFlow(false)
  private val _statusBanner = MutableStateFlow<StatusBanner?>(null)

  private val receiptCache = mutableMapOf<String, String>()

  private val dataStateFlow: StateFlow<LedgerDataState> =
    combine(
      repository.observeSites(currentUserId),
      repository.observeEntries(currentUserId),
      repository.observeSubSites(currentUserId),
    ) { sites, entries, subSites ->
      LedgerDataState.Ready(sites = sites, entries = entries, subSites = subSites) as LedgerDataState
    }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing SiteKhata ledger", rootError)
        emit(LedgerDataState.Error(friendlyErrorMessage(rootError, "Failed to load SiteKhata ledger")))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = LedgerDataState.Loading,
      )

  private val ledgerControlsFlow =
    combine(
      _selectedSiteId,
      _selectedSubSiteId,
      _ledgerTab,
      _categoryFilter,
      _categorySort,
    ) { siteId, subSiteId, tab, catFilter, catSort ->
      LedgerControls(siteId, subSiteId, tab, catFilter, catSort)
    }

  private val historyControlsFlow =
    combine(
      _historySiteId,
      _historyTypeFilter,
      _historySearchQuery,
    ) { siteId, typeFilter, query ->
      HistoryControls(siteId, typeFilter, query)
    }

  private val uiMiscFlow =
    combine(
      _homeSearchQuery,
      _isHomeSearchVisible,
      _isSubmitting,
      _statusBanner,
    ) { homeQuery, showHomeSearch, submitting, banner ->
      UiMisc(homeQuery, showHomeSearch, submitting, banner)
    }

  val uiState: StateFlow<SiteKhataUiState> =
    combine(
      dataStateFlow,
      ledgerControlsFlow,
      historyControlsFlow,
      uiMiscFlow,
    ) { dataState, ledgerCtrl, historyCtrl, misc ->
      val sites = (dataState as? LedgerDataState.Ready)?.sites.orEmpty()
      val subSites = (dataState as? LedgerDataState.Ready)?.subSites.orEmpty()
      val effectiveSiteId =
        ledgerCtrl.selectedSiteId?.takeIf { id -> sites.any { it.id == id && it.isDeleted != true } }
          ?: sites.firstOrNull { it.isDeleted != true }?.id
      val effectiveSubSiteId =
        ledgerCtrl.selectedSubSiteId?.takeIf { id ->
          subSites.any { it.id == id && it.parentSiteId == effectiveSiteId && it.isDeleted != true }
        }
      SiteKhataUiState(
        dataState = dataState,
        selectedSiteId = effectiveSiteId,
        selectedSubSiteId = effectiveSubSiteId,
        ledgerTab = ledgerCtrl.tab,
        categoryFilter = ledgerCtrl.categoryFilter,
        categorySort = ledgerCtrl.categorySort,
        historySiteId = historyCtrl.siteId?.takeIf { id -> sites.any { it.id == id } },
        historyTypeFilter = historyCtrl.typeFilter,
        historySearchQuery = historyCtrl.searchQuery,
        homeSearchQuery = misc.homeSearchQuery,
        isHomeSearchVisible = misc.isHomeSearchVisible,
        isSubmitting = misc.isSubmitting,
        statusBanner = misc.statusBanner,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Lazily,
      initialValue = SiteKhataUiState(),
    )

  init {
    viewModelScope.launch {
      repository.ensureStarterWorkspaceIfNeeded(currentUserId)
    }
  }

  fun selectSite(siteId: String) {
    _selectedSiteId.value = siteId
    _selectedSubSiteId.value = null
  }

  fun selectSubSite(subSiteId: String?) {
    _selectedSubSiteId.value = subSiteId
    if (subSiteId != null) {
      _historySiteId.value = _selectedSiteId.value
    }
  }

  fun createSubSite(name: String) {
    val parentSiteId = uiState.value.activeSite?.id ?: return
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.createSubSite(currentUserId, parentSiteId, name)
      _isSubmitting.value = false
      result.fold(
        onSuccess = { id ->
          _selectedSubSiteId.value = id
          showStatusBanner("Sub-site \"$name\" added.", true)
        },
        onFailure = { error ->
          showStatusBanner(friendlyErrorMessage(error, "Could not create sub-site."), false)
        },
      )
    }
  }

  fun setLedgerTab(tab: LedgerTab) {
    _ledgerTab.value = tab
  }

  fun setCategoryFilter(filter: CategoryFilter) {
    _categoryFilter.value = filter
  }

  fun setCategorySort(sort: CategorySort) {
    _categorySort.value = sort
  }

  fun setHistorySiteFilter(siteId: String?) {
    _historySiteId.value = siteId
  }

  fun setHistoryTypeFilter(filter: HistoryTypeFilter) {
    _historyTypeFilter.value = filter
  }

  fun setHistorySearchQuery(query: String) {
    _historySearchQuery.value = query
  }

  fun setHomeSearchQuery(query: String) {
    _homeSearchQuery.value = query
  }

  fun toggleHomeSearch() {
    val next = !_isHomeSearchVisible.value
    _isHomeSearchVisible.value = next
    if (!next) _homeSearchQuery.value = ""
  }

  fun showStatusBanner(message: String, isSuccess: Boolean = true) {
    _statusBanner.value = StatusBanner(message = message, isSuccess = isSuccess)
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun createSite(
    name: String,
    shortCode: String,
    iconType: String,
    onCreated: (String) -> Unit = {},
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.createSite(currentUserId, name, shortCode, iconType)
      _isSubmitting.value = false
      result.fold(
        onSuccess = { newId ->
          _selectedSiteId.value = newId
          showStatusBanner("Site \"$name\" added!", isSuccess = true)
          onCreated(newId)
        },
        onFailure = { error ->
          showStatusBanner(friendlyErrorMessage(error, "Could not create site."), isSuccess = false)
        },
      )
    }
  }

  fun addBillEntry(
    site: Site,
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    paymentMode: String = "CASH",
    receiptImageBase64: String = "",
    entryTimeMillis: Long = System.currentTimeMillis(),
    subSiteId: String? = null,
    subSiteName: String? = null,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.addBillEntry(
          userId = currentUserId,
          siteId = site.id,
          siteName = site.shortCode.ifBlank { site.name },
          category = category,
          party = party,
          detail = detail,
          billAmount = billAmount,
          paidAmount = paidAmount,
          paymentMode = paymentMode,
          receiptImageBase64 = receiptImageBase64,
          entryTimeMillis = entryTimeMillis,
          subSiteId = subSiteId,
          subSiteName = subSiteName,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          showStatusBanner("Entry Saved! ${site.name} live ledger updated.", isSuccess = true)
          onSuccess()
        },
        onFailure = { error ->
          val msg = friendlyErrorMessage(error, "Entry save nahi hui. Kripya dobara koshish karein.")
          showStatusBanner(msg, isSuccess = false)
          onError(msg)
        },
      )
    }
  }

  fun recordPayment(
    site: Site,
    category: String,
    party: String,
    detail: String,
    paidAmount: Long,
    paymentMode: String = "CASH",
    receiptImageBase64: String = "",
    subSiteId: String? = null,
    subSiteName: String? = null,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.recordPayment(
          userId = currentUserId,
          siteId = site.id,
          siteName = site.shortCode.ifBlank { site.name },
          category = category,
          party = party,
          detail = detail,
          paidAmount = paidAmount,
          paymentMode = paymentMode,
          receiptImageBase64 = receiptImageBase64,
          subSiteId = subSiteId,
          subSiteName = subSiteName,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          showStatusBanner("Payment Saved! ${formatInrSafe(paidAmount)} ledger mein jud gaya.", isSuccess = true)
          onSuccess()
        },
        onFailure = { error ->
          val msg = friendlyErrorMessage(error, "Payment save nahi hua.")
          showStatusBanner(msg, isSuccess = false)
          onError(msg)
        },
      )
    }
  }

  fun updateEntry(
    existing: HisabEntry,
    category: String,
    party: String,
    detail: String,
    billAmount: Long,
    paidAmount: Long,
    paymentMode: String,
    newReceiptBase64: String? = null,
    removeReceipt: Boolean = false,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.updateEntry(
          userId = currentUserId,
          existing = existing,
          category = category,
          party = party,
          detail = detail,
          billAmount = billAmount,
          paidAmount = paidAmount,
          paymentMode = paymentMode,
          newReceiptBase64 = newReceiptBase64,
          removeReceipt = removeReceipt,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          when {
            removeReceipt -> receiptCache.remove(existing.id)
            !newReceiptBase64.isNullOrBlank() -> receiptCache[existing.id] = newReceiptBase64
          }
          showStatusBanner("Entry Updated! Hisab live update ho gaya.", isSuccess = true)
          onSuccess()
        },
        onFailure = { error ->
          val msg = friendlyErrorMessage(error, "Entry update nahi hui.")
          showStatusBanner(msg, isSuccess = false)
          onError(msg)
        },
      )
    }
  }

  fun deleteEntry(entryId: String) {
    setEntryDeleted(entryId, deleted = true)
  }

  fun setSiteDeleted(siteId: String, deleted: Boolean) {
    runDeleteAction(
      successMessage = if (deleted) "Site moved to Recycle Bin." else "Site restored.",
      fallback = if (deleted) "Could not move site to Recycle Bin." else "Could not restore site.",
    ) { repository.setSiteDeleted(currentUserId, siteId, deleted) }
  }

  fun setSubSiteDeleted(subSiteId: String, deleted: Boolean) {
    runDeleteAction(
      successMessage = if (deleted) "Sub-site moved to Recycle Bin." else "Sub-site restored.",
      fallback = if (deleted) "Could not move sub-site to Recycle Bin." else "Could not restore sub-site.",
    ) { repository.setSubSiteDeleted(currentUserId, subSiteId, deleted) }
  }

  fun setEntryDeleted(entryId: String, deleted: Boolean) {
    runDeleteAction(
      successMessage = if (deleted) "Entry moved to Recycle Bin." else "Entry restored.",
      fallback = if (deleted) "Could not move entry to Recycle Bin." else "Could not restore entry.",
    ) { repository.setEntryDeleted(currentUserId, entryId, deleted) }
    if (deleted) receiptCache.remove(entryId)
  }

  fun permanentlyDeleteSite(siteId: String) {
    runDeleteAction("Site deleted forever.", "Could not permanently delete site.") {
      repository.permanentlyDeleteSite(currentUserId, siteId)
    }
  }

  fun permanentlyDeleteSubSite(subSiteId: String) {
    runDeleteAction("Sub-site deleted forever.", "Could not permanently delete sub-site.") {
      repository.permanentlyDeleteSubSite(currentUserId, subSiteId)
    }
  }

  fun permanentlyDeleteEntry(entryId: String) {
    runDeleteAction("Entry deleted forever.", "Could not permanently delete entry.") {
      repository.permanentlyDeleteEntry(currentUserId, entryId)
    }
    receiptCache.remove(entryId)
  }

  private fun runDeleteAction(
    successMessage: String,
    fallback: String,
    operation: suspend () -> Result<Unit>,
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = operation()
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          showStatusBanner(successMessage, isSuccess = true)
        },
        onFailure = { error ->
          showStatusBanner(friendlyErrorMessage(error, fallback), isSuccess = false)
        },
      )
    }
  }

  fun loadReceiptForEntry(
    entryId: String,
    inlineFallback: String,
    onResult: (String?) -> Unit,
  ) {
    if (inlineFallback.isNotBlank()) {
      onResult(inlineFallback)
      return
    }
    receiptCache[entryId]?.let {
      onResult(it)
      return
    }
    viewModelScope.launch {
      val res = repository.getReceiptBase64(currentUserId, entryId)
      res.fold(
        onSuccess = { base64 ->
          if (!base64.isNullOrBlank()) {
            receiptCache[entryId] = base64
          }
          onResult(base64)
        },
        onFailure = {
          showStatusBanner("Receipt load nahi ho saki.", isSuccess = false)
          onResult(null)
        },
      )
    }
  }

  private fun formatInrSafe(amount: Long): String = com.example.data.formatInr(amount)

  private fun friendlyErrorMessage(error: Throwable, fallback: String): String {
    val raw = error.message.orEmpty()
    return when {
      raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
        "Permission denied: Firebase Console mein naye Firestore Rules Publish karein."
      raw.isNotBlank() -> raw
      else -> fallback
    }
  }

  private data class LedgerControls(
    val selectedSiteId: String?,
    val selectedSubSiteId: String?,
    val tab: LedgerTab,
    val categoryFilter: CategoryFilter,
    val categorySort: CategorySort,
  )

  private data class HistoryControls(
    val siteId: String?,
    val typeFilter: HistoryTypeFilter,
    val searchQuery: String,
  )

  private data class UiMisc(
    val homeSearchQuery: String,
    val isHomeSearchVisible: Boolean,
    val isSubmitting: Boolean,
    val statusBanner: StatusBanner?,
  )

  private companion object {
    const val TAG = "SiteKhataVM"
  }
}