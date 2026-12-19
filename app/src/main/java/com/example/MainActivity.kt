package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.example.ui.theme.GabelwurfTheme
import com.example.ui.theme.Tactile3DPalette
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: GabelwurfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            GabelwurfApp(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTimeSnapshot()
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

    val onTabSelected: (MainTab) -> Unit = { tab ->
        if (tab == state.activeTab) {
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

    if (state.activeTab != MainTab.DIARY) {
        BackHandler {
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
                        activeTab = state.activeTab,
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
                            val selected = state.activeTab == item.tab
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
                        val headerSubtitle = when (state.activeTab) {
                            MainTab.DIARY -> if (state.selectedDateKey == state.todayKey) {
                                "${state.currentGreeting} · ${state.detectedMealForNow.labelDe}"
                            } else {
                                DateUtil.formatDisplayLabelDe(state.selectedDateKey)
                            }
                            MainTab.ADD -> "Ziel: ${state.preferredMealForAdd.labelDe}"
                            else -> null
                        }

                        GabelwurfTopHeader(
                            title = state.activeTab.labelDe,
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
                            // Instant tab switching with zero fade lag and preserved scroll states
                            Box(modifier = Modifier.weight(1f)) {
                                when (state.activeTab) {
                                    MainTab.DIARY -> DiaryScreen(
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

                                    MainTab.ANALYTICS -> AnalyticsScreen(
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

                                    MainTab.ADD -> AddScreen(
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
                                        onGoToSettings = { viewModel.selectTab(MainTab.SETTINGS) },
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

                                    MainTab.SQUAD -> SquadScreen(
                                        state = state,
                                        onUpdateDisplayName = viewModel::updateSocialDisplayName,
                                        onRedeemInviteOrBundle = viewModel::handleIncomingDeepLinkOrCode,
                                        onCheerMember = viewModel::cheerSquadMember,
                                        onRemoveMember = viewModel::removeSquadMember,
                                        onShowToast = viewModel::emitToast,
                                        listState = squadListState,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    MainTab.SETTINGS -> SettingsScreen(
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
private fun IosBottomTabBar(
    activeTab: MainTab,
    reducedMotion: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    val haptic = LocalHapticFeedback.current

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
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NAV_ITEMS.forEach { item ->
                    val selected = activeTab == item.tab
                    if (item.tab == MainTab.ADD) {
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val pressOffsetPx = with(LocalDensity.current) { 3.5.dp.toPx() }
                        val pressProgress by animateFloatAsState(
                            targetValue = if (isPressed) 1f else 0f,
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = 980f
                            ),
                            label = "CenterAddPressProgress"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.93f
                                selected -> 1.06f
                                else -> 1f
                            },
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = 620f
                            ),
                            label = "CenterAddScale"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .semantics { contentDescription = item.tab.labelDe }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(item.tab)
                                    }
                                )
                                .testTag("nav_${item.tab.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            val faceBrush = if (selected) Tactile3DPalette.CenterAddBrushSelected else Tactile3DPalette.CenterAddBrush
                            val lipColor = Tactile3DPalette.CenterAddLip
                            val borderColor = if (selected) Tactile3DPalette.CenterAddBorderSelected else Tactile3DPalette.CenterAddBorder
                            val iconColor = Tactile3DPalette.CenterAddIcon

                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                    .width(50.dp)
                                    .height(54.dp)
                            ) {
                                // Round tactile 3D bottom lip
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(lipColor, CircleShape)
                                )
                                // Round tactile 3D gradient face
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer {
                                            translationY = pressProgress * pressOffsetPx
                                        }
                                        .background(faceBrush, CircleShape)
                                        .border(1.dp, borderColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(22.dp)) {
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
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.88f
                                selected -> 1.1f
                                else -> 1.0f
                            },
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = 750f
                            ),
                            label = "TabIconBounce_${item.tab.route}"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = false, radius = 28.dp),
                                    role = Role.Tab,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(item.tab)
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
                                        scaleX = iconScale
                                        scaleY = iconScale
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
