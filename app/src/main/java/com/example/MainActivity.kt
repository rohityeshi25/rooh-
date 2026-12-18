package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.SiteKhataRepository
import com.example.ui.components.CreateSiteBottomSheet
import com.example.ui.components.SitePickerBottomSheet
import com.example.ui.screens.AddHisabEntryScreen
import com.example.ui.screens.AllSitesHomeScreen
import com.example.ui.screens.FullHisabHistoryScreen
import com.example.ui.screens.SiteLedgerScreen
import com.example.ui.theme.SiteKhataTheme
import com.example.ui.theme.extendedColors
import com.example.viewmodel.SiteKhataViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import androidx.core.view.WindowCompat

const val ROUTE_ALL_SITES = "all_sites_home"
const val ROUTE_SITE_LEDGER = "site_ledger"
const val ROUTE_HISTORY = "full_hisab_history"
const val ROUTE_ADD_ENTRY = "add_hisab_entry"

private data class TopLevelDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val TOP_LEVEL_DESTINATIONS =
  listOf(
    TopLevelDestination(
      route = ROUTE_ALL_SITES,
      labelRes = R.string.nav_sites,
      selectedIcon = Icons.Filled.Apartment,
      unselectedIcon = Icons.Outlined.Apartment,
      testTag = "nav_sites",
    ),
    TopLevelDestination(
      route = ROUTE_SITE_LEDGER,
      labelRes = R.string.nav_ledger,
      selectedIcon = Icons.Filled.AccountBalanceWallet,
      unselectedIcon = Icons.Outlined.AccountBalanceWallet,
      testTag = "nav_ledger",
    ),
    TopLevelDestination(
      route = ROUTE_HISTORY,
      labelRes = R.string.nav_history,
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_history",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val themePreferences = getSharedPreferences("sitekhata_preferences", MODE_PRIVATE)
    setContent {
      val systemDark = isSystemInDarkTheme()
      var isDarkTheme by remember {
        mutableStateOf(themePreferences.getBoolean("dark_theme", systemDark))
      }
      SideEffect {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDarkTheme
        controller.isAppearanceLightNavigationBars = !isDarkTheme
      }
      SiteKhataTheme(darkTheme = isDarkTheme) {
        SiteKhataAppRoot(
          isDarkTheme = isDarkTheme,
          onDarkThemeChange = { enabled ->
            isDarkTheme = enabled
            themePreferences.edit().putBoolean("dark_theme", enabled).apply()
          },
        )
      }
    }
  }
}

@Composable
private fun SiteKhataAppRoot(
  isDarkTheme: Boolean,
  onDarkThemeChange: (Boolean) -> Unit,
) {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    key(uid) {
      SiteKhataMainShell(
        currentUserId = uid,
        userEmail = user.email,
        isDarkTheme = isDarkTheme,
        onDarkThemeChange = onDarkThemeChange,
      )
    }
  }
}

