package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AppTab
import com.example.data.EngineeringTool
import com.example.data.ProjectRepository
import com.example.data.UiState
import com.example.data.signOutUser
import com.example.hardware.BleConnectionStatus
import com.example.hardware.LaserHardwareState
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.LocalWadeColors
import com.example.ui.tools.FullHouseToolSheet
import com.example.ui.tools.MaterialsToolSheet
import com.example.ui.tools.PythagorasToolSheet
import com.example.ui.tools.QuickWallToolSheet
import com.example.ui.tools.SpiritLevelToolSheet
import com.example.ui.tools.StakeOutToolSheet
import com.example.viewmodel.HardwareViewModel
import com.example.viewmodel.ProjectsViewModel
import com.example.viewmodel.ToolsViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MainShellScreen(
    currentUserId: String,
    userEmail: String?,
    hardwareVm: HardwareViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val projectsVm: ProjectsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ProjectsViewModel(ProjectRepository(db), currentUserId)
            }
        }
    )
    val toolsVm: ToolsViewModel = viewModel(key = "tools_$currentUserId")

    val settings by hardwareVm.settings.collectAsStateWithLifecycle()
    val laserState by hardwareVm.laserState.collectAsStateWithLifecycle()
    val projectsState by projectsVm.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by projectsVm.selectedProjectId.collectAsStateWithLifecycle()
    val notesState by projectsVm.selectedProjectNotes.collectAsStateWithLifecycle()

    val fullHouseState by toolsVm.fullHouse.collectAsStateWithLifecycle()
    val materialsState by toolsVm.materials.collectAsStateWithLifecycle()
    val pythState by toolsVm.pythagoras.collectAsStateWithLifecycle()
    val quickWallState by toolsVm.quickWall.collectAsStateWithLifecycle()
    val stakeOutState by toolsVm.stakeOut.collectAsStateWithLifecycle()
    val sketchState by toolsVm.sketch.collectAsStateWithLifecycle()

    val projectsList = (projectsState as? UiState.Success)?.data ?: emptyList()
    val activeViewedProject = projectsList.firstOrNull { it.id == selectedProjectId }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var activeTool by remember { mutableStateOf<EngineeringTool?>(null) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showBleDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    fun showToast(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(projectsVm) {
        projectsVm.toastEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF JSON Backup Export & Import (zero storage permissions!)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                projectsVm.exportBackupJson()
                    .onSuccess { json ->
                        try {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            }
                            showToast("تم حفظ النسخة الاحتياطية بنجاح")
                        } catch (_: Exception) {
                            showToast("تعذر كتابة الملف")
                        }
                    }
                    .onFailure { showToast("تعذر تجهيز النسخة الاحتياطية") }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!jsonText.isNullOrBlank()) {
                    projectsVm.importBackupJson(jsonText)
                }
            } catch (_: Exception) {
                showToast("تعذر قراءة ملف النسخة الاحتياطية")
            }
        }
    }

    val exportApkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val srcApk = java.io.File(context.applicationInfo.sourceDir)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            srcApk.inputStream().use { input -> input.copyTo(out) }
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                showToast(if (ok) "تم حفظ ملف WadePro.apk بنجاح" else "تعذر استخراج ملف APK")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    WadeTopHeader(
                        laserState = laserState,
                        isSunMode = settings.sunMode,
                        audioEnabled = settings.audioEnabled,
                        onOpenSettings = { showSettingsDialog = true },
                        onToggleSun = hardwareVm::toggleSunMode,
                        onToggleAudio = hardwareVm::toggleAudio,
                        onOpenBluetooth = { showBleDialog = true }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        WadeBottomNavigation(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NavigationRailItem(
                                selected = currentTab == AppTab.SKETCH,
                                onClick = { currentTab = AppTab.SKETCH },
                                icon = { Icon(Icons.Default.Draw, contentDescription = null) },
                                label = { Text(stringResource(R.string.tab_sketch)) }
                            )
                            NavigationRailItem(
                                selected = currentTab == AppTab.HOME,
                                onClick = { currentTab = AppTab.HOME },
                                icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                                label = { Text(stringResource(R.string.tab_home)) }
                            )
                            NavigationRailItem(
                                selected = currentTab == AppTab.CAMERA,
                                onClick = { currentTab = AppTab.CAMERA },
                                icon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                label = { Text(stringResource(R.string.tab_camera)) }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentTab) {
                            AppTab.HOME -> HomeTabScreen(
                                projectsState = projectsState,
                                onAddProjectClick = { showNewProjectDialog = true },
                                onOpenProject = { proj -> projectsVm.selectProject(proj.id) },
                                onDeleteProject = { proj -> projectsVm.deleteProject(proj.id) },
                                onOpenTool = { tool -> activeTool = tool }
                            )
                            AppTab.SKETCH -> SketchTabScreen(
                                sketchState = sketchState,
                                projects = projectsList,
                                currentLaserMeters = laserState.laserReadingMeters,
                                onSnipeLaser = hardwareVm::snipeLaserMeasurement,
                                onAddLine = toolsVm::addSketchLine,
                                onUndo = toolsVm::undoSketchLine,
                                onClear = toolsVm::clearSketch,
                                onToggleSnap = toolsVm::toggleSketchSnap,
                                onLoadProjectSketch = toolsVm::loadSketchLines,
                                onSaveSketchToProject = { pid ->
                                    projectsVm.saveSketchToProject(pid, sketchState.lines)
                                },
                                onShowMessage = ::showToast
                            )
                            AppTab.CAMERA -> CameraTabScreen(
                                projects = projectsList,
                                onSavePhotoToProject = { pid, b64, caption ->
                                    projectsVm.addImageNote(pid, b64, caption)
                                },
                                onShowMessage = ::showToast
                            )
                        }
                    }
                }
            }
        }

        // FULL-SCREEN ENGINEERING TOOL OVERLAYS
        AnimatedVisibility(
            visible = activeTool != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            when (activeTool) {
                EngineeringTool.FULL_HOUSE -> FullHouseToolSheet(
                    state = fullHouseState,
                    toolsVm = toolsVm,
                    currency = settings.currency,
                    projects = projectsList,
                    onSnipeLaser = hardwareVm::snipeLaserMeasurement,
                    onSaveToProject = { pid ->
                        projectsVm.saveFullHouseToProject(
                            projectId = pid,
                            netArea = fullHouseState.netArea,
                            unitPrice = fullHouseState.unitPrice.toDoubleOrNull() ?: 0.0,
                            totalCost = fullHouseState.totalCost,
                            currency = settings.currency,
                            deductionMode = fullHouseState.deductionMode,
                            rooms = fullHouseState.rooms,
                            openings = fullHouseState.openings
                        )
                    },
                    onShowMessage = ::showToast,
                    onClose = { activeTool = null }
                )
                EngineeringTool.MATERIALS -> MaterialsToolSheet(
                    state = materialsState,
                    toolsVm = toolsVm,
                    wastePercent = settings.wastePercent,
                    projects = projectsList,
                    onSnipeLaser = hardwareVm::snipeLaserMeasurement,
                    onSaveMaterialToProject = { proj, estimate ->
                        projectsVm.saveMaterialToProject(proj, estimate)
                    },
                    onShowMessage = ::showToast,
                    onClose = { activeTool = null }
                )
                EngineeringTool.STAKE_OUT -> StakeOutToolSheet(
                    state = stakeOutState,
                    toolsVm = toolsVm,
                    currentLaserMeters = laserState.laserReadingMeters,
                    audioEnabled = settings.audioEnabled,
                    feedbackEngine = hardwareVm.feedbackEngine,
                    onManualReadingChange = hardwareVm::setSimulatedReading,
                    onClose = { activeTool = null }
                )
                EngineeringTool.LEVEL -> SpiritLevelToolSheet(
                    onClose = { activeTool = null }
                )
                EngineeringTool.PYTHAGORAS -> PythagorasToolSheet(
                    state = pythState,
                    toolsVm = toolsVm,
                    onSnipeLaser = hardwareVm::snipeLaserMeasurement,
                    onShowMessage = ::showToast,
                    onClose = { activeTool = null }
                )
                EngineeringTool.WALL_AREA -> QuickWallToolSheet(
                    state = quickWallState,
                    toolsVm = toolsVm,
                    onSnipeLaser = hardwareVm::snipeLaserMeasurement,
                    onShowMessage = ::showToast,
                    onClose = { activeTool = null }
                )
                null -> Unit
            }
        }

        // FULL-SCREEN PROJECT VIEWER (BOQ + CHAT NOTES)
        AnimatedVisibility(
            visible = activeViewedProject != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            activeViewedProject?.let { proj ->
                ProjectDetailSheet(
                    project = proj,
                    notesState = notesState,
                    fallbackCurrency = settings.currency,
                    onAddTextNote = { text -> projectsVm.addTextNote(proj.id, text) },
                    onAddImageNote = { b64 -> projectsVm.addImageNote(proj.id, b64) },
                    onDeleteNote = { noteId -> projectsVm.deleteNote(proj.id, noteId) },
                    onShowMessage = ::showToast,
                    onClose = { projectsVm.selectProject(null) }
                )
            }
        }
    }

    // DIALOGS
    if (showNewProjectDialog) {
        NewProjectDialog(
            onCreate = { name -> projectsVm.createProject(name, settings.currency) },
            onDismiss = { showNewProjectDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            settings = settings,
            userEmail = userEmail,
            onCurrencyChange = hardwareVm::setCurrency,
            onWasteChange = hardwareVm::setWastePercent,
            onExportJsonClick = { exportBackupLauncher.launch("wade_pro_backup.json") },
            onImportJsonClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
            onExportApkClick = { exportApkLauncher.launch("WadePro.apk") },
            onSignOutClick = { signOutUser(credentialManager, scope) },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showBleDialog) {
        BleLaserDialog(
            laserState = laserState,
            hasBlePermissions = hardwareVm.bleLaserManager.hasBlePermissions(),
            onStartScan = hardwareVm::startBleScan,
            onStopScan = hardwareVm::stopBleScan,
            onConnectDevice = hardwareVm::connectBleDevice,
            onDisconnect = hardwareVm::disconnectBle,
            onToggleSimulation = hardwareVm::setSimulationMode,
            onSetSimulatedReading = hardwareVm::setSimulatedReading,
            onDismiss = { showBleDialog = false }
        )
    }
}

@Composable
private fun WadeTopHeader(
    laserState: LaserHardwareState,
    isSunMode: Boolean,
    audioEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onToggleSun: () -> Unit,
    onToggleAudio: () -> Unit,
    onOpenBluetooth: () -> Unit
) {
    val wade = LocalWadeColors.current
    val statusDotColor = when (laserState.status) {
        BleConnectionStatus.CONNECTED -> wade.successGreen
        BleConnectionStatus.SIMULATED -> wade.simOrange
        BleConnectionStatus.SCANNING, BleConnectionStatus.CONNECTING -> wade.dataYellow
        BleConnectionStatus.DISCONNECTED -> wade.errorRed
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        border = BorderStroke(1.dp, wade.glassBorder),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.brand_header),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (laserState.simulationEnabled) {
                        Text(
                            text = "محاكاة",
                            style = MaterialTheme.typography.labelSmall,
                            color = wade.simOrange
                        )
                    }
                }
            }

            Text(
                text = "${String.format(Locale.US, "%.3f", laserState.laserReadingMeters)} m",
                style = DigitalDisplayStyle,
                color = wade.cyberBlue,
                modifier = Modifier.testTag("global_laser_reading")
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSun,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_sun_button")
                ) {
                    Icon(
                        imageVector = if (isSunMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = stringResource(R.string.cd_sun_mode),
                        tint = wade.dataYellow
                    )
                }
                IconButton(
                    onClick = onToggleAudio,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_audio_button")
                ) {
                    Icon(
                        imageVector = if (audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_audio),
                        tint = if (audioEnabled) wade.neonCyan else MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(
                    onClick = onOpenBluetooth,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_bluetooth_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = stringResource(R.string.cd_bluetooth),
                        tint = wade.cyberBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun WadeBottomNavigation(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, wade.glassBorder),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            NavigationBarItem(
                selected = currentTab == AppTab.SKETCH,
                onClick = { onSelectTab(AppTab.SKETCH) },
                icon = { Icon(Icons.Default.Draw, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_sketch)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = wade.cyberBlue,
                    indicatorColor = wade.cyberBlue
                ),
                modifier = Modifier.testTag("nav_sketch")
            )
            NavigationBarItem(
                selected = currentTab == AppTab.HOME,
                onClick = { onSelectTab(AppTab.HOME) },
                icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_home)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = wade.cyberBlue,
                    indicatorColor = wade.cyberBlue
                ),
                modifier = Modifier.testTag("nav_home")
            )
            NavigationBarItem(
                selected = currentTab == AppTab.CAMERA,
                onClick = { onSelectTab(AppTab.CAMERA) },
                icon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                label = { Text(stringResource(R.string.tab_camera)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = wade.cyberBlue,
                    indicatorColor = wade.cyberBlue
                ),
                modifier = Modifier.testTag("nav_camera")
            )
        }
    }
}
