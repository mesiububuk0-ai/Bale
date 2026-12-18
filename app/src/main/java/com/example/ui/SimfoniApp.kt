package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.SnapshotBatch

enum class AppTab(
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  BERANDA(R.string.nav_beranda, Icons.Filled.Home, Icons.Outlined.Home, "nav_beranda"),
  AKADEMIK(R.string.nav_akademik, Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_akademik"),
  MUHAFADZOH(
    R.string.nav_muhafadzoh,
    Icons.Filled.AutoStories,
    Icons.Outlined.AutoStories,
    "nav_muhafadzoh",
  ),
  SYAHRIYAH(
    R.string.nav_syahriyah,
    Icons.Filled.AccountBalanceWallet,
    Icons.Outlined.AccountBalanceWallet,
    "nav_syahriyah",
  ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimfoniApp(
  viewModel: MadrasahViewModel,
  userDisplayName: String,
  userEmail: String?,
) {
  var currentTab by rememberSaveable { mutableStateOf(AppTab.BERANDA) }
  var showProfileDialog by remember { mutableStateOf(false) }

  // Return to Beranda tab on system Back when viewing secondary tabs
  BackHandler(enabled = currentTab != AppTab.BERANDA) {
    currentTab = AppTab.BERANDA
  }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(viewModel) {
    viewModel.snackbarMessages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
  val selectedMarhalah by viewModel.selectedMarhalah.collectAsStateWithLifecycle()
  val selectedSantriId by viewModel.selectedSantriId.collectAsStateWithLifecycle()
  val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
  val pendingWrites by viewModel.pendingWritesCount.collectAsStateWithLifecycle()

  val santriState by viewModel.santriState.collectAsStateWithLifecycle()
  val kitabState by viewModel.kitabState.collectAsStateWithLifecycle()
  val presensiState by viewModel.presensiState.collectAsStateWithLifecycle()
  val muhafadzohState by viewModel.muhafadzohState.collectAsStateWithLifecycle()
  val syahriyahState by viewModel.syahriyahState.collectAsStateWithLifecycle()
  val pengumumanState by viewModel.pengumumanState.collectAsStateWithLifecycle()
  val evaluasiState by viewModel.evaluasiState.collectAsStateWithLifecycle()

  val santriList = (santriState as? UiState.Success<SnapshotBatch<com.example.data.Santri>>)?.data?.items.orEmpty()
  val kitabList = (kitabState as? UiState.Success)?.data?.items.orEmpty()
  val presensiList = (presensiState as? UiState.Success)?.data?.items.orEmpty()
  val muhafadzohList = (muhafadzohState as? UiState.Success)?.data?.items.orEmpty()
  val syahriyahList = (syahriyahState as? UiState.Success)?.data?.items.orEmpty()
  val pengumumanList = (pengumumanState as? UiState.Success)?.data?.items.orEmpty()
  val evaluasiList = (evaluasiState as? UiState.Success)?.data?.items.orEmpty()

  val isInitialLoading =
    santriState is UiState.Loading && kitabState is UiState.Loading && presensiState is UiState.Loading

  val firstError =
    listOf(santriState, kitabState, presensiState, muhafadzohState, syahriyahState)
      .filterIsInstance<UiState.Error>()
      .firstOrNull()

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 600.dp

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "Simfoni Al-Hikam",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Madrasah Diniyah Salafiyah",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            SyncStatusPill(
              isOnline = isOnline,
              pendingWrites = pendingWrites,
              modifier = Modifier.padding(end = 4.dp),
            )
            IconButton(
              onClick = { showProfileDialog = true },
              modifier = Modifier.testTag("profile_menu_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = stringResource(R.string.cd_profile_menu),
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
        )
      },
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!isExpanded) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isExpanded) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
            when {
              isInitialLoading -> {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  CircularProgressIndicator()
                  Text(
                    text = "Menyiapkan data Madrasah Al-Hikam...",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                  )
                }
              }
              firstError != null && santriList.isEmpty() -> {
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier.fillMaxWidth().padding(20.dp),
                ) {
                  Text(
                    text = "Gagal memuat data: ${firstError.message}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp),
                  )
                }
              }
              else -> {
                when (currentTab) {
                  AppTab.BERANDA ->
                    BerandaScreen(
                      activeRole = activeRole,
                      onSelectRole = viewModel::setRole,
                      userDisplayName = userDisplayName,
                      santriList = santriList,
                      selectedSantriId = selectedSantriId,
                      onSelectSantriId = viewModel::setSelectedSantriId,
                      kitabList = kitabList,
                      presensiList = presensiList,
                      muhafadzohList = muhafadzohList,
                      syahriyahList = syahriyahList,
                      pengumumanList = pengumumanList,
                      evaluasiList = evaluasiList,
                      onPublishPengumuman = viewModel::publishPengumuman,
                      onSaveEvaluasi = viewModel::saveEvaluasi,
                      onNavigateToTab = { currentTab = it },
                    )
                  AppTab.AKADEMIK ->
                    AkademikScreen(
                      activeRole = activeRole,
                      selectedMarhalah = selectedMarhalah,
                      onSelectMarhalah = viewModel::setMarhalahFilter,
                      santriList = santriList,
                      kitabList = kitabList,
                      presensiList = presensiList,
                      defaultUstadzName = userDisplayName.ifBlank { "Ust. H. Mansur" },
                      onRecordPresensi = viewModel::recordPresensi,
                      onAddKitab = viewModel::addKitab,
                      onIncrementKitabProgress = viewModel::incrementKitabProgress,
                    )
                  AppTab.MUHAFADZOH ->
                    MuhafadzohScreen(
                      activeRole = activeRole,
                      selectedMarhalah = selectedMarhalah,
                      onSelectMarhalah = viewModel::setMarhalahFilter,
                      santriList = santriList,
                      muhafadzohList = muhafadzohList,
                      defaultUstadzName = userDisplayName.ifBlank { "Ust. Abdurrahman" },
                      onRecordMuhafadzoh = viewModel::recordMuhafadzoh,
                    )
                  AppTab.SYAHRIYAH ->
                    SyahriyahScreen(
                      activeRole = activeRole,
                      selectedMarhalah = selectedMarhalah,
                      onSelectMarhalah = viewModel::setMarhalahFilter,
                      santriList = santriList,
                      syahriyahList = syahriyahList,
                      onCreateInvoice = viewModel::createSyahriyahInvoice,
                      onSubmitPayment = viewModel::submitSyahriyahPayment,
                      onVerifyPayment = viewModel::verifySyahriyahPayment,
                    )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showProfileDialog) {
    ProfileAndMasterDataDialog(
      userDisplayName = userDisplayName,
      userEmail = userEmail,
      activeRole = activeRole,
      onSelectRole = viewModel::setRole,
      santriList = santriList,
      onAddSantri = viewModel::addSantri,
      onSignOut = { signOutUser(credentialManager = credentialManager, scope = scope) },
      onDismiss = { showProfileDialog = false },
    )
  }
}