@Composable
private fun SiteKhataMainShell(
  currentUserId: String,
  userEmail: String?,
  isDarkTheme: Boolean,
  onDarkThemeChange: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: SiteKhataViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            SiteKhataViewModel(
              repository = SiteKhataRepository(db),
              currentUserId = currentUserId,
            )
          }
        },
    )

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_ALL_SITES
  val isTopLevelRoute = currentRoute != ROUTE_ADD_ENTRY

  var showCreateSiteSheet by remember { mutableStateOf(false) }
  var showLedgerSitePicker by remember { mutableStateOf(false) }
  var showHistorySitePicker by remember { mutableStateOf(false) }
  var addEntryInitialCategory by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(uiState.statusBanner?.timestampMillis) {
    if (uiState.statusBanner != null) {
      delay(3400L)
      viewModel.clearStatusBanner()
    }
  }

  fun navigateTopLevel(route: String) {
    if (navController.currentDestination?.route == route) return
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun safePopBack() {
    if (navController.previousBackStackEntry != null) {
      navController.popBackStack()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 840.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.surface,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (isTopLevelRoute && !useNavigationRail) {
          SiteKhataBottomBar(
            currentRoute = currentRoute,
            onNavigate = { route -> navigateTopLevel(route) },
          )
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        Row(modifier = Modifier.fillMaxSize()) {
          if (isTopLevelRoute && useNavigationRail) {
            SiteKhataNavRail(
              currentRoute = currentRoute,
              onNavigate = { route -> navigateTopLevel(route) },
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          }

          Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            NavHost(
              navController = navController,
              startDestination = ROUTE_ALL_SITES,
            ) {
              composable(ROUTE_ALL_SITES) {
                AllSitesHomeScreen(
                  uiState = uiState,
                  userEmail = userEmail,
                  onOpenSiteLedger = { siteId ->
                    viewModel.selectSite(siteId)
                    navigateTopLevel(ROUTE_SITE_LEDGER)
                  },
                  onOpenPartyHistory = { siteId, party ->
                    viewModel.setHistorySiteFilter(siteId)
                    viewModel.setHistorySearchQuery(party)
                    navigateTopLevel(ROUTE_HISTORY)
                  },
                  onNewSiteClick = { showCreateSiteSheet = true },
                  onAddHisabClick = {
                    addEntryInitialCategory = null
                    navController.navigate(ROUTE_ADD_ENTRY) { launchSingleTop = true }
                  },
                  onToggleSearch = { viewModel.toggleHomeSearch() },
                  onSearchQueryChange = { viewModel.setHomeSearchQuery(it) },
                  isDarkTheme = isDarkTheme,
                  onDarkThemeChange = onDarkThemeChange,
                  onRestoreSite = { viewModel.setSiteDeleted(it, deleted = false) },
                  onRestoreSubSite = { viewModel.setSubSiteDeleted(it, deleted = false) },
                  onRestoreEntry = { viewModel.setEntryDeleted(it, deleted = false) },
                  onDeleteSiteForever = viewModel::permanentlyDeleteSite,
                  onDeleteSubSiteForever = viewModel::permanentlyDeleteSubSite,
                  onDeleteEntryForever = viewModel::permanentlyDeleteEntry,
                  onSignOutClick = {
                    signOut(credentialManager = credentialManager, scope = scope)
                  },
                )
              }

              composable(ROUTE_SITE_LEDGER) {
                SiteLedgerScreen(
                  uiState = uiState,
                  onSwitchSiteClick = { showLedgerSitePicker = true },
                  onSelectSubSite = { viewModel.selectSubSite(it) },
                  onAddSubSite = { viewModel.createSubSite(it) },
                  onDeleteSite = { viewModel.setSiteDeleted(it, deleted = true) },
                  onDeleteSubSite = { viewModel.setSubSiteDeleted(it, deleted = true) },
                  onAddEntryClick = { preselectedCategory ->
                    addEntryInitialCategory = preselectedCategory
                    navController.navigate(ROUTE_ADD_ENTRY) { launchSingleTop = true }
                  },
                  onSelectTab = { viewModel.setLedgerTab(it) },
                  onSelectCategoryFilter = { viewModel.setCategoryFilter(it) },
                  onSelectCategorySort = { viewModel.setCategorySort(it) },
                  onRecordPayment = { site, category, party, note, amount, mode, receiptBase64, subSiteId, subSiteName ->
                    viewModel.recordPayment(
                      site = site,
                      category = category,
                      party = party,
                      detail = note,
                      paidAmount = amount,
                      paymentMode = mode,
                      receiptImageBase64 = receiptBase64,
                      subSiteId = subSiteId,
                      subSiteName = subSiteName,
                    )
                  },
                  onEditEntry = { existing, category, party, detail, billAmt, paidAmt, mode, newReceipt, removeReceipt ->
                    viewModel.updateEntry(
                      existing = existing,
                      category = category,
                      party = party,
                      detail = detail,
                      billAmount = billAmt,
                      paidAmount = paidAmt,
                      paymentMode = mode,
                      newReceiptBase64 = newReceipt,
                      removeReceipt = removeReceipt,
                    )
                  },
                  onDeleteEntry = { entryId -> viewModel.deleteEntry(entryId) },
                  onLoadReceipt = { entryId, inlineFallback, onResult ->
                    viewModel.loadReceiptForEntry(entryId, inlineFallback, onResult)
                  },
                )
              }

              composable(ROUTE_HISTORY) {
                FullHisabHistoryScreen(
                  uiState = uiState,
                  onSwitchSiteFilterClick = { showHistorySitePicker = true },
                  onSearchQueryChange = { viewModel.setHistorySearchQuery(it) },
                  onSelectTypeFilter = { viewModel.setHistoryTypeFilter(it) },
                  onEditEntry = { existing, category, party, detail, billAmt, paidAmt, mode, newReceipt, removeReceipt ->
                    viewModel.updateEntry(
                      existing = existing,
                      category = category,
                      party = party,
                      detail = detail,
                      billAmount = billAmt,
                      paidAmount = paidAmt,
                      paymentMode = mode,
                      newReceiptBase64 = newReceipt,
                      removeReceipt = removeReceipt,
                    )
                  },
                  onDeleteEntry = { entryId -> viewModel.deleteEntry(entryId) },
                  onLoadReceipt = { entryId, inlineFallback, onResult ->
                    viewModel.loadReceiptForEntry(entryId, inlineFallback, onResult)
                  },
                  onNotifyUser = { msg, ok -> viewModel.showStatusBanner(msg, ok) },
                )
              }

              composable(ROUTE_ADD_ENTRY) {
                AddHisabEntryScreen(
                  activeSite = uiState.activeSite,
                  subSites = uiState.activeSiteSubSites,
                  initialSubSiteId = uiState.selectedSubSiteId,
                  initialCategory = addEntryInitialCategory,
                  isSubmitting = uiState.isSubmitting,
                  onBackClick = { safePopBack() },
                  onSwitchSiteClick = { showLedgerSitePicker = true },
                  onSaveEntry = { site, category, party, detail, billAmount, paidAmount, mode, receiptBase64, entryTimeMillis, subSiteId, subSiteName, onFailed ->
                    viewModel.addBillEntry(
                      site = site,
                      category = category,
                      party = party,
                      detail = detail,
                      billAmount = billAmount,
                      paidAmount = paidAmount,
                      paymentMode = mode,
                      receiptImageBase64 = receiptBase64,
                      entryTimeMillis = entryTimeMillis,
                      subSiteId = subSiteId,
                      subSiteName = subSiteName,
                      onSuccess = { safePopBack() },
                      onError = onFailed,
                    )
                  },
                )
              }
            }
          }
        }

        // Instant Emerald Green / Error Confirmation Toast Banner
        val banner = uiState.statusBanner
        val bannerColor =
          if (banner?.isSuccess == true) MaterialTheme.extendedColors.success
          else MaterialTheme.colorScheme.error
        val bannerContentColor =
          if (banner?.isSuccess == true) MaterialTheme.extendedColors.onSuccess
          else MaterialTheme.colorScheme.onError
        AnimatedVisibility(
          visible = banner != null,
          enter = slideInVertically { -it } + fadeIn(),
          exit = slideOutVertically { -it } + fadeOut(),
          modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          if (banner != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = bannerColor,
              shadowElevation = 6.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = if (banner.isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                  contentDescription = null,
                  tint = bannerContentColor,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = banner.message,
                  style = MaterialTheme.typography.labelLarge,
                  color = bannerContentColor,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCreateSiteSheet) {
    CreateSiteBottomSheet(
      isSubmitting = uiState.isSubmitting,
      onDismiss = { showCreateSiteSheet = false },
      onCreateSite = { name, shortCode, iconType ->
        viewModel.createSite(name = name, shortCode = shortCode, iconType = iconType) {
          showCreateSiteSheet = false
        }
      },
    )
  }

  if (showLedgerSitePicker) {
    SitePickerBottomSheet(
      sites = uiState.sites,
      selectedSiteId = uiState.activeSite?.id,
      includeAllSitesOption = false,
      onDismiss = { showLedgerSitePicker = false },
      onSelectSite = { siteId ->
        if (siteId != null) viewModel.selectSite(siteId)
      },
      onCreateNewSiteClick = { showCreateSiteSheet = true },
    )
  }

  if (showHistorySitePicker) {
    SitePickerBottomSheet(
      sites = uiState.sites,
      selectedSiteId = uiState.historySiteId,
      includeAllSitesOption = true,
      onDismiss = { showHistorySitePicker = false },
      onSelectSite = { siteId -> viewModel.setHistorySiteFilter(siteId) },
      onCreateNewSiteClick = { showCreateSiteSheet = true },
    )
  }
}

@Composable
private fun SiteKhataBottomBar(
  currentRoute: String,
  onNavigate: (String) -> Unit,
) {
  androidx.compose.foundation.layout.Column {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    NavigationBar(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
      contentColor = MaterialTheme.colorScheme.onSurface,
      windowInsets = WindowInsets.navigationBars,
      tonalElevation = 0.dp,
    ) {
      TOP_LEVEL_DESTINATIONS.forEach { dest ->
        val selected = currentRoute == dest.route
        NavigationBarItem(
          selected = selected,
          onClick = { onNavigate(dest.route) },
          icon = {
            Icon(
              imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = stringResource(dest.labelRes),
            )
          },
          label = {
            Text(
              text = stringResource(dest.labelRes),
              style = MaterialTheme.typography.labelSmall,
            )
          },
          colors =
            NavigationBarItemDefaults.colors(
              selectedIconColor = MaterialTheme.colorScheme.primary,
              selectedTextColor = MaterialTheme.colorScheme.primary,
              indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
              unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
              unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          modifier = Modifier.testTag(dest.testTag),
        )
      }
    }
  }
}

@Composable
private fun SiteKhataNavRail(
  currentRoute: String,
  onNavigate: (String) -> Unit,
) {
  NavigationRail(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    TOP_LEVEL_DESTINATIONS.forEach { dest ->
      val selected = currentRoute == dest.route
      NavigationRailItem(
        selected = selected,
        onClick = { onNavigate(dest.route) },
        icon = {
          Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = stringResource(dest.labelRes),
          )
        },
        label = {
          Text(
            text = stringResource(dest.labelRes),
            style = MaterialTheme.typography.labelSmall,
          )
        },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        modifier = Modifier.testTag(dest.testTag),
      )
    }
  }
}