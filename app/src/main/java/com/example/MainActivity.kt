package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ActivityEntry
import com.example.domain.model.AppThemeMode
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.util.DateUtil
import com.example.ui.components.GabelwurfTopHeader
import com.example.ui.components.LocalReducedMotion
import com.example.ui.modals.AddActivityDialog
import com.example.ui.modals.AddBodyMeasurementDialog
import com.example.ui.modals.BarcodeScannerModal
import com.example.ui.modals.EditCustomProductDialog
import com.example.ui.modals.EditEntryModal
import com.example.ui.modals.EditGoalsDialog
import com.example.ui.modals.FoodSelectModal
import com.example.ui.modals.SharedMealImportDialog
import com.example.ui.screens.AddScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.state.AddSubTab
import com.example.ui.state.GabelwurfViewModel
import com.example.ui.state.MainTab
import com.example.ui.state.ToastUndoAction
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.AquaMint
import com.example.ui.theme.GabelwurfTheme
import com.example.ui.theme.Tactile3DPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: GabelwurfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()
        handleIntent(intent)

        setContent {
            GabelwurfApp(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
        viewModel.refreshTimeSnapshot()
    }

    private fun enableHighRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return
        val activeMode = currentDisplay.mode ?: return
        val bestMode = currentDisplay.supportedModes
            .asSequence()
            .filter {
                it.physicalWidth == activeMode.physicalWidth &&
                    it.physicalHeight == activeMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return
        if (bestMode.modeId != window.attributes.preferredDisplayModeId && bestMode.refreshRate > 60.5f) {
            window.attributes = window.attributes.apply {
                preferredDisplayModeId = bestMode.modeId
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val dataString = intent?.dataString ?: return
        viewModel.handleIncomingDeepLinkOrCode(dataString)
        intent.data = null
    }
}

private data class NavItemSpec(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(MainTab.DIARY, Icons.Filled.Book, Icons.Outlined.Book),
    NavItemSpec(MainTab.ANALYTICS, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    NavItemSpec(MainTab.ADD, Icons.Filled.Add, Icons.Filled.Add),
    NavItemSpec(MainTab.SQUAD, Icons.Filled.Groups, Icons.Outlined.Groups),
    NavItemSpec(MainTab.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun GabelwurfApp(viewModel: GabelwurfViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode = AppThemeMode.fromId(state.preferences.themeMode)

    GabelwurfTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalReducedMotion provides state.preferences.reducedMotion) {
            GabelwurfAppContent(viewModel = viewModel, state = state)
        }
    }
}

@Composable
private fun GabelwurfAppContent(
    viewModel: GabelwurfViewModel,
    state: com.example.ui.state.GabelwurfUiState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.action_undo)
    val shareUnavailableMsg = stringResource(R.string.share_unavailable)
    val reducedMotion = LocalReducedMotion.current

    var foodModalMeal by remember { mutableStateOf<MealType?>(null) }
    var editingEntry by remember { mutableStateOf<DiaryEntry?>(null) }
    var editingCustomProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var scannerMealOverride by remember { mutableStateOf<MealType?>(null) }
    var showAddActivityDialog by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<ActivityEntry?>(null) }
    var showAddMeasurementDialog by remember { mutableStateOf(false) }
    var editingMeasurement by remember { mutableStateOf<BodyMeasurement?>(null) }
    var showEditGoalsDialog by remember { mutableStateOf(false) }

    val diaryListState = rememberLazyListState()
    val analyticsListState = rememberLazyListState()
    val squadListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

    val vmActiveTab by viewModel.activeTabState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    var displayedTab by remember { mutableStateOf(vmActiveTab) }
    var mountedTabs by remember { mutableStateOf(setOf(vmActiveTab)) }

    LaunchedEffect(vmActiveTab) {
        if (displayedTab != vmActiveTab) {
            displayedTab = vmActiveTab
        }
        if (vmActiveTab !in mountedTabs) {
            mountedTabs = mountedTabs + vmActiveTab
        }
    }

    // Gently pre-warm remaining tab screens after initial load so every tab switch is literally 0ms
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            MainTab.entries.forEach { tab ->
                if (tab !in mountedTabs) {
                    delay(120)
                    withFrameNanos { }
                    mountedTabs = mountedTabs + tab
                }
            }
        }
    }

    val onTabSelected: (MainTab) -> Unit = { tab ->
        if (tab == displayedTab) {
            scope.launch {
                val targetState = when (tab) {
                    MainTab.DIARY -> diaryListState
                    MainTab.ANALYTICS -> analyticsListState
                    MainTab.SQUAD -> squadListState
                    MainTab.SETTINGS -> settingsListState
                    MainTab.ADD -> null
                }
                targetState?.let {
                    if (reducedMotion) it.scrollToItem(0) else it.animateScrollToItem(0)
                }
            }
        } else {
            focusManager.clearFocus()
            displayedTab = tab
            if (tab !in mountedTabs) {
                mountedTabs = mountedTabs + tab
            }
            viewModel.selectTab(tab)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoAction != null || event.undoEntryId != null) undoLabel else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                when (event.undoAction) {
                    ToastUndoAction.RESTORE_DELETED -> viewModel.restoreLastDeletedEntry()
                    ToastUndoAction.DELETE_ADDED -> viewModel.undoLastEntry()
                    null -> if (event.undoEntryId != null) viewModel.undoLastEntry()
                }
            }
        }
    }

    if (displayedTab != MainTab.DIARY) {
        BackHandler {
            focusManager.clearFocus()
            displayedTab = MainTab.DIARY
            viewModel.selectTab(MainTab.DIARY)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    IosBottomTabBar(
                        activeTab = displayedTab,
                        reducedMotion = reducedMotion,
                        onSelectTab = onTabSelected
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = displayedTab == item.tab
                            val isAdd = item.tab == MainTab.ADD
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onTabSelected(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.labelDe,
                                        modifier = Modifier.size(if (isAdd) 32.dp else 24.dp)
                                    )
                                },
                                label = if (isAdd) null else {
                                    { Text(item.tab.labelDe) }
                                },
                                modifier = Modifier.testTag("nav_rail_${item.tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
                        val headerSubtitle = when (displayedTab) {
                            MainTab.ADD -> "Ziel: ${state.preferredMealForAdd.labelDe}"
                            else -> null
                        }

                        GabelwurfTopHeader(
                            title = displayedTab.labelDe,
                            subtitle = headerSubtitle,
                            streakDays = state.sevenDayAnalytics.streakDays
                        )

                        if (state.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else {
                            // Keep mounted tabs warm & pre-measured so switching is a zero-ms place-only swap
                            Box(modifier = Modifier.weight(1f)) {
                                if (MainTab.DIARY in mountedTabs) {
                                    KeepAliveTabSlot(active = displayedTab == MainTab.DIARY) {
                                        DiaryScreen(
                                            state = state,
                                            onShiftDate = viewModel::shiftDate,
                                            onSelectDate = viewModel::selectDate,
                                            onOpenFoodModal = { meal -> foodModalMeal = meal },
                                            onOpenEditEntry = { entry -> editingEntry = entry },
                                            onDeleteEntry = viewModel::deleteDiaryEntry,
                                            onShareMeal = { meal ->
                                                val shareUrl = viewModel.buildShareMealUrl(meal)
                                                if (shareUrl != null) {
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "Mein ${meal.labelDe} in Gabelwurf: $shareUrl"
                                                        )
                                                    }
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent.createChooser(sendIntent, "${meal.labelDe} teilen")
                                                        )
                                                    }.onFailure {
                                                        viewModel.emitToast(shareUnavailableMsg)
                                                    }
                                                }
                                            },
                                            onCopyMealFromYesterday = { meal ->
                                                val yesterday = DateUtil.shiftKey(state.selectedDateKey, -1)
                                                viewModel.copyMealFromDate(meal, yesterday, state.selectedDateKey)
                                            },
                                            onCopyMealToToday = { meal ->
                                                viewModel.copyMealFromDate(meal, state.selectedDateKey, state.todayKey)
                                            },
                                            onOpenAddActivity = {
                                                editingActivity = null
                                                showAddActivityDialog = true
                                            },
                                            onEditActivity = { activity ->
                                                editingActivity = activity
                                                showAddActivityDialog = true
                                            },
                                            onDeleteActivity = viewModel::deleteActivity,
                                            onCreateDemoWeek = viewModel::createDemoWeek,
                                            listState = diaryListState,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                if (MainTab.ANALYTICS in mountedTabs) {
                                    KeepAliveTabSlot(active = displayedTab == MainTab.ANALYTICS) {
                                        AnalyticsScreen(
                                            state = state,
                                            onOpenAddMeasurement = {
                                                editingMeasurement = null
                                                showAddMeasurementDialog = true
                                            },
                                            onEditMeasurement = { m ->
                                                editingMeasurement = m
                                                showAddMeasurementDialog = true
                                            },
                                            onDeleteMeasurement = viewModel::deleteBodyMeasurement,
                                            onOpenEditGoals = { showEditGoalsDialog = true },
                                            onOpenQuickAdd = {
                                                viewModel.openAddForMeal(
                                                    DateUtil.resolveMealMode(state.preferences.defaultMealMode),
                                                    AddSubTab.QUICK_ADD
                                                )
                                            },
                                            onCreateDemoWeek = viewModel::createDemoWeek,
                                            onDeleteDemoData = viewModel::deleteDemoData,
                                            listState = analyticsListState,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                if (MainTab.ADD in mountedTabs) {
                                    KeepAliveTabSlot(active = displayedTab == MainTab.ADD) {
                                        AddScreen(
                                            state = state,
                                            onSelectSubTab = viewModel::selectAddSubTab,
                                            onSelectMeal = viewModel::setPreferredMealForAdd,
                                            onLogProduct = { p, g, m -> viewModel.logProduct(p, g, m) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onEditCustomProduct = { product -> editingCustomProduct = product },
                                            onSearchOnline = viewModel::searchOnlineFoods,
                                            onClearOnlineResults = viewModel::clearOnlineResults,
                                            onSendChatMessage = viewModel::sendChatMessage,
                                            onImportChatItem = viewModel::importParsedChatItem,
                                            onGoToSettings = { onTabSelected(MainTab.SETTINGS) },
                                            onOpenBarcodeScanner = {
                                                scannerMealOverride = null
                                                showBarcodeScanner = true
                                            },
                                            onLookupBarcodeManual = { barcode, callback ->
                                                scope.launch {
                                                    val result = viewModel.resolveBarcode(barcode)
                                                    callback(result)
                                                }
                                            },
                                            onCreateNewWithBarcode = viewModel::openNewProductWithBarcode,
                                            onLogQuickAdd = { label, meal, kcal, p, c, f, fi ->
                                                viewModel.logQuickAdd(label, meal, kcal, p, c, f, fi)
                                            },
                                            onCreateCustomProduct = viewModel::createAndOptionalLogCustomProduct,
                                            onAnalyzeOcrImage = viewModel::analyzeNutritionImage,
                                            onClearPendingOcr = viewModel::clearPendingOcrResult,
                                            onClearPendingBarcode = viewModel::clearPendingBarcode,
                                            onShowToast = viewModel::emitToast,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                if (MainTab.SQUAD in mountedTabs) {
                                    KeepAliveTabSlot(active = displayedTab == MainTab.SQUAD) {
                                        SquadScreen(
                                            state = state,
                                            onUpdateDisplayName = viewModel::updateSocialDisplayName,
                                            onRedeemInviteOrBundle = viewModel::handleIncomingDeepLinkOrCode,
                                            onCheerMember = viewModel::cheerSquadMember,
                                            onRemoveMember = viewModel::removeSquadMember,
                                            onShowToast = viewModel::emitToast,
                                            listState = squadListState,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                if (MainTab.SETTINGS in mountedTabs) {
                                    KeepAliveTabSlot(active = displayedTab == MainTab.SETTINGS) {
                                        SettingsScreen(
                                            state = state,
                                            onUpdatePreferences = viewModel::updatePreferences,
                                            onOpenEditGoals = { showEditGoalsDialog = true },
                                            onSaveApiKey = viewModel::saveGeminiApiKey,
                                            onTestApiKey = viewModel::testGeminiApiKey,
                                            onClearApiKey = viewModel::clearGeminiApiKey,
                                            onSetChatAutoAdd = viewModel::setChatAutoAdd,
                                            onClearChatHistory = viewModel::clearChatHistory,
                                            onResetSeedFoods = viewModel::resetSeedFoods,
                                            onBuildBackupJson = viewModel::buildBackupJson,
                                            onRestoreBackupJson = viewModel::restoreBackupJson,
                                            onCreateDemoWeek = viewModel::createDemoWeek,
                                            onDeleteDemoData = viewModel::deleteDemoData,
                                            onResetAllData = viewModel::resetAllUserData,
                                            onShowToast = viewModel::emitToast,
                                            listState = settingsListState,
                                            modifier = Modifier.fillMaxSize()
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

    foodModalMeal?.let { meal ->
        FoodSelectModal(
            initialMeal = meal,
            products = state.products,
            recentUsage = state.recentProductUsage,
            onlineResults = state.onlineSearchResults,
            isSearchingOnline = state.isSearchingOnline,
            onSearchOnline = viewModel::searchOnlineFoods,
            onClearOnlineResults = viewModel::clearOnlineResults,
            onDismiss = { foodModalMeal = null },
            onToggleFavorite = viewModel::toggleFavorite,
            onEditCustomProduct = { product -> editingCustomProduct = product },
            onOpenScanner = { targetMeal ->
                scannerMealOverride = targetMeal
                showBarcodeScanner = true
            },
            onSaveEntry = { product, grams, targetMeal ->
                viewModel.logProduct(product, grams, targetMeal)
            }
        )
    }

    editingEntry?.let { entry ->
        val linkedProduct = remember(entry.productId, state.productById) {
            entry.productId?.let { pid -> state.productById[pid] }
        }
        EditEntryModal(
            entry = entry,
            linkedProduct = linkedProduct,
            onDismiss = { editingEntry = null },
            onSave = { grams, meal, quickName, quickKcal, quickP, quickC, quickF, quickFi ->
                viewModel.updateDiaryEntry(
                    original = entry,
                    newGrams = grams,
                    newMeal = meal,
                    quickName = quickName,
                    quickKcal = quickKcal,
                    quickProtein = quickP,
                    quickCarbs = quickC,
                    quickFat = quickF,
                    quickFiber = quickFi
                )
            },
            onDuplicateToday = { viewModel.duplicateDiaryEntryForToday(entry) },
            onDelete = { viewModel.deleteDiaryEntry(entry.id) }
        )
    }

    editingCustomProduct?.let { product ->
        EditCustomProductDialog(
            product = product,
            onDismiss = { editingCustomProduct = null },
            onSave = viewModel::updateCustomProduct,
            onDelete = viewModel::deleteCustomProduct
        )
    }

    if (showBarcodeScanner) {
        val targetMeal = scannerMealOverride ?: state.preferredMealForAdd
        BarcodeScannerModal(
            selectedMeal = targetMeal,
            onDismiss = {
                showBarcodeScanner = false
                scannerMealOverride = null
            },
            onResolveBarcode = { barcode -> viewModel.resolveBarcode(barcode) },
            onLogProduct = { product, grams, meal -> viewModel.logProduct(product, grams, meal) },
            onCreateNewWithBarcode = { barcode -> viewModel.openNewProductWithBarcode(barcode) }
        )
    }

    if (showAddActivityDialog) {
        val existing = editingActivity
        AddActivityDialog(
            targetDateKey = state.selectedDateKey,
            existing = existing,
            onDismiss = {
                showAddActivityDialog = false
                editingActivity = null
            },
            onSave = { name, category, durationMin, kcalBurned ->
                if (existing != null) {
                    viewModel.updateActivity(existing, name, category, durationMin, kcalBurned)
                } else {
                    viewModel.addActivity(name, category, durationMin, kcalBurned, state.selectedDateKey)
                }
            }
        )
    }

    if (showAddMeasurementDialog) {
        val existing = editingMeasurement
        AddBodyMeasurementDialog(
            initialHeightCm = state.goals.heightCm,
            existing = existing,
            onDismiss = {
                showAddMeasurementDialog = false
                editingMeasurement = null
            },
            onSave = { dateKey, weightKg, heightCm, note ->
                if (existing != null) {
                    viewModel.updateBodyMeasurement(existing, dateKey, weightKg, heightCm, note)
                } else {
                    viewModel.addBodyMeasurement(dateKey, weightKg, heightCm, note)
                }
            }
        )
    }

    if (showEditGoalsDialog) {
        EditGoalsDialog(
            currentGoals = state.goals,
            onDismiss = { showEditGoalsDialog = false },
            onSave = viewModel::saveGoals
        )
    }

    state.pendingBundleImport?.let { bundle ->
        SharedMealImportDialog(
            bundle = bundle,
            onDismiss = viewModel::dismissPendingBundle,
            onConfirmImport = viewModel::confirmImportPendingBundle
        )
    }
}

@Composable
private fun KeepAliveTabSlot(
    active: Boolean,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = if (active) 1f else 0f
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                if (active) {
                    layout(placeable.width, placeable.height) {
                        placeable.place(0, 0)
                    }
                } else {
                    layout(0, 0) {}
                }
            }
            .then(if (active) Modifier else Modifier.clearAndSetSemantics {})
    ) {
        content()
    }
}

@Composable
private fun IosBottomTabBar(
    activeTab: MainTab,
    reducedMotion: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NAV_ITEMS.forEach { item ->
                    val selected = activeTab == item.tab
                    val currentSelected by rememberUpdatedState(selected)
                    var isFingerDown by remember { mutableStateOf(false) }
                    var firedOnDown by remember { mutableStateOf(false) }

                    if (item.tab == MainTab.ADD) {
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val lipTravelPx = with(LocalDensity.current) { 7.dp.toPx() }
                        val plusDepth = remember { Animatable(0f) }
                        val releasePop = remember { Animatable(0f) }
                        val haloProgress = remember { Animatable(0f) }
                        val isHeldRef = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
                        var plusAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                        val effectivePress = isFingerDown || isPressed

                        fun startFullPlusCycle(waitFramesForTabSwitch: Boolean) {
                            if (reducedMotion) return
                            plusAnimJob?.cancel()
                            plusAnimJob = scope.launch {
                                if (waitFramesForTabSwitch) {
                                    withFrameNanos { }
                                    withFrameNanos { }
                                }
                                // 1. Always travel ALL the way down into the socket, even on a very short tap
                                plusDepth.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                                )
                                // 2. Stay bottomed out while held, or a crisp 45ms cushion on quick taps
                                if (isHeldRef.get()) {
                                    while (isHeldRef.get()) {
                                        delay(16)
                                    }
                                } else {
                                    delay(45)
                                }
                                // 3. Launch long, satisfying bouncy overshoot rebound + aqua halo burst
                                launch {
                                    releasePop.stop()
                                    releasePop.snapTo(0f)
                                    releasePop.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                                    )
                                    releasePop.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.38f,
                                            stiffness = 140f
                                        )
                                    )
                                }
                                launch {
                                    haloProgress.stop()
                                    haloProgress.snapTo(0f)
                                    haloProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                                    )
                                }
                                plusDepth.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.34f,
                                        stiffness = 135f
                                    )
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .semantics { contentDescription = item.tab.labelDe }
                                .pointerInput(item.tab) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        isFingerDown = true
                                        isHeldRef.set(true)
                                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        val switching = !currentSelected
                                        if (switching) {
                                            firedOnDown = true
                                            // Switch destination immediately BEFORE any animation frame starts
                                            currentOnSelectTab(item.tab)
                                        } else {
                                            firedOnDown = false
                                        }
                                        startFullPlusCycle(waitFramesForTabSwitch = switching)
                                        val up = waitForUpOrCancellation()
                                        isFingerDown = false
                                        isHeldRef.set(false)
                                        if (up != null) {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        } else {
                                            firedOnDown = false
                                        }
                                    }
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        if (firedOnDown) {
                                            firedOnDown = false
                                        } else {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            val switching = !currentSelected
                                            currentOnSelectTab(item.tab)
                                            isHeldRef.set(false)
                                            startFullPlusCycle(waitFramesForTabSwitch = switching)
                                        }
                                    }
                                )
                                .testTag("nav_${item.tab.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            val faceBrush = if (selected || effectivePress) Tactile3DPalette.CenterAddBrushSelected else Tactile3DPalette.CenterAddBrush
                            val lipColor = Tactile3DPalette.CenterAddLip
                            val borderColor = if (selected || effectivePress) Tactile3DPalette.CenterAddBorderSelected else Tactile3DPalette.CenterAddBorder
                            val iconColor = Tactile3DPalette.CenterAddIcon

                            Box(
                                modifier = Modifier
                                    .width(50.dp)
                                    .height(59.dp)
                                    .drawBehind {
                                        val p = haloProgress.value
                                        if (p > 0f && p < 1f && !reducedMotion) {
                                            val fade = (1f - p) * (1f - p)
                                            val baseR = 25.dp.toPx()
                                            val ringR = baseR + p * 12.dp.toPx()
                                            val center = Offset(size.width / 2f, baseR + (lipTravelPx * 0.45f))
                                            drawCircle(
                                                color = AquaMint.copy(alpha = fade * 0.30f),
                                                radius = ringR,
                                                center = center
                                            )
                                            drawCircle(
                                                color = AquaCyan.copy(alpha = fade * 0.85f),
                                                radius = ringR,
                                                center = center,
                                                style = Stroke(width = (3.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f))
                                            )
                                        }
                                    }
                            ) {
                                // Deep sculpted round tactile 3D bottom lip (socket)
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(lipColor, CircleShape)
                                )
                                // Round tactile 3D face that plunges fully into the socket & bounces back with real overshoot
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer {
                                            val rawDepth = plusDepth.value.coerceIn(-0.42f, 1.08f)
                                            val posDepth = rawDepth.coerceIn(0f, 1f)
                                            val pop = releasePop.value
                                            translationY = rawDepth * lipTravelPx
                                            if (!reducedMotion) {
                                                scaleX = 1f + posDepth * 0.055f + pop * 0.08f
                                                scaleY = 1f - posDepth * 0.075f + pop * 0.08f
                                            }
                                        }
                                        .background(faceBrush, CircleShape)
                                        .border(1.2.dp, borderColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Ambient depression shade (draw-phase only)
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .graphicsLayer {
                                                val posDepth = plusDepth.value.coerceIn(0f, 1f)
                                                alpha = posDepth * 0.18f
                                            }
                                            .background(Color.Black, CircleShape)
                                    )
                                    // Crisp aqua sheen flash on release pop (draw-phase only)
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .graphicsLayer {
                                                val p = haloProgress.value
                                                alpha = if (p > 0f && p < 1f && !reducedMotion) (1f - p) * 0.28f else 0f
                                            }
                                            .background(Color.White, CircleShape)
                                    )
                                    Canvas(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                if (!reducedMotion) {
                                                    val posDepth = plusDepth.value.coerceIn(0f, 1f)
                                                    val pop = releasePop.value
                                                    val iconScale = (1f - (posDepth * 0.16f) + (pop * 0.15f)).coerceIn(0.76f, 1.25f)
                                                    scaleX = iconScale
                                                    scaleY = iconScale
                                                }
                                            }
                                    ) {
                                        val stroke = 3.5.dp.toPx()
                                        val half = size.minDimension / 2f
                                        drawLine(
                                            color = iconColor,
                                            start = Offset(half, 1.dp.toPx()),
                                            end = Offset(half, size.height - 1.dp.toPx()),
                                            strokeWidth = stroke,
                                            cap = StrokeCap.Round
                                        )
                                        drawLine(
                                            color = iconColor,
                                            start = Offset(1.dp.toPx(), half),
                                            end = Offset(size.width - 1.dp.toPx(), half),
                                            strokeWidth = stroke,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val popScale = remember { Animatable(1f) }
                        fun triggerIconPop() {
                            if (!reducedMotion) {
                                scope.launch {
                                    popScale.stop()
                                    // Slower, silkier swell & settle (~650ms total) rendered strictly after page switch
                                    popScale.animateTo(
                                        targetValue = 1.30f,
                                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                    )
                                    popScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.62f,
                                            stiffness = 150f
                                        )
                                    )
                                }
                            }
                        }

                        val tint = if (selected || isFingerDown) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .pointerInput(item.tab) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        isFingerDown = true
                                        if (!currentSelected) {
                                            firedOnDown = true
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            // Switch destination synchronously BEFORE icon pop animation starts
                                            currentOnSelectTab(item.tab)
                                            scope.launch {
                                                withFrameNanos { }
                                                withFrameNanos { }
                                                triggerIconPop()
                                            }
                                        } else {
                                            firedOnDown = false
                                            scope.launch {
                                                withFrameNanos { }
                                                triggerIconPop()
                                            }
                                        }
                                        val up = waitForUpOrCancellation()
                                        isFingerDown = false
                                        if (up == null) firedOnDown = false
                                    }
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        if (firedOnDown) {
                                            firedOnDown = false
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            currentOnSelectTab(item.tab)
                                            scope.launch {
                                                withFrameNanos { }
                                                withFrameNanos { }
                                                triggerIconPop()
                                            }
                                        }
                                    }
                                )
                                .padding(vertical = 4.dp)
                                .testTag("nav_${item.tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.tab.labelDe,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        val s = popScale.value.coerceAtLeast(1f)
                                        scaleX = s
                                        scaleY = s
                                    }
                            )
                            Text(
                                text = item.tab.labelDe,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
