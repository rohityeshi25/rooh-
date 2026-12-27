package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategorySummary
import com.example.data.DEFAULT_FIRM_NAME
import com.example.data.HisabEntry
import com.example.data.PartyBalance
import com.example.data.Site
import com.example.data.SiteKhataRepository
import com.example.data.SiteSummary
import com.example.data.SubSite
import com.example.data.formatQtyNum
import com.example.data.normalizePaymentMode
import com.example.data.parseEntryQtyUnit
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
    val firmName: String,
  ) : LedgerDataState

  data class Error(val message: String) : LedgerDataState
}

data class StatusBanner(
  val message: String,
  val isSuccess: Boolean = true,
  val timestampMillis: Long = System.currentTimeMillis(),
)

enum class LedgerTab {
  ENTRIES,
  MATERIALS,
}

data class SiteKhataUiState(
  val dataState: LedgerDataState = LedgerDataState.Loading,
  val selectedSiteId: String? = null,
  val selectedSubSiteId: String? = null,
  val ledgerTab: LedgerTab = LedgerTab.ENTRIES,
  val historySiteId: String? = null,
  val historySubSiteId: String? = null,
  val historyPartyFilter: String? = null,
  val historyModeFilter: String = "ALL",
  val historySearchQuery: String = "",
  val homeSearchQuery: String = "",
  val isHomeSearchVisible: Boolean = false,
  val isSubmitting: Boolean = false,
  val statusBanner: StatusBanner? = null,
) {
  val isSynced: Boolean
    get() = dataState is LedgerDataState.Ready && !isSubmitting

  val firmName: String
    get() = (dataState as? LedgerDataState.Ready)?.firmName ?: DEFAULT_FIRM_NAME

  val sites: List<Site>
    get() = (dataState as? LedgerDataState.Ready)?.sites.orEmpty().filter { !it.isDeleted }

  val deletedSites: List<Site>
    get() = (dataState as? LedgerDataState.Ready)?.sites.orEmpty().filter { it.isDeleted }

  val entries: List<HisabEntry>
    get() {
      val validSiteIds = sites.map { it.id }.toSet()
      return (dataState as? LedgerDataState.Ready)?.entries.orEmpty()
        .filter { !it.isDeleted && it.siteId in validSiteIds }
    }

  val deletedEntries: List<HisabEntry>
    get() = (dataState as? LedgerDataState.Ready)?.entries.orEmpty().filter { it.isDeleted }

  val subSites: List<SubSite>
    get() {
      val validSiteIds = sites.map { it.id }.toSet()
      return (dataState as? LedgerDataState.Ready)?.subSites.orEmpty()
        .filter { !it.isDeleted && it.parentSiteId in validSiteIds }
    }

  val deletedSubSites: List<SubSite>
    get() = (dataState as? LedgerDataState.Ready)?.subSites.orEmpty().filter { it.isDeleted }

  val activeSite: Site?
    get() = sites.firstOrNull { it.id == selectedSiteId } ?: sites.firstOrNull()

  val allParties: List<String>
    get() {
      val map = LinkedHashMap<String, String>()
      entries.forEach { e ->
        val p = e.party.trim()
        if (p.isNotEmpty()) map.putIfAbsent(p.lowercase(), p)
      }
      subSites.forEach { ss ->
        val m = ss.mistriName.trim()
        if (m.isNotEmpty()) map.putIfAbsent(m.lowercase(), m)
      }
      return map.values.sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

  val allUsedCategories: List<String>
    get() = entries.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()

  val allSitesTotalEkun: Long
    get() = subSites.sumOf { it.ekunAmount }

  val allSitesTotalPaid: Long
    get() = entries.sumOf { it.paidAmount }

  val allSitesBaaki: Long?
    get() = if (allSitesTotalEkun > 0L) allSitesTotalEkun - allSitesTotalPaid else null

  val allSitesCashPaid: Long
    get() = entries.filter { normalizePaymentMode(it.paymentMode) == "CASH" }.sumOf { it.paidAmount }

  val allSitesOnlinePaid: Long
    get() = entries.filter { normalizePaymentMode(it.paymentMode) != "CASH" }.sumOf { it.paidAmount }

  val siteSummaries: List<SiteSummary>
    get() {
      val q = homeSearchQuery.trim().lowercase()
      return sites
        .map { site ->
          val se = entries.filter { it.siteId == site.id }
          val sSubs = subSites.filter { it.parentSiteId == site.id }
          val subSum = sSubs.sumOf { it.ekunAmount }
          val sEkun = if (subSum > 0L) subSum else site.ekunAmount
          val sp = se.sumOf { it.paidAmount }
          val bk = if (sEkun > 0L) sEkun - sp else null
          val entryWord = if (se.size == 1) "entry" else "entries"
          val subPart = if (sSubs.isNotEmpty()) " \u00B7 ${sSubs.size} sub-sites" else ""
          SiteSummary(
            site = site,
            totalEkun = sEkun,
            totalPaid = sp,
            baaki = bk,
            entryCount = se.size,
            subSiteCount = sSubs.size,
            subtitle = "${site.shortCode.ifBlank { site.name }} \u00B7 ${se.size} $entryWord$subPart",
          )
        }
        .filter { summary ->
          q.isEmpty() ||
            summary.site.name.lowercase().contains(q) ||
            summary.site.shortCode.lowercase().contains(q)
        }
    }

  val partyBalances: List<PartyBalance>
    get() {
      val q = homeSearchQuery.trim().lowercase()
      val map = LinkedHashMap<String, MutableList<HisabEntry>>()
      entries.forEach { e ->
        val raw = e.party.trim().ifEmpty { "Unknown" }
        map.getOrPut(raw.lowercase()) { mutableListOf() }.add(e)
      }
      return map.values
        .map { list ->
          val partyName = list.first().party.trim().ifEmpty { "Unknown" }
          val siteNames = list.map { it.siteName }.filter { it.isNotBlank() }.distinct().joinToString(", ")
          val cash = list.filter { normalizePaymentMode(it.paymentMode) == "CASH" }.sumOf { it.paidAmount }
          val online = list.filter { normalizePaymentMode(it.paymentMode) != "CASH" }.sumOf { it.paidAmount }
          PartyBalance(
            party = partyName,
            sitesLabel = siteNames,
            entryCount = list.size,
            cashPaid = cash,
            onlinePaid = online,
            totalPaid = cash + online,
          )
        }
        .sortedByDescending { it.totalPaid }
        .filter { pb ->
          q.isEmpty() ||
            pb.party.lowercase().contains(q) ||
            pb.sitesLabel.lowercase().contains(q)
        }
    }

  val activeSiteSubSites: List<SubSite>
    get() = subSites.filter { it.parentSiteId == activeSite?.id }

  val activeSubSite: SubSite?
    get() = activeSiteSubSites.firstOrNull { it.id == selectedSubSiteId }

  val activeSiteEntries: List<HisabEntry>
    get() {
      val siteId = activeSite?.id ?: return emptyList()
      return entries.filter {
        it.siteId == siteId && (selectedSubSiteId == null || it.subSiteId == selectedSubSiteId)
      }
    }

  val activeSiteTotalEkun: Long
    get() {
      val sub = activeSubSite
      if (sub != null) return sub.ekunAmount
      val subSum = activeSiteSubSites.sumOf { it.ekunAmount }
      return if (subSum > 0L) subSum else (activeSite?.ekunAmount ?: 0L)
    }

  val activeSiteTotalPaid: Long
    get() = activeSiteEntries.sumOf { it.paidAmount }

  val activeSiteBaaki: Long?
    get() = if (activeSiteTotalEkun > 0L) activeSiteTotalEkun - activeSiteTotalPaid else null

  val activeSiteCashPaid: Long
    get() = activeSiteEntries.filter { normalizePaymentMode(it.paymentMode) == "CASH" }.sumOf { it.paidAmount }

  val activeSiteOnlinePaid: Long
    get() = activeSiteEntries.filter { normalizePaymentMode(it.paymentMode) != "CASH" }.sumOf { it.paidAmount }

  val activeSiteRunningBaakiByEntryId: Map<String, Long>
    get() {
      val ekun = activeSiteTotalEkun
      if (activeSubSite == null || ekun <= 0L) return emptyMap()
      var rem = ekun
      val map = LinkedHashMap<String, Long>()
      activeSiteEntries.sortedBy { it.entryTimeMillis }.forEach { e ->
        rem -= e.paidAmount
        map[e.id] = rem
      }
      return map
    }

  val activeSiteCategorySummaries: List<CategorySummary>
    get() {
      val list = activeSiteEntries
      val totalSpend = list.sumOf { it.paidAmount }
      return list.groupBy { it.category }
        .map { (catName, catEntries) ->
          val paid = catEntries.sumOf { it.paidAmount }
          val cash = catEntries.filter { normalizePaymentMode(it.paymentMode) == "CASH" }.sumOf { it.paidAmount }
          val online = paid - cash
          val units = LinkedHashMap<String, Double>()
          catEntries.forEach { e ->
            val p = parseEntryQtyUnit(e)
            val qVal = p.qty.toDoubleOrNull() ?: 0.0
            if (qVal > 0.0 && p.unit.isNotBlank()) {
              units[p.unit] = (units[p.unit] ?: 0.0) + qVal
            }
          }
          val qtyText = units.entries.joinToString(" \u00B7 ") { (u, v) -> "${formatQtyNum(v)} $u" }
          val share = if (totalSpend > 0L) ((paid.toDouble() / totalSpend.toDouble()) * 100.0).toInt().coerceIn(0, 100) else 0
          CategorySummary(
            categoryName = catName,
            totalPaid = paid,
            entryCount = catEntries.size,
            cashPaid = cash,
            onlinePaid = online,
            qtyText = qtyText,
            sharePercent = share,
          )
        }
        .sortedByDescending { it.totalPaid }
    }

  val historyActiveSite: Site?
    get() = historySiteId?.let { id -> sites.firstOrNull { it.id == id } }

  val historyAvailableSubSites: List<SubSite>
    get() = historySiteId?.let { id -> subSites.filter { it.parentSiteId == id } }.orEmpty()

  val historyActiveSubSite: SubSite?
    get() = historySubSiteId?.let { id -> historyAvailableSubSites.firstOrNull { it.id == id } }

  val historyFilteredEntries: List<HisabEntry>
    get() {
      val q = historySearchQuery.trim().lowercase()
      return entries.filter { e ->
        val matchesSite = historySiteId == null || e.siteId == historySiteId
        val matchesSub = historySubSiteId == null || e.subSiteId == historySubSiteId
        val matchesParty = historyPartyFilter.isNullOrBlank() || e.party.trim().equals(historyPartyFilter.trim(), ignoreCase = true)
        val matchesMode = historyModeFilter == "ALL" || normalizePaymentMode(e.paymentMode) == historyModeFilter
        val matchesQuery =
          q.isEmpty() ||
            e.party.lowercase().contains(q) ||
            e.category.lowercase().contains(q) ||
            e.detail.lowercase().contains(q) ||
            e.siteName.lowercase().contains(q) ||
            e.subSiteName.orEmpty().lowercase().contains(q)
        matchesSite && matchesSub && matchesParty && matchesMode && matchesQuery
      }
    }

  val historyTotalEkun: Long
    get() {
      if (!historyPartyFilter.isNullOrBlank()) return 0L
      val sub = historyActiveSubSite
      if (sub != null) return sub.ekunAmount
      val site = historyActiveSite
      if (site != null) {
        val sum = historyAvailableSubSites.sumOf { it.ekunAmount }
        return if (sum > 0L) sum else site.ekunAmount
      }
      return allSitesTotalEkun
    }

  val historyTotalPaid: Long
    get() = historyFilteredEntries.sumOf { it.paidAmount }

  val historyTotalBaaki: Long?
    get() = if (historyTotalEkun > 0L) historyTotalEkun - historyTotalPaid else null

  val historyCashPaid: Long
    get() = historyFilteredEntries.filter { normalizePaymentMode(it.paymentMode) == "CASH" }.sumOf { it.paidAmount }

  val historyOnlinePaid: Long
    get() = historyFilteredEntries.filter { normalizePaymentMode(it.paymentMode) != "CASH" }.sumOf { it.paidAmount }
}

class SiteKhataViewModel(
  private val repository: SiteKhataRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _selectedSiteId = MutableStateFlow<String?>(null)
  private val _selectedSubSiteId = MutableStateFlow<String?>(null)
  private val _ledgerTab = MutableStateFlow(LedgerTab.ENTRIES)
  private val _historySiteId = MutableStateFlow<String?>(null)
  private val _historySubSiteId = MutableStateFlow<String?>(null)
  private val _historyPartyFilter = MutableStateFlow<String?>(null)
  private val _historyModeFilter = MutableStateFlow("ALL")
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
      repository.observeFirmName(currentUserId),
    ) { sites, entries, subSites, firmName ->
      LedgerDataState.Ready(sites = sites, entries = entries, subSites = subSites, firmName = firmName) as LedgerDataState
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
    combine(_selectedSiteId, _selectedSubSiteId, _ledgerTab) { siteId, subSiteId, tab ->
      LedgerControls(siteId, subSiteId, tab)
    }

  private val historyControlsFlow =
    combine(
      _historySiteId,
      _historySubSiteId,
      _historyPartyFilter,
      _historyModeFilter,
      _historySearchQuery,
    ) { siteId, subSiteId, party, mode, query ->
      HistoryControls(siteId, subSiteId, party, mode, query)
    }

  private val uiMiscFlow =
    combine(_homeSearchQuery, _isHomeSearchVisible, _isSubmitting, _statusBanner) { homeQ, showHomeS, sub, banner ->
      UiMisc(homeQ, showHomeS, sub, banner)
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
        ledgerCtrl.selectedSiteId?.takeIf { id -> sites.any { it.id == id && !it.isDeleted } }
          ?: sites.firstOrNull { !it.isDeleted }?.id
      val effectiveSubSiteId =
        ledgerCtrl.selectedSubSiteId?.takeIf { id ->
          subSites.any { it.id == id && it.parentSiteId == effectiveSiteId && !it.isDeleted }
        }
      val effectiveHistorySiteId =
        historyCtrl.siteId?.takeIf { id -> sites.any { it.id == id && !it.isDeleted } }
      val effectiveHistorySubSiteId =
        historyCtrl.subSiteId?.takeIf { id ->
          subSites.any { it.id == id && it.parentSiteId == effectiveHistorySiteId && !it.isDeleted }
        }
      SiteKhataUiState(
        dataState = dataState,
        selectedSiteId = effectiveSiteId,
        selectedSubSiteId = effectiveSubSiteId,
        ledgerTab = ledgerCtrl.tab,
        historySiteId = effectiveHistorySiteId,
        historySubSiteId = effectiveHistorySubSiteId,
        historyPartyFilter = historyCtrl.party,
        historyModeFilter = historyCtrl.mode,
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
      repository.ensureProfileExists(currentUserId)
    }
  }

  fun updateFirmName(name: String) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val res = repository.updateFirmName(currentUserId, name)
      _isSubmitting.value = false
      res.fold(
        onSuccess = { showStatusBanner("Firm / PDF naam update ho gaya!", true) },
        onFailure = { showStatusBanner(friendlyErrorMessage(it, "Naam update nahi hua."), false) },
      )
    }
  }

  fun selectSite(siteId: String) {
    _selectedSiteId.value = siteId
    _selectedSubSiteId.value = null
  }

  fun selectSubSite(subSiteId: String?) {
    _selectedSubSiteId.value = subSiteId
  }

  fun saveSubSite(
    parentSiteId: String,
    existingId: String?,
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
    onDone: () -> Unit = {},
  ) {
    if (_isSubmitting.value) return
    viewModelScope.launch {
      _isSubmitting.value = true
      val res = repository.saveSubSite(
        userId = currentUserId,
        parentSiteId = parentSiteId,
        existingId = existingId,
        name = name,
        ekunAmount = ekunAmount,
        estimatedCost = estimatedCost,
        gaavSite = gaavSite,
        yojanaLevel = yojanaLevel,
        yojanaName = yojanaName,
        workName = workName,
        workDetail = workDetail,
        tollPercent = tollPercent,
        mistriName = mistriName,
        workMode = workMode,
      )
      _isSubmitting.value = false
      res.fold(
        onSuccess = { id ->
          if (existingId.isNullOrBlank()) _selectedSubSiteId.value = id
          showStatusBanner(if (existingId.isNullOrBlank()) "Sub-site \"$name\" add ho gaya!" else "Sub-site update ho gaya!", true)
          onDone()
        },
        onFailure = { showStatusBanner(friendlyErrorMessage(it, "Sub-site save nahi hua."), false) },
      )
    }
  }

  fun savePdfHeaderMeta(
    siteId: String?,
    subSiteId: String?,
    gaavSite: String,
    estimatedCost: String,
    ekunAmount: Long,
    yojanaLevel: String,
    yojanaName: String,
    workName: String,
    workDetail: String,
    tollPercent: Double,
    mistriName: String,
    workMode: String,
  ) {
    viewModelScope.launch {
      if (!subSiteId.isNullOrBlank() && !siteId.isNullOrBlank()) {
        val existing = uiState.value.subSites.firstOrNull { it.id == subSiteId } ?: return@launch
        repository.saveSubSite(
          userId = currentUserId,
          parentSiteId = siteId,
          existingId = subSiteId,
          name = existing.name,
          ekunAmount = ekunAmount,
          estimatedCost = estimatedCost,
          gaavSite = gaavSite,
          yojanaLevel = yojanaLevel,
          yojanaName = yojanaName,
          workName = workName,
          workDetail = workDetail,
          tollPercent = tollPercent,
          mistriName = mistriName,
          workMode = workMode,
        )
      } else if (!siteId.isNullOrBlank()) {
        repository.updateSiteProjectMeta(
          userId = currentUserId,
          siteId = siteId,
          gaavSite = gaavSite,
          estimatedCost = estimatedCost,
          ekunAmount = ekunAmount,
          yojanaLevel = yojanaLevel,
          yojanaName = yojanaName,
          workName = workName,
          workDetail = workDetail,
          tollPercent = tollPercent,
          mistriName = mistriName,
          workMode = workMode,
        )
      }
    }
  }

  fun setLedgerTab(tab: LedgerTab) {
    _ledgerTab.value = tab
  }

  fun setHistorySiteFilter(siteId: String?) {
    _historySiteId.value = siteId
    _historySubSiteId.value = null
  }

  fun setHistorySubSiteFilter(subSiteId: String?) {
    _historySubSiteId.value = subSiteId
  }

  fun setHistoryPartyFilter(party: String?) {
    _historyPartyFilter.value = party?.takeIf { it.isNotBlank() }
  }

  fun setHistoryModeFilter(mode: String) {
    _historyModeFilter.value = mode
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
          showStatusBanner("Site \"$name\" ban gayi!", isSuccess = true)
          onCreated(newId)
        },
        onFailure = { error ->
          showStatusBanner(friendlyErrorMessage(error, "Site create nahi hui."), isSuccess = false)
        },
      )
    }
  }

  fun addHisabEntry(
    site: Site,
    category: String,
    party: String,
    detail: String,
    quantity: Double?,
    unit: String,
    note: String,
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
        repository.addHisabEntry(
          userId = currentUserId,
          siteId = site.id,
          siteName = site.shortCode.ifBlank { site.name },
          category = category,
          party = party,
          detail = detail,
          quantity = quantity,
          unit = unit,
          note = note,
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
          showStatusBanner("Hisab save ho gaya! Live cloud sync complete.", isSuccess = true)
          onSuccess()
        },
        onFailure = { error ->
          val msg = friendlyErrorMessage(error, "Entry save nahi hui.")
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
    quantity: Double?,
    unit: String,
    note: String,
    paidAmount: Long,
    paymentMode: String,
    newReceiptBase64: String? = null,
    removeReceipt: Boolean = false,
    onSuccess: () -> Unit = {},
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
          quantity = quantity,
          unit = unit,
          note = note,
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
          showStatusBanner("Entry update ho gayi!", isSuccess = true)
          onSuccess()
        },
        onFailure = { error ->
          showStatusBanner(friendlyErrorMessage(error, "Entry update nahi hui."), isSuccess = false)
        },
      )
    }
  }

  fun deleteEntry(entryId: String) = setEntryDeleted(entryId, deleted = true)

  fun setSiteDeleted(siteId: String, deleted: Boolean) {
    runDeleteAction(
      successMessage = if (deleted) "Site Recycle Bin mein move ho gayi." else "Site restore ho gayi!",
      fallback = "Action failed.",
    ) { repository.setSiteDeleted(currentUserId, siteId, deleted) }
  }

  fun setSubSiteDeleted(subSiteId: String, deleted: Boolean) {
    runDeleteAction(
      successMessage = if (deleted) "Sub-site Recycle Bin mein move ho gaya." else "Sub-site restore ho gaya!",
      fallback = "Action failed.",
    ) { repository.setSubSiteDeleted(currentUserId, subSiteId, deleted) }
  }

  fun setEntryDeleted(entryId: String, deleted: Boolean) {
    runDeleteAction(
      successMessage = if (deleted) "Entry Recycle Bin mein move ho gayi." else "Entry restore ho gayi!",
      fallback = "Action failed.",
    ) { repository.setEntryDeleted(currentUserId, entryId, deleted) }
    if (deleted) receiptCache.remove(entryId)
  }

  fun permanentlyDeleteSite(siteId: String) {
    runDeleteAction("Site hamesha ke liye delete ho gayi.", "Delete failed.") {
      repository.permanentlyDeleteSite(currentUserId, siteId)
    }
  }

  fun permanentlyDeleteSubSite(subSiteId: String) {
    runDeleteAction("Sub-site hamesha ke liye delete ho gaya.", "Delete failed.") {
      repository.permanentlyDeleteSubSite(currentUserId, subSiteId)
    }
  }

  fun permanentlyDeleteEntry(entryId: String) {
    runDeleteAction("Entry hamesha ke liye delete ho gayi.", "Delete failed.") {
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
        onSuccess = { showStatusBanner(successMessage, isSuccess = true) },
        onFailure = { showStatusBanner(friendlyErrorMessage(it, fallback), isSuccess = false) },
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
          if (!base64.isNullOrBlank()) receiptCache[entryId] = base64
          onResult(base64)
        },
        onFailure = {
          showStatusBanner("Receipt load nahi ho saki.", isSuccess = false)
          onResult(null)
        },
      )
    }
  }

  private fun friendlyErrorMessage(error: Throwable, fallback: String): String {
    val raw = error.message.orEmpty()
    return when {
      raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
        "Permission denied: Firebase Rules check karein."
      raw.isNotBlank() -> raw
      else -> fallback
    }
  }

  private data class LedgerControls(
    val selectedSiteId: String?,
    val selectedSubSiteId: String?,
    val tab: LedgerTab,
  )

  private data class HistoryControls(
    val siteId: String?,
    val subSiteId: String?,
    val party: String?,
    val mode: String,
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