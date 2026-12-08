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
import com.example.data.formatDateGroup
import com.example.data.formatTimeLabel
import com.example.data.shortCategoryName
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LedgerDataState {
  data object Loading : LedgerDataState

  data class Ready(
    val sites: List<Site>,
    val entries: List<HisabEntry>,
  ) : LedgerDataState

  data class Error(val message: String) : LedgerDataState
}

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
  val ledgerTab: LedgerTab = LedgerTab.MATERIALS,
  val categoryFilter: CategoryFilter = CategoryFilter.BAAKI_ONLY,
  val categorySort: CategorySort = CategorySort.DEFAULT,
  val historySiteId: String? = null,
  val historyTypeFilter: HistoryTypeFilter = HistoryTypeFilter.ALL,
  val historySearchQuery: String = "",
  val homeSearchQuery: String = "",
  val isHomeSearchVisible: Boolean = false,
  val isSubmitting: Boolean = false,
  val statusMessage: String? = null,
) {
  val sites: List<Site>
    get() = (dataState as? LedgerDataState.Ready)?.sites.orEmpty()

  val entries: List<HisabEntry>
    get() = (dataState as? LedgerDataState.Ready)?.entries.orEmpty()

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
              "$distinctCats Â· ${siteEntries.size} $entryWord"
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
              append(" Â· ")
              append(first.category)
              if (latestBillDetail.isNotBlank() && !latestBillDetail.equals("khadi supply", true)) {
                val cleaned =
                  latestBillDetail.removePrefix("reti ").removePrefix("Reti ").trim()
                if (cleaned.isNotBlank()) {
                  append(" Â· ")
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
      return entries.filter { it.siteId == siteId }
    }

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
    get() =
      if (historySiteId == null) {
        entries
      } else {
        entries.filter { it.siteId == historySiteId }
      }

  val historyTotalBill: Long
    get() = historyScopedEntries.sumOf { it.billAmount }

  val historyTotalPaid: Long
    get() = historyScopedEntries.sumOf { it.paidAmount }

  val historyTotalBaaki: Long
    get() = maxOf(0L, historyTotalBill - historyTotalPaid)

  val allPassbookEvents: List<PassbookEvent>
    get() {
      val chronological = historyScopedEntries.sortedBy { it.entryTimeMillis }
      val runningBalanceByKey = mutableMapOf<Pair<String, String>, Long>()
      val events = mutableListOf<PassbookEvent>()

      chronological.forEach { entry ->
        val key = entry.siteId to entry.category
        val prevBaaki = runningBalanceByKey[key] ?: 0L
        if (entry.entryType == "BILL") {
          val afterBill = prevBaaki + entry.billAmount
          runningBalanceByKey[key] = afterBill
          val billDetail =
            if (entry.detail.isNotBlank()) "${entry.detail} Â· Naya bill" else "Naya bill"
          events.add(
            PassbookEvent(
              id = "${entry.id}_bill",
              sourceEntryId = entry.id,
              dateGroup = formatDateGroup(entry.entryTimeMillis),
              isPayment = false,
              material = entry.category,
              party = entry.party,
              siteId = entry.siteId,
              siteName = entry.siteName,
              detail = billDetail,
              amount = entry.billAmount,
              baakiAfter = afterBill,
              timeLabel = formatTimeLabel(entry.entryTimeMillis),
              sortMillis = entry.entryTimeMillis,
              receiptImageBase64 = entry.receiptImageBase64,
            )
          )
          if (entry.paidAmount > 0L) {
            val afterPay = maxOf(0L, afterBill - entry.paidAmount)
            runningBalanceByKey[key] = afterPay
            val payMillis = entry.entryTimeMillis + 60_000L
            val payDetail =
              if (entry.detail.isNotBlank()) {
                "Part payment diya (${entry.detail})"
              } else {
                "Advance cash diya"
              }
            events.add(
              PassbookEvent(
                id = "${entry.id}_pay",
                sourceEntryId = entry.id,
                dateGroup = formatDateGroup(payMillis),
                isPayment = true,
                material = entry.category,
                party = entry.party,
                siteId = entry.siteId,
                siteName = entry.siteName,
                detail = payDetail,
                amount = entry.paidAmount,
                baakiAfter = afterPay,
                timeLabel = formatTimeLabel(payMillis),
                sortMillis = payMillis,
                receiptImageBase64 = entry.receiptImageBase64,
              )
            )
          }
        } else {
          val afterPay = maxOf(0L, prevBaaki - entry.paidAmount)
          runningBalanceByKey[key] = afterPay
          events.add(
            PassbookEvent(
              id = entry.id,
              sourceEntryId = entry.id,
              dateGroup = formatDateGroup(entry.entryTimeMillis),
              isPayment = true,
              material = entry.category,
              party = entry.party,
              siteId = entry.siteId,
              siteName = entry.siteName,
              detail = entry.detail.ifBlank { "Baaki payment" },
              amount = entry.paidAmount,
              baakiAfter = afterPay,
              timeLabel = formatTimeLabel(entry.entryTimeMillis),
              sortMillis = entry.entryTimeMillis,
              receiptImageBase64 = entry.receiptImageBase64,
            )
          )
        }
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
            HistoryTypeFilter.BILL -> !ev.isPayment
            HistoryTypeFilter.PAYMENT -> ev.isPayment
          }
        val matchesQuery =
          q.isEmpty() ||
            ev.material.lowercase().contains(q) ||
            ev.party.lowercase().contains(q) ||
            ev.detail.lowercase().contains(q) ||
            ev.siteName.lowercase().contains(q)
        matchesType && matchesQuery
      }
    }
}

