package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import com.example.data.EditorSettings
import com.example.ui.components.AppIcons
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.navigation.AppDestination
import com.example.ui.navigation.DetailRoutes
import com.example.ui.screens.ChunkInspectorScreen
import com.example.ui.screens.ClubDetailScreen
import com.example.ui.screens.ClubsScreen
import com.example.ui.screens.CompareSavesScreen
import com.example.ui.screens.CompetitionDetailScreen
import com.example.ui.screens.CompetitionsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.NationDetailScreen
import com.example.ui.screens.NationsScreen
import com.example.ui.screens.OpenSaveScreen
import com.example.ui.screens.PlayerDetailScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffDetailScreen
import com.example.ui.screens.StaffScreen
import com.example.ui.screens.TransfersScreen
import com.example.ui.theme.Fm21EditorTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as Fm21EditorApplication
        val factory = MainViewModel.Factory(app.saveRepository, app.settingsRepository)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            Fm21EditorTheme(themePreference = settings.themePreference) {
                Fm21EditorApp(viewModel = viewModel, settings = settings)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Fm21EditorApp(viewModel: MainViewModel, settings: EditorSettings) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val document by viewModel.activeDocument.collectAsStateWithLifecycle()
    val pendingPatches by viewModel.pendingPatches.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val saveHistory by viewModel.saveHistory.collectAsStateWithLifecycle()
    val editLogs by viewModel.editLogs.collectAsStateWithLifecycle()
    val comparisonResult by viewModel.comparisonResult.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val playerFilter by viewModel.playerFilter.collectAsStateWithLifecycle()
    val filteredPlayers by viewModel.filteredPlayers.collectAsStateWithLifecycle()
    val clubQuery by viewModel.clubQuery.collectAsStateWithLifecycle()
    val filteredClubs by viewModel.filteredClubs.collectAsStateWithLifecycle()
    val staffQuery by viewModel.staffQuery.collectAsStateWithLifecycle()
    val filteredStaff by viewModel.filteredStaff.collectAsStateWithLifecycle()
    val competitionQuery by viewModel.competitionQuery.collectAsStateWithLifecycle()
    val filteredCompetitions by viewModel.filteredCompetitions.collectAsStateWithLifecycle()
    val nationQuery by viewModel.nationQuery.collectAsStateWithLifecycle()
    val filteredNations by viewModel.filteredNations.collectAsStateWithLifecycle()
    val stringQuery by viewModel.stringSearchQuery.collectAsStateWithLifecycle()

    val openSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.openSaveUri(it) }
    }

    val compareSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.compareWithUri(it)
            navController.navigate(DetailRoutes.COMPARE_SAVES)
        }
    }

    val exportSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        uri?.let { viewModel.exportSaveUri(it) }
    }

    val triggerOpenSave = { openSaveLauncher.launch(arrayOf("*/*")) }
    val triggerCompareSave = { compareSaveLauncher.launch(arrayOf("*/*")) }
    val triggerExportSave = {
        val base = document?.metadata?.fileName?.substringBeforeLast(".") ?: "fm21_save"
        exportSaveLauncher.launch("${base}_edited.fmv")
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Dashboard.route

    val primaryRoutes = AppDestination.allPrimary.map { it.route }.toSet()
    val isPrimaryDestination = currentRoute in primaryRoutes
    val currentTitle = AppDestination.allPrimary.find { it.route == currentRoute }?.title
        ?: when {
            currentRoute.startsWith("player_detail") -> "Player Detail"
            currentRoute.startsWith("club_detail") -> "Club Detail"
            currentRoute.startsWith("staff_detail") -> "Staff Detail"
            currentRoute.startsWith("competition_detail") -> "Competition Detail"
            currentRoute.startsWith("nation_detail") -> "Nation Detail"
            currentRoute == DetailRoutes.COMPARE_SAVES -> "Compare .fmv Saves"
            currentRoute == DetailRoutes.CHUNK_INSPECTOR -> "Chunk & String Inspector"
            else -> "FM21 Touch Editor"
        }

    fun navigatePrimary(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 300.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "FM21 Touch Editor",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                    Text(
                        text = document?.metadata?.fileName ?: "No save loaded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    AppDestination.allPrimary.forEach { dest ->
                        NavigationDrawerItem(
                            icon = { Icon(dest.icon, contentDescription = dest.title) },
                            label = { Text(dest.title) },
                            selected = currentRoute == dest.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigatePrimary(dest.route)
                            },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("drawer_item_${dest.route}")
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.padding(top = 8.dp))
                        AppDestination.allPrimary.take(7).forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigatePrimary(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.title) },
                                label = { Text(dest.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = if (isWide) Modifier.weight(1f).fillMaxHeight() else Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = currentTitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                if (isPrimaryDestination) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("nav_drawer_button")
                                    ) {
                                        Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                                    }
                                } else {
                                    IconButton(
                                        onClick = { navController.popBackStack() },
                                        modifier = Modifier.testTag("nav_back_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                                    }
                                }
                            },
                            actions = {
                                if (document != null) {
                                    IconButton(
                                        onClick = triggerExportSave,
                                        modifier = Modifier.testTag("topbar_export_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (pendingPatches.isNotEmpty()) {
                                                    Badge { Text(pendingPatches.size.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(AppIcons.SaveAs, contentDescription = "Export edited .fmv")
                                        }
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!isWide && isPrimaryDestination) {
                            NavigationBar {
                                AppDestination.bottomBarItems.forEach { dest ->
                                    NavigationBarItem(
                                        selected = currentRoute == dest.route,
                                        onClick = { navigatePrimary(dest.route) },
                                        icon = { Icon(dest.icon, contentDescription = dest.title) },
                                        label = { Text(dest.title, maxLines = 1) },
                                        modifier = Modifier.testTag("bottom_nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isBusy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }

                        AnimatedVisibility(visible = banner != null) {
                            banner?.let { msg ->
                                Surface(
                                    color = if (msg.isError) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (msg.isError) MaterialTheme.colorScheme.onErrorContainer
                                            else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { viewModel.dismissBanner() }) {
                                            Icon(Icons.Default.Close, contentDescription = "Dismiss message")
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 960.dp)
                                .fillMaxWidth()
                                .align(Alignment.CenterHorizontally)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = AppDestination.Dashboard.route
                            ) {
                                composable(AppDestination.Dashboard.route) {
                                    DashboardScreen(
                                        document = document,
                                        pendingPatches = pendingPatches,
                                        saveHistory = saveHistory,
                                        editLogs = editLogs,
                                        onOpenSaveClick = triggerOpenSave,
                                        onExportSaveClick = triggerExportSave,
                                        onCompareSavesClick = triggerCompareSave,
                                        onOpenChunkInspector = { navController.navigate(DetailRoutes.CHUNK_INSPECTOR) },
                                        onNavigatePlayers = { navigatePrimary(AppDestination.Players.route) },
                                        onNavigateClubs = { navigatePrimary(AppDestination.Clubs.route) }
                                    )
                                }
                                composable(AppDestination.OpenSave.route) {
                                    OpenSaveScreen(
                                        document = document,
                                        pendingPatches = pendingPatches,
                                        backups = backups,
                                        editLogs = editLogs,
                                        onPickSaveFile = triggerOpenSave,
                                        onPickCompareFile = triggerCompareSave,
                                        onExportNewSave = triggerExportSave,
                                        onCreateBackup = { viewModel.createManualBackup() },
                                        onRestoreBackup = { viewModel.restoreBackup(it) },
                                        onDeleteBackup = { viewModel.deleteBackup(it) },
                                        onOpenChunkInspector = { navController.navigate(DetailRoutes.CHUNK_INSPECTOR) },
                                        onOpenCompareResults = { navController.navigate(DetailRoutes.COMPARE_SAVES) }
                                    )
                                }
                                composable(AppDestination.Players.route) {
                                    PlayersScreen(
                                        document = document,
                                        players = filteredPlayers,
                                        filter = playerFilter,
                                        onFilterChange = viewModel::updatePlayerFilter,
                                        onPlayerClick = { id -> navController.navigate(DetailRoutes.playerDetail(id)) },
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(
                                    route = DetailRoutes.PLAYER_DETAIL,
                                    arguments = listOf(navArgument("playerId") { type = NavType.IntType })
                                ) { entry ->
                                    val playerId = entry.arguments?.getInt("playerId") ?: -1
                                    val player = document?.players?.find { it.id == playerId }
                                    val orig = document?.originalSnapshotPlayers?.get(playerId)
                                    PlayerDetailScreen(
                                        player = player,
                                        originalPlayer = orig,
                                        strictValidation = settings.strictValidationEnabled,
                                        onSaveChanges = viewModel::savePlayer
                                    )
                                }
                                composable(AppDestination.Clubs.route) {
                                    ClubsScreen(
                                        document = document,
                                        clubs = filteredClubs,
                                        query = clubQuery,
                                        onQueryChange = viewModel::updateClubQuery,
                                        onClubClick = { id -> navController.navigate(DetailRoutes.clubDetail(id)) },
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(
                                    route = DetailRoutes.CLUB_DETAIL,
                                    arguments = listOf(navArgument("clubId") { type = NavType.IntType })
                                ) { entry ->
                                    val clubId = entry.arguments?.getInt("clubId") ?: -1
                                    val club = document?.clubs?.find { it.id == clubId }
                                    val orig = document?.originalSnapshotClubs?.get(clubId)
                                    ClubDetailScreen(
                                        club = club,
                                        originalClub = orig,
                                        strictValidation = settings.strictValidationEnabled,
                                        onSaveChanges = viewModel::saveClub
                                    )
                                }
                                composable(AppDestination.Staff.route) {
                                    StaffScreen(
                                        document = document,
                                        staffList = filteredStaff,
                                        query = staffQuery,
                                        onQueryChange = viewModel::updateStaffQuery,
                                        onStaffClick = { id -> navController.navigate(DetailRoutes.staffDetail(id)) },
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(
                                    route = DetailRoutes.STAFF_DETAIL,
                                    arguments = listOf(navArgument("staffId") { type = NavType.IntType })
                                ) { entry ->
                                    val staffId = entry.arguments?.getInt("staffId") ?: -1
                                    val staff = document?.staff?.find { it.id == staffId }
                                    val orig = document?.originalSnapshotStaff?.get(staffId)
                                    StaffDetailScreen(
                                        staff = staff,
                                        originalStaff = orig,
                                        strictValidation = settings.strictValidationEnabled,
                                        onSaveChanges = viewModel::saveStaff
                                    )
                                }
                                composable(AppDestination.Competitions.route) {
                                    CompetitionsScreen(
                                        document = document,
                                        competitions = filteredCompetitions,
                                        query = competitionQuery,
                                        onQueryChange = viewModel::updateCompetitionQuery,
                                        onCompetitionClick = { id -> navController.navigate(DetailRoutes.competitionDetail(id)) },
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(
                                    route = DetailRoutes.COMPETITION_DETAIL,
                                    arguments = listOf(navArgument("compId") { type = NavType.IntType })
                                ) { entry ->
                                    val compId = entry.arguments?.getInt("compId") ?: -1
                                    val comp = document?.competitions?.find { it.id == compId }
                                    val orig = document?.originalSnapshotCompetitions?.get(compId)
                                    CompetitionDetailScreen(
                                        competition = comp,
                                        originalCompetition = orig,
                                        onSaveChanges = viewModel::saveCompetition
                                    )
                                }
                                composable(AppDestination.Nations.route) {
                                    NationsScreen(
                                        document = document,
                                        nations = filteredNations,
                                        query = nationQuery,
                                        onQueryChange = viewModel::updateNationQuery,
                                        onNationClick = { id -> navController.navigate(DetailRoutes.nationDetail(id)) },
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(
                                    route = DetailRoutes.NATION_DETAIL,
                                    arguments = listOf(navArgument("nationId") { type = NavType.IntType })
                                ) { entry ->
                                    val nationId = entry.arguments?.getInt("nationId") ?: -1
                                    val nation = document?.nations?.find { it.id == nationId }
                                    val orig = document?.originalSnapshotNations?.get(nationId)
                                    NationDetailScreen(
                                        nation = nation,
                                        originalNation = orig,
                                        onSaveChanges = viewModel::saveNation
                                    )
                                }
                                composable(AppDestination.Transfers.route) {
                                    TransfersScreen(
                                        document = document,
                                        onExecuteTransfer = viewModel::transferPlayer,
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(AppDestination.Finance.route) {
                                    FinanceScreen(
                                        document = document,
                                        onSaveClubFinance = viewModel::saveClub,
                                        onOpenSaveClick = triggerOpenSave
                                    )
                                }
                                composable(AppDestination.Settings.route) {
                                    SettingsScreen(
                                        settings = settings,
                                        onThemeChange = viewModel::setThemePreference,
                                        onAutoBackupChange = viewModel::setAutoBackup,
                                        onStrictValidationChange = viewModel::setStrictValidation
                                    )
                                }
                                composable(DetailRoutes.COMPARE_SAVES) {
                                    CompareSavesScreen(comparison = comparisonResult)
                                }
                                composable(DetailRoutes.CHUNK_INSPECTOR) {
                                    ChunkInspectorScreen(
                                        document = document,
                                        stringQuery = stringQuery,
                                        onStringQueryChange = viewModel::updateStringSearchQuery
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
