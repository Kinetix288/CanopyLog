package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.example.ai.configureAppCheck
import com.example.data.model.CuringBatchEntity
import com.example.data.model.FeedRecipeEntity
import com.example.data.model.FeedRecipeStepEntity
import com.example.data.model.GrowTentEntity
import com.example.data.model.NutrientRecipeEntity
import com.example.data.model.PlantEntity
import com.example.data.model.ReservoirEntity
import com.example.data.model.SubstrateMediumType
import com.example.ui.components.AddExpenseSheet
import com.example.ui.components.AddPlantSheet
import com.example.ui.components.AddReminderSheet
import com.example.ui.components.AddTentSheet
import com.example.ui.components.BurpJarDialog
import com.example.ui.components.ConditioningBatchSheet
import com.example.ui.components.CuringBatchSheet
import com.example.ui.components.FeedRecipeEditorSheet
import com.example.ui.components.GlobalQuickAddOverlay
import com.example.ui.components.LeafDoctorSheet
import com.example.ui.components.LogCareHealthSheet
import com.example.ui.components.LogPhDoseSheet
import com.example.ui.components.QuickLogBottomSheet
import com.example.ui.components.QuickLogMode
import com.example.ui.components.RecipeEditorSheet
import com.example.ui.components.ReservoirDriftDialog
import com.example.ui.components.ReservoirEditorSheet
import com.example.ui.components.SubstrateProfileEditorSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PlantDetailScreen
import com.example.ui.screens.PlantsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsVpdScreen
import com.example.ui.theme.CanopyLogTheme
import com.example.ui.theme.LocalCanopyColors
import com.example.ui.viewmodel.GrowViewModel

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_PLANTS = "plants"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_TOOLS = "tools"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_PLANT_DETAIL = "plant_detail/{plantId}"
private fun plantDetailRoute(plantId: Long) = "plant_detail/$plantId"

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private data class SubstrateMixPrefill(
    val mediumType: SubstrateMediumType = SubstrateMediumType.COCO_PERLITE,
    val componentsJson: String = "[]",
    val amendmentsJson: String = "[]"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure Firebase App Check before setContent, ViewModels, or Firebase APIs.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val app = application as CanopyLogApp
        setContent {
            val viewModel: GrowViewModel = viewModel(factory = GrowViewModel.provideFactory(app))
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CanopyLogTheme(
                themeMode = uiState.preferences.themeMode,
                accentPalette = uiState.preferences.accentPalette,
                darkCycleSafeMode = uiState.preferences.darkCycleSafeMode
            ) {
                CanopyLogRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun CanopyLogRoot(viewModel: GrowViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strainLookupState by viewModel.strainLookupState.collectAsStateWithLifecycle()
    val diagnosticLookupState by viewModel.diagnosticLookupState.collectAsStateWithLifecycle()
    val leafDoctorState by viewModel.leafDoctorState.collectAsStateWithLifecycle()
    val trichomeState by viewModel.trichomeState.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()
    val parsedVoiceLog by viewModel.parsedVoiceLog.collectAsStateWithLifecycle()

    val colors = LocalCanopyColors.current
    val primary = MaterialTheme.colorScheme.primary
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Active Bottom Sheet & Tab States
    var plantsShowArchived by remember { mutableStateOf(false) }
    var isQuickAddOpen by remember { mutableStateOf(false) }

    var showQuickLogSheet by remember { mutableStateOf(false) }
    var quickLogInitialPlantId by remember { mutableStateOf<Long?>(null) }
    var quickLogInitialMode by remember { mutableStateOf(QuickLogMode.WATER) }
    var quickLogPrefillTemp by remember { mutableStateOf<Double?>(null) }
    var quickLogPrefillRh by remember { mutableStateOf<Double?>(null) }
    var quickLogPrefillPpfd by remember { mutableStateOf<Int?>(null) }
    var quickLogPrefillSchedule by remember { mutableStateOf<String?>(null) }

    fun openQuickLog(
        plantId: Long? = null,
        mode: QuickLogMode = QuickLogMode.WATER,
        tempC: Double? = null,
        rhPct: Double? = null,
        ppfd: Int? = null,
        schedule: String? = null
    ) {
        quickLogInitialPlantId = plantId
        quickLogInitialMode = mode
        quickLogPrefillTemp = tempC
        quickLogPrefillRh = rhPct
        quickLogPrefillPpfd = ppfd
        quickLogPrefillSchedule = schedule
        showQuickLogSheet = true
    }

    var showAddPlantSheet by remember { mutableStateOf(false) }
    var showTentSheet by remember { mutableStateOf(false) }
    var editingTent by remember { mutableStateOf<GrowTentEntity?>(null) }

    var careSheetPlant by remember { mutableStateOf<PlantEntity?>(null) }
    var showLeafDoctorSheet by remember { mutableStateOf(false) }
    var leafDoctorInitialPlantId by remember { mutableStateOf<Long?>(null) }

    var showRecipeSheet by remember { mutableStateOf(false) }
    var editingRecipe by remember { mutableStateOf<NutrientRecipeEntity?>(null) }

    var showReminderSheet by remember { mutableStateOf(false) }
    var reminderInitialPlantId by remember { mutableStateOf<Long?>(null) }

    var showCuringBatchSheet by remember { mutableStateOf(false) }
    var curingPrefillPlant by remember { mutableStateOf<PlantEntity?>(null) }
    var burpingBatch by remember { mutableStateOf<CuringBatchEntity?>(null) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }

    // Daily Grower Suite Editor Sheet States
    var showFeedRecipeEditor by remember { mutableStateOf(false) }
    var editingFeedRecipe by remember { mutableStateOf<Pair<FeedRecipeEntity, List<FeedRecipeStepEntity>>?>(null) }
    var showReservoirEditor by remember { mutableStateOf(false) }
    var checkingReservoir by remember { mutableStateOf<ReservoirEntity?>(null) }
    var showLogPhDoseSheet by remember { mutableStateOf(false) }
    var showSubstrateProfileEditor by remember { mutableStateOf(false) }
    var substrateMixPrefill by remember { mutableStateOf(SubstrateMixPrefill()) }
    var showConditioningBatchSheet by remember { mutableStateOf(false) }

    // Backup / Export Launchers
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportJsonToUri(it) } }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { viewModel.exportCsvToUri(it) } }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importJsonFromUri(it) } }

    val navItems = remember {
        listOf(
            BottomNavItem(ROUTE_DASHBOARD, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
            BottomNavItem(ROUTE_PLANTS, "Plants", Icons.Filled.Eco, Icons.Outlined.Eco, "nav_plants"),
            BottomNavItem(ROUTE_CALENDAR, "Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
            BottomNavItem(ROUTE_TOOLS, "Tools", Icons.Filled.Build, Icons.Outlined.Build, "nav_tools"),
            BottomNavItem(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()
    val showBottomBar = !currentRoute.startsWith("plant_detail")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                Box {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    isQuickAddOpen = false
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(item.label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = primary,
                                    selectedTextColor = primary,
                                    indicatorColor = primary.copy(alpha = 0.14f),
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_DASHBOARD,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(ROUTE_DASHBOARD) {
                    DashboardScreen(
                        uiState = uiState,
                        onSelectTentFilter = viewModel::selectTentFilter,
                        onOpenPlantDetail = { plantId -> navController.navigate(plantDetailRoute(plantId)) },
                        onQuickLogGlobal = { openQuickLog(plantId = null, mode = QuickLogMode.WATER) },
                        onLogEnvironmentClick = { openQuickLog(plantId = null, mode = QuickLogMode.ENV) },
                        onQuickLogPlant = { plantId -> openQuickLog(plantId = plantId, mode = QuickLogMode.WATER) },
                        onAddPlantClick = { showAddPlantSheet = true },
                        onAddTentClick = {
                            editingTent = null
                            showTentSheet = true
                        },
                        onOpenArchivedPlants = {
                            plantsShowArchived = true
                            navController.navigate(ROUTE_PLANTS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onToggleReminderDone = viewModel::toggleReminderCompleted,
                        onOpenCalendar = {
                            navController.navigate(ROUTE_CALENDAR) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenTools = {
                            navController.navigate(ROUTE_TOOLS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onToggleDarkCycleSafeMode = viewModel::setDarkCycleSafeMode
                    )
                }

                composable(ROUTE_PLANTS) {
                    PlantsScreen(
                        uiState = uiState,
                        showArchived = plantsShowArchived,
                        onShowArchivedChange = { plantsShowArchived = it },
                        onSelectTentFilter = viewModel::selectTentFilter,
                        onOpenPlantDetail = { plantId -> navController.navigate(plantDetailRoute(plantId)) },
                        onAddPlantClick = { showAddPlantSheet = true },
                        onAddTentClick = {
                            editingTent = null
                            showTentSheet = true
                        },
                        onEditTentClick = { tent ->
                            editingTent = tent
                            showTentSheet = true
                        },
                        onToggleArchive = viewModel::togglePlantArchive,
                        onDeletePlant = viewModel::deletePlant
                    )
                }

                composable(ROUTE_CALENDAR) {
                    CalendarScreen(
                        uiState = uiState,
                        onAddReminderClick = {
                            reminderInitialPlantId = null
                            showReminderSheet = true
                        },
                        onToggleReminderCompleted = viewModel::toggleReminderCompleted,
                        onDeleteReminder = viewModel::deleteReminder
                    )
                }

                composable(ROUTE_TOOLS) {
                    ToolsVpdScreen(
                        uiState = uiState,
                        onCreateRecipe = {
                            editingRecipe = null
                            showRecipeSheet = true
                        },
                        onEditRecipe = { recipe ->
                            editingRecipe = recipe
                            showRecipeSheet = true
                        },
                        onDeleteRecipe = viewModel::deleteRecipe,
                        onLogFeedFromTools = { openQuickLog(plantId = null, mode = QuickLogMode.FEED) },
                        onLeafTempOffsetChange = viewModel::setLeafTempOffset,
                        onLogEnvironmentFromVpd = { tempC, rhPct, ppfd, schedule ->
                            openQuickLog(
                                plantId = null,
                                mode = QuickLogMode.ENV,
                                tempC = tempC,
                                rhPct = rhPct,
                                ppfd = ppfd,
                                schedule = schedule
                            )
                        },
                        onOpenLeafDoctor = {
                            leafDoctorInitialPlantId = null
                            showLeafDoctorSheet = true
                        },
                        onAddCuringBatch = {
                            curingPrefillPlant = null
                            showCuringBatchSheet = true
                        },
                        onBurpCuringBatch = { batch -> burpingBatch = batch },
                        onMarkJarClosed = viewModel::markCuringJarClosed,
                        onToggleCuringComplete = viewModel::toggleCuringCompleted,
                        onDeleteCuringBatch = viewModel::deleteCuringBatch,
                        onCreateFeedRecipe = {
                            editingFeedRecipe = null
                            showFeedRecipeEditor = true
                        },
                        onEditFeedRecipe = { recipe, steps ->
                            editingFeedRecipe = recipe to steps
                            showFeedRecipeEditor = true
                        },
                        onDeleteFeedRecipe = viewModel::deleteFeedRecipe,
                        onAddReservoir = { showReservoirEditor = true },
                        onCheckReservoirPh = { res -> checkingReservoir = res },
                        onMarkReservoirFlushed = viewModel::markReservoirFlushed,
                        onLogReservoirToSpace = viewModel::logReservoirMixToSpace,
                        onDeleteReservoir = viewModel::deleteReservoir,
                        onOpenLogPhDose = { showLogPhDoseSheet = true },
                        onDeletePhLog = viewModel::deletePhDosingLog,
                        onSaveMixAsSubstrateProfile = { medium, compJson, amendJson ->
                            substrateMixPrefill = SubstrateMixPrefill(medium, compJson, amendJson)
                            showSubstrateProfileEditor = true
                        },
                        onCreateSubstrateProfile = {
                            substrateMixPrefill = SubstrateMixPrefill()
                            showSubstrateProfileEditor = true
                        },
                        onDeleteSubstrateProfile = viewModel::deleteSubstrateProfile,
                        onAddConditioningBatch = { showConditioningBatchSheet = true },
                        onToggleConditioningDone = viewModel::toggleConditioningCompleted,
                        onDeleteConditioningBatch = viewModel::deleteConditioningBatch,
                        onAddExpense = { showAddExpenseSheet = true },
                        onDeleteExpense = viewModel::deleteExpense
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        uiState = uiState,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetAccentPalette = viewModel::setAccentPalette,
                        onDarkCycleSafeModeToggle = viewModel::setDarkCycleSafeMode,
                        onSetTempUnit = viewModel::setTempUnit,
                        onSetVolumeUnit = viewModel::setVolumeUnit,
                        onSetConductivityScale = viewModel::setConductivityScale,
                        onSetWeightUnit = viewModel::setWeightUnit,
                        onToggleCardMetric = viewModel::toggleCardMetric,
                        onMoveDashboardSection = viewModel::moveDashboardSection,
                        onToggleSectionVisibility = viewModel::toggleSectionVisibility,
                        onAddTentClick = {
                            editingTent = null
                            showTentSheet = true
                        },
                        onEditTentClick = { tent ->
                            editingTent = tent
                            showTentSheet = true
                        },
                        onDeleteTent = viewModel::deleteTent,
                        onAddCustomTrainingTag = viewModel::addCustomTrainingTag,
                        onRemoveCustomTrainingTag = viewModel::removeCustomTrainingTag,
                        onAddCustomNutrientBrand = viewModel::addCustomNutrientBrand,
                        onRemoveCustomNutrientBrand = viewModel::removeCustomNutrientBrand,
                        onAddCustomSubstrate = viewModel::addCustomSubstrate,
                        onRemoveCustomSubstrate = viewModel::removeCustomSubstrate,
                        onSavePhaseOverride = viewModel::savePhaseTargetOverride,
                        onResetPhaseOverride = viewModel::resetPhaseTargetOverride,
                        onNotificationsToggle = viewModel::setNotificationsEnabled,
                        onQuietHoursToggle = viewModel::setQuietHoursEnabled,
                        onQuietHoursWindowChange = viewModel::setQuietHoursWindow,
                        onTestNotification = viewModel::triggerTestReminderCheck,
                        onExportJsonClick = { exportJsonLauncher.launch("canopylog_backup.json") },
                        onExportCsvClick = { exportCsvLauncher.launch("canopylog_logs.csv") },
                        onImportJsonClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        onFactoryReset = viewModel::factoryReset
                    )
                }

                composable(
                    route = ROUTE_PLANT_DETAIL,
                    arguments = listOf(navArgument("plantId") { type = NavType.LongType })
                ) { entry ->
                    val plantId = entry.arguments?.getLong("plantId") ?: 0L
                    val detailFlow = remember(plantId) { viewModel.observePlantDetail(plantId) }
                    val bundle by detailFlow.collectAsStateWithLifecycle()
                    val currentPhaseOverride = bundle.plant?.let { uiState.phaseOverrides[it.currentPhase] }

                    PlantDetailScreen(
                        bundle = bundle,
                        preferences = uiState.preferences,
                        phaseOverride = currentPhaseOverride,
                        substrateProfiles = uiState.substrateProfiles,
                        onBack = { navController.popBackStack() },
                        onToggleDarkCycleSafeMode = viewModel::setDarkCycleSafeMode,
                        onLinkSubstrateProfile = viewModel::linkPlantSubstrateProfile,
                        onStartCuringFromHarvest = { plant ->
                            curingPrefillPlant = plant
                            showCuringBatchSheet = true
                        },
                        onToggleArchive = viewModel::togglePlantArchive,
                        onDeletePlant = viewModel::deletePlant,
                        onTransitionPhase = viewModel::transitionPhase,
                        onQuickLogMode = { pid, mode -> openQuickLog(plantId = pid, mode = mode) },
                        onOpenCareDiagnostics = { plant -> careSheetPlant = plant },
                        onOpenLeafDoctor = { plant ->
                            leafDoctorInitialPlantId = plant.id
                            showLeafDoctorSheet = true
                        },
                        onOpenReminder = { pid ->
                            reminderInitialPlantId = pid
                            showReminderSheet = true
                        },
                        onAttachPhoto = viewModel::attachPhoto,
                        onDeletePhoto = viewModel::deletePhoto,
                        onSaveHarvest = viewModel::saveHarvestRecord,
                        onDeleteFeeding = viewModel::deleteFeedingLog,
                        onDeleteEnv = viewModel::deleteEnvironmentLog,
                        onDeleteCare = viewModel::deleteCareHealthLog
                    )
                }
            }

            // Global Floating "+" Quick-Add Navigation Panel across all 5 main tabs
            if (showBottomBar) {
                GlobalQuickAddOverlay(
                    expanded = isQuickAddOpen,
                    onExpandedChange = { isQuickAddOpen = it },
                    onAddPlant = { showAddPlantSheet = true },
                    onAddSpace = {
                        editingTent = null
                        showTentSheet = true
                    },
                    onLogWaterFeed = { openQuickLog(plantId = null, mode = QuickLogMode.WATER) },
                    onLogEnvironment = { openQuickLog(plantId = null, mode = QuickLogMode.ENV) },
                    onLogPhotoCare = { openQuickLog(plantId = null, mode = QuickLogMode.TRAINING) },
                    onAddReminder = {
                        reminderInitialPlantId = null
                        showReminderSheet = true
                    },
                    onOpenLeafDoctor = {
                        leafDoctorInitialPlantId = null
                        showLeafDoctorSheet = true
                    }
                )
            }
        }
    }

    // Modal Sheets
    if (showQuickLogSheet) {
        QuickLogBottomSheet(
            plants = uiState.plants,
            tents = uiState.tents,
            recipes = uiState.recipes,
            phaseOverrides = uiState.phaseOverrides,
            substrateProfiles = uiState.substrateProfileMap,
            preferences = uiState.preferences,
            initialPlantId = quickLogInitialPlantId,
            initialMode = quickLogInitialMode,
            initialTempCelsius = quickLogPrefillTemp,
            initialHumidityPct = quickLogPrefillRh,
            initialPpfd = quickLogPrefillPpfd,
            initialSchedule = quickLogPrefillSchedule,
            liveVoiceState = liveVoiceState,
            parsedVoiceLog = parsedVoiceLog,
            onStartVoiceCapture = viewModel::startVoiceLogCapture,
            onStopVoiceCapture = viewModel::stopVoiceLogCaptureAndParse,
            onToggleLiveConversation = viewModel::toggleLiveVoiceConversation,
            onStopLiveConversation = viewModel::stopLiveConversation,
            onClearVoiceState = viewModel::clearParsedVoiceLog,
            onLogFeeding = viewModel::logFeeding,
            onLogEnvironment = viewModel::logEnvironment,
            onLogCareOrNote = viewModel::logCareOrHealth,
            onAttachPhoto = viewModel::attachPhoto,
            onDismiss = { showQuickLogSheet = false }
        )
    }

    if (showAddPlantSheet) {
        AddPlantSheet(
            tents = uiState.tents,
            substrateProfiles = uiState.substrateProfiles,
            preferences = uiState.preferences,
            strainLookupState = strainLookupState,
            onLookupStrain = viewModel::lookupStrain,
            onClearLookup = viewModel::clearStrainLookup,
            onDismiss = { showAddPlantSheet = false },
            onSave = viewModel::createPlant
        )
    }

    if (showTentSheet) {
        AddTentSheet(
            initialTent = editingTent,
            substrateProfiles = uiState.substrateProfiles,
            onDismiss = { showTentSheet = false },
            onSave = viewModel::saveTent
        )
    }

    careSheetPlant?.let { plant ->
        LogCareHealthSheet(
            plant = plant,
            preferences = uiState.preferences,
            diagnosticLookupState = diagnosticLookupState,
            onLookupDiagnostic = viewModel::lookupDiagnostic,
            onClearDiagnosticLookup = viewModel::clearDiagnosticLookup,
            onDismiss = { careSheetPlant = null },
            onSave = { isHealth, training, customTag, healthType, severity, notes ->
                viewModel.logCareOrHealth(
                    plantId = plant.id,
                    batchTentId = null,
                    isHealthIssue = isHealth,
                    trainingType = training,
                    customActionLabel = customTag,
                    healthIssueType = healthType,
                    severity = severity,
                    treatmentNotes = notes
                )
            }
        )
    }

    if (showRecipeSheet) {
        RecipeEditorSheet(
            initialRecipe = editingRecipe,
            volumeUnit = uiState.preferences.volumeUnit,
            customBrands = uiState.preferences.customNutrientBrands,
            onDismiss = { showRecipeSheet = false },
            onSave = viewModel::saveRecipe
        )
    }

    if (showReminderSheet) {
        AddReminderSheet(
            plants = uiState.plants,
            initialPlantId = reminderInitialPlantId,
            onDismiss = { showReminderSheet = false },
            onSave = viewModel::addReminder
        )
    }

    if (showLeafDoctorSheet) {
        LeafDoctorSheet(
            plants = uiState.plants,
            initialPlantId = leafDoctorInitialPlantId,
            darkCycleSafeMode = uiState.preferences.darkCycleSafeMode,
            leafDoctorState = leafDoctorState,
            trichomeState = trichomeState,
            telemetryPreviewForPlant = viewModel::buildTelemetryContextForPlant,
            onAnalyzePhoto = viewModel::analyzeLeafPhoto,
            onAnalyzeTrichome = viewModel::analyzeTrichomePhoto,
            onSaveToHealthLog = viewModel::saveLeafDiagnosisToPlant,
            onSaveTrichomeToPlant = viewModel::saveTrichomeAnalysisToPlant,
            onClearState = viewModel::clearLeafDoctor,
            onClearTrichomeState = viewModel::clearTrichomeAnalysis,
            onDismiss = { showLeafDoctorSheet = false }
        )
    }

    if (showCuringBatchSheet) {
        CuringBatchSheet(
            plants = uiState.plants,
            initialPlantId = curingPrefillPlant?.id,
            initialLabel = curingPrefillPlant?.let { "${it.name} Jar #1" }.orEmpty(),
            initialStrain = curingPrefillPlant?.strainName.orEmpty(),
            onDismiss = {
                showCuringBatchSheet = false
                curingPrefillPlant = null
            },
            onSave = { plantId, label, strain, intervalHrs, rh, minRh, maxRh, startedAt, notes ->
                viewModel.saveCuringBatch(
                    plantId = plantId,
                    label = label,
                    strainName = strain,
                    burpIntervalHours = intervalHrs,
                    initialHumidityPct = rh,
                    targetMinHumidityPct = minRh,
                    targetMaxHumidityPct = maxRh,
                    startedAt = startedAt,
                    notes = notes
                )
            }
        )
    }

    burpingBatch?.let { batch ->
        BurpJarDialog(
            batch = batch,
            onDismiss = { burpingBatch = null },
            onConfirmBurp = { rh, startTimer -> viewModel.logCuringBurp(batch, rh, startTimer) }
        )
    }

    if (showAddExpenseSheet) {
        AddExpenseSheet(
            tents = uiState.tents,
            plants = uiState.plants,
            onDismiss = { showAddExpenseSheet = false },
            onSave = viewModel::addExpense
        )
    }

    // Daily Grower Suite Editor Sheets
    if (showFeedRecipeEditor) {
        FeedRecipeEditorSheet(
            initialRecipe = editingFeedRecipe?.first,
            initialSteps = editingFeedRecipe?.second.orEmpty(),
            onDismiss = {
                showFeedRecipeEditor = false
                editingFeedRecipe = null
            },
            onSave = { existingId, name, stageTag, unitMode, notes, steps ->
                viewModel.saveFeedRecipe(existingId, name, stageTag, unitMode, notes, steps)
            }
        )
    }

    if (showReservoirEditor) {
        ReservoirEditorSheet(
            tents = uiState.tents,
            feedRecipes = uiState.feedRecipes,
            volumeUnit = uiState.preferences.volumeUnit,
            onDismiss = { showReservoirEditor = false },
            onSave = { tentId, label, capacityL, waterSource, activeRecipeId, initPh, initEc, flushDays, notes ->
                viewModel.saveReservoir(
                    tentId = tentId,
                    label = label,
                    capacityLiters = capacityL,
                    waterSource = waterSource,
                    activeRecipeId = activeRecipeId,
                    initialPh = initPh,
                    initialEc = initEc,
                    flushIntervalDays = flushDays,
                    notes = notes
                )
            }
        )
    }

    checkingReservoir?.let { res ->
        ReservoirDriftDialog(
            reservoir = res,
            onDismiss = { checkingReservoir = null },
            onConfirmPh = { currentPh -> viewModel.checkReservoirPhDrift(res, currentPh) }
        )
    }

    if (showLogPhDoseSheet) {
        LogPhDoseSheet(
            volumeUnit = uiState.preferences.volumeUnit,
            onDismiss = { showLogPhDoseSheet = false },
            onSave = viewModel::logPhDose
        )
    }

    if (showSubstrateProfileEditor) {
        SubstrateProfileEditorSheet(
            prefillMedium = substrateMixPrefill.mediumType,
            prefillComponentsJson = substrateMixPrefill.componentsJson,
            prefillAmendmentsJson = substrateMixPrefill.amendmentsJson,
            onDismiss = { showSubstrateProfileEditor = false },
            onSave = { name, medium, compJson, amendJson, minPh, maxPh, ecGuide, notes ->
                viewModel.saveSubstrateProfile(
                    name = name,
                    mediumType = medium,
                    componentsJson = compJson,
                    amendmentsJson = amendJson,
                    targetPhMin = minPh,
                    targetPhMax = maxPh,
                    ecGuidance = ecGuide,
                    notes = notes
                )
            }
        )
    }

    if (showConditioningBatchSheet) {
        ConditioningBatchSheet(
            profiles = uiState.substrateProfiles,
            onDismiss = { showConditioningBatchSheet = false },
            onSave = viewModel::saveConditioningBatch
        )
    }
}