class SiteKhataViewModel(
  private val repository: SiteKhataRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _selectedSiteId = MutableStateFlow<String?>(null)
  private val _ledgerTab = MutableStateFlow(LedgerTab.MATERIALS)
  private val _categoryFilter = MutableStateFlow(CategoryFilter.BAAKI_ONLY)
  private val _categorySort = MutableStateFlow(CategorySort.DEFAULT)
  private val _historySiteId = MutableStateFlow<String?>(null)
  private val _historyTypeFilter = MutableStateFlow(HistoryTypeFilter.ALL)
  private val _historySearchQuery = MutableStateFlow("")
  private val _homeSearchQuery = MutableStateFlow("")
  private val _isHomeSearchVisible = MutableStateFlow(false)
  private val _isSubmitting = MutableStateFlow(false)
  private val _statusMessage = MutableStateFlow<String?>(null)

  private val dataStateFlow: StateFlow<LedgerDataState> =
    combine(
      repository.observeSites(currentUserId),
      repository.observeEntries(currentUserId),
    ) { sites, entries ->
      LedgerDataState.Ready(sites = sites, entries = entries) as LedgerDataState
    }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing SiteKhata ledger", rootError)
        emit(LedgerDataState.Error(rootError.message ?: "Failed to load SiteKhata ledger"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LedgerDataState.Loading,
      )

  private val ledgerControlsFlow =
    combine(
      _selectedSiteId,
      _ledgerTab,
      _categoryFilter,
      _categorySort,
    ) { siteId, tab, catFilter, catSort ->
      LedgerControls(siteId, tab, catFilter, catSort)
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
      _statusMessage,
    ) { homeQuery, showHomeSearch, submitting, msg ->
      UiMisc(homeQuery, showHomeSearch, submitting, msg)
    }

  val uiState: StateFlow<SiteKhataUiState> =
    combine(
      dataStateFlow,
      ledgerControlsFlow,
      historyControlsFlow,
      uiMiscFlow,
    ) { dataState, ledgerCtrl, historyCtrl, misc ->
      val sites = (dataState as? LedgerDataState.Ready)?.sites.orEmpty()
      val effectiveSiteId =
        ledgerCtrl.selectedSiteId?.takeIf { id -> sites.any { it.id == id } }
          ?: sites.firstOrNull()?.id
      SiteKhataUiState(
        dataState = dataState,
        selectedSiteId = effectiveSiteId,
        ledgerTab = ledgerCtrl.tab,
        categoryFilter = ledgerCtrl.categoryFilter,
        categorySort = ledgerCtrl.categorySort,
        historySiteId = historyCtrl.siteId?.takeIf { id -> sites.any { it.id == id } },
        historyTypeFilter = historyCtrl.typeFilter,
        historySearchQuery = historyCtrl.searchQuery,
        homeSearchQuery = misc.homeSearchQuery,
        isHomeSearchVisible = misc.isHomeSearchVisible,
        isSubmitting = misc.isSubmitting,
        statusMessage = misc.statusMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = SiteKhataUiState(),
    )

  init {
    viewModelScope.launch {
      repository.ensureStarterWorkspaceIfNeeded(currentUserId)
    }
  }

  fun selectSite(siteId: String) {
    _selectedSiteId.value = siteId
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

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  fun createSite(
    name: String,
    shortCode: String,
    iconType: String,
    onCreated: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.createSite(currentUserId, name, shortCode, iconType)
      _isSubmitting.value = false
      result.fold(
        onSuccess = { newId ->
          _selectedSiteId.value = newId
          _statusMessage.value = "Site \"$name\" added!"
          onCreated(newId)
        },
        onFailure = { error ->
          _statusMessage.value = error.message ?: "Could not create site."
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
    receiptImageBase64: String = "",
    onSuccess: () -> Unit = {},
  ) {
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
          receiptImageBase64 = receiptImageBase64,
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _statusMessage.value = "Hisab saved! ${site.name} ledger updated."
          onSuccess()
        },
        onFailure = { error ->
          _statusMessage.value = error.message ?: "Failed to save hisab entry."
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
    onSuccess: () -> Unit = {},
  ) {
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
        )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _statusMessage.value = "Payment recorded for $category."
          onSuccess()
        },
        onFailure = { error ->
          _statusMessage.value = error.message ?: "Failed to record payment."
        },
      )
    }
  }

  fun deleteEntry(entryId: String) {
    viewModelScope.launch {
      val result = repository.deleteEntry(currentUserId, entryId)
      result.fold(
        onSuccess = { _statusMessage.value = "Entry removed." },
        onFailure = { error -> _statusMessage.value = error.message ?: "Could not delete entry." },
      )
    }
  }

  private data class LedgerControls(
    val selectedSiteId: String?,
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
    val statusMessage: String?,
  )

  private companion object {
    const val TAG = "SiteKhataVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}

