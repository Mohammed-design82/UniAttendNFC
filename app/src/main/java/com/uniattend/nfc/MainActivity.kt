package com.uniattend.nfc

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uniattend.nfc.ui.i18n.ArStrings
import com.uniattend.nfc.ui.i18n.EnStrings
import com.uniattend.nfc.ui.i18n.LocalAppStrings
import com.uniattend.nfc.ui.screens.*
import com.uniattend.nfc.ui.theme.NavyPrimary
import com.uniattend.nfc.ui.theme.UniAttendTheme
import com.uniattend.nfc.ui.viewmodel.UniAttendViewModel
import kotlinx.coroutines.launch

private data class DrawerNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {

    private val viewModel: UniAttendViewModel by viewModels()
    private var nfcAdapter: NfcAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        setContent {
            val state by viewModel.uiState.collectAsState()
            val isAr = state.settings.language == "ar"
            val strings = if (isAr) ArStrings else EnStrings
            val layoutDir = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalLayoutDirection provides layoutDir
            ) {
                UniAttendTheme {
                    UniAttendAppShell(
                        viewModel = viewModel,
                        nfcSupported = nfcAdapter != null,
                        nfcEnabled = nfcAdapter?.isEnabled == true
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val adapter = nfcAdapter ?: return
        if (adapter.isEnabled) {
            val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
            adapter.enableReaderMode(this, this, flags, null)
        }
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    override fun onTagDiscovered(tag: Tag?) {
        val bytes = tag?.id ?: return
        val uidHex = bytes.joinToString("") { "%02X".format(it) }
        runOnUiThread {
            viewModel.onNfcTagScanned(uidHex)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniAttendAppShell(
    viewModel: UniAttendViewModel,
    nfcSupported: Boolean,
    nfcEnabled: Boolean
) {
    val state by viewModel.uiState.collectAsState()
    val s = LocalAppStrings.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo("dashboard") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val drawerItems = listOf(
        DrawerNavItem("dashboard", s.dashboard, Icons.Default.Dashboard),
        DrawerNavItem("nfc", s.nfcAttendance, Icons.Default.Nfc),
        DrawerNavItem("students", s.studentsMgmt, Icons.Default.People),
        DrawerNavItem("academics", s.academicMgmt, Icons.Default.AccountBalance),
        DrawerNavItem("schedule", s.weeklySchedule, Icons.Default.CalendarMonth),
        DrawerNavItem("lectures", s.lecturesMgmt, Icons.Default.Class),
        DrawerNavItem("logs", s.attendanceLog, Icons.Default.FactCheck),
        DrawerNavItem("reports", s.reportsExports, Icons.Default.Assessment),
        DrawerNavItem("cards", s.cardsVerify, Icons.Default.CreditCard),
        DrawerNavItem("backup", s.backupSync, Icons.Default.CloudSync),
        DrawerNavItem("settings", s.settingsLang, Icons.Default.Settings)
    )

    val currentTitle = drawerItems.find { it.route == currentRoute }?.label ?: s.appShortTitle

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(s.appTitleAr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Text(s.appTitleEn, style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                drawerItems.forEach { item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navigateTo(item.route)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(currentTitle, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        TextButton(onClick = {
                            viewModel.setLanguage(if (s.isAr) "en" else "ar")
                        }) {
                            Text(if (s.isAr) "EN" else "عربي", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val bottomItems = listOf(
                        Triple("dashboard", s.dashboard, Icons.Default.Dashboard),
                        Triple("nfc", s.nfcAttendance, Icons.Default.Nfc),
                        Triple("students", s.studentsMgmt, Icons.Default.People),
                        Triple("schedule", s.weeklySchedule, Icons.Default.CalendarMonth),
                        Triple("reports", s.reportsExports, Icons.Default.Assessment)
                    )
                    bottomItems.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = { navigateTo(route) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(navController = navController, startDestination = "dashboard") {
                    composable("dashboard") {
                        DashboardScreen(
                            state = state,
                            onStartAttendanceForLecture = { lecId ->
                                viewModel.selectLecture(lecId)
                                navigateTo("nfc")
                            },
                            onNavigate = { navigateTo(it) },
                            onAddAnnouncement = { t, b -> viewModel.addAnnouncement(t, b) },
                            onDeleteAnnouncement = { viewModel.deleteAnnouncement(it) }
                        )
                    }
                    composable("nfc") {
                        NfcAttendanceScreen(
                            state = state,
                            vm = viewModel,
                            nfcSupported = nfcSupported,
                            nfcEnabled = nfcEnabled
                        )
                    }
                    composable("students") {
                        StudentsScreen(state = state, vm = viewModel)
                    }
                    composable("academics") {
                        AcademicStructureScreen(state = state, vm = viewModel)
                    }
                    composable("schedule") {
                        WeeklyScheduleScreen(state = state, vm = viewModel)
                    }
                    composable("lectures") {
                        LecturesScreen(
                            state = state,
                            vm = viewModel,
                            onStartAttendanceForLecture = { lecId ->
                                viewModel.selectLecture(lecId)
                                navigateTo("nfc")
                            }
                        )
                    }
                    composable("logs") {
                        AttendanceLogScreen(state = state)
                    }
                    composable("reports") {
                        ReportsExportScreen(state = state, vm = viewModel)
                    }
                    composable("cards") {
                        CardsVerifyScreen(state = state, vm = viewModel)
                    }
                    composable("backup") {
                        BackupSyncScreen(state = state, vm = viewModel)
                    }
                    composable("settings") {
                        SettingsScreen(state = state, vm = viewModel)
                    }
                }
            }
        }
    }
}
