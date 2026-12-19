package com.example.ui.state

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.data.local.GabelwurfDatabase
import com.example.data.local.GabelwurfRepository
import com.example.data.local.PreferencesStore
import com.example.data.remote.GeminiClient
import com.example.data.remote.OpenFoodFactsClient
import com.example.domain.logic.BundleCodec
import com.example.domain.logic.NutritionCalculator
import com.example.domain.model.AIChatMessage
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEntry
import com.example.domain.model.AdaptiveTdeeResult
import com.example.domain.model.AppPreferences
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.ChatSender
import com.example.domain.model.DailyGoals
import com.example.domain.model.DailySummary
import com.example.domain.model.DeepLinkPayload
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.model.OcrNutritionResult
import com.example.domain.model.ParsedFoodItem
import com.example.domain.model.SevenDayAnalytics
import com.example.domain.model.SharedMealBundle
import com.example.domain.model.SquadMember
import com.example.domain.model.TrendDirection
import com.example.domain.model.UserSocialProfile
import com.example.domain.util.DateUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

enum class MainTab(val route: String, val labelDe: String) {
    DIARY("diary", "Tagebuch"),
    ANALYTICS("analytics", "Analysen"),
    ADD("add", "Hinzufügen"),
    SQUAD("squad", "Squad"),
    SETTINGS("settings", "Einstellungen");

    companion object {
        fun fromRoute(route: String?): MainTab =
            entries.firstOrNull { it.route == route } ?: DIARY
    }
}

enum class AddSubTab(val labelDe: String) {
    QUICK_ADD("Quick Add"),
    SCANNER("Scanner"),
    SEARCH("Suche"),
    CHAT("KI-Chat"),
    CUSTOM("Eigenes");

    companion object {
        fun fromName(name: String?): AddSubTab =
            entries.firstOrNull { it.name == name } ?: QUICK_ADD
    }
}

enum class ToastUndoAction {
    DELETE_ADDED,
    RESTORE_DELETED
}

data class ToastEvent(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val undoEntryId: String? = null,
    val undoAction: ToastUndoAction? = if (undoEntryId != null) ToastUndoAction.DELETE_ADDED else null
)

@Immutable
data class TimeSnapshot(
    val todayKey: String = DateUtil.todayKey(),
    val hourOfDay: Int = DateUtil.currentHourOfDay()
)

@Immutable
data class GabelwurfUiState(
    val isLoading: Boolean = true,
    val todayKey: String = DateUtil.todayKey(),
    val selectedDateKey: String = DateUtil.todayKey(),
    val activeTab: MainTab = MainTab.DIARY,
    val activeAddSubTab: AddSubTab = AddSubTab.QUICK_ADD,
    val preferredMealForAdd: MealType = DateUtil.detectMealForHour(),
    val detectedMealForNow: MealType = DateUtil.detectMealForHour(),
    val currentGreeting: String = DateUtil.greetingForHour(),
    val products: List<FoodProduct> = emptyList(),
    val productById: Map<String, FoodProduct> = emptyMap(),
    val recentProductUsage: Map<String, Long> = emptyMap(),
    val entries: List<DiaryEntry> = emptyList(),
    val bodyMeasurements: List<BodyMeasurement> = emptyList(),
    val activities: List<ActivityEntry> = emptyList(),
    val goals: DailyGoals = DailyGoals(),
    val preferences: AppPreferences = AppPreferences(),
    val chatMessages: List<AIChatMessage> = emptyList(),
    val chatAutoAdd: Boolean = false,
    val socialProfile: UserSocialProfile? = null,
    val squadMembers: List<SquadMember> = emptyList(),
    val geminiApiKey: String? = null,
    val dailySummary: DailySummary = NutritionCalculator.computeDailySummary(
        DateUtil.todayKey(), emptyList(), emptyList(), DailyGoals(), false
    ),
    val sevenDayAnalytics: SevenDayAnalytics = SevenDayAnalytics(0, 0.0, 0, 0, 0, 0, null),
    val adaptiveTdee: AdaptiveTdeeResult = AdaptiveTdeeResult(2100, 0.0, TrendDirection.UNBEKANNT, false, null),
    val onlineSearchResults: List<FoodProduct> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val isChatLoading: Boolean = false,
    val isOcrLoading: Boolean = false,
    val pendingOcrResult: OcrNutritionResult? = null,
    val pendingScannedBarcode: String? = null,
    val pendingBundleImport: SharedMealBundle? = null
)

private data class ProductsBundle(
    val products: List<FoodProduct>,
    val productById: Map<String, FoodProduct>
)

private data class AnalyticsSourceBundle(
    val entries: List<DiaryEntry>,
    val recentProductUsage: Map<String, Long>,
    val measurements: List<BodyMeasurement>,
    val activities: List<ActivityEntry>,
    val goals: DailyGoals
)

private data class ComputedAnalyticsBundle(
    val source: AnalyticsSourceBundle,
    val selectedDateKey: String,
    val todayKey: String,
    val includeActivityInRing: Boolean,
    val dailySummary: DailySummary,
    val sevenDayAnalytics: SevenDayAnalytics,
    val adaptiveTdee: AdaptiveTdeeResult
)

private data class SettingsDataBundle(
    val preferences: AppPreferences,
    val chatAutoAdd: Boolean,
    val apiKey: String?,
    val chatMessages: List<AIChatMessage>,
    val socialProfile: UserSocialProfile?,
    val squadMembers: List<SquadMember>
)

private data class UiMetaBundle(
    val isLoading: Boolean,
    val selectedDateKey: String,
    val activeTab: MainTab,
    val activeAddSubTab: AddSubTab,
    val preferredMeal: MealType?,
    val timeSnapshot: TimeSnapshot
)

private data class TransientAsyncBundle(
    val onlineSearchResults: List<FoodProduct>,
    val isSearchingOnline: Boolean,
    val isChatLoading: Boolean,
    val isOcrLoading: Boolean,
    val pendingOcrResult: OcrNutritionResult?,
    val pendingScannedBarcode: String?,
    val pendingBundleImport: SharedMealBundle?
)

class GabelwurfViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository: GabelwurfRepository by lazy {
        GabelwurfRepository(
            db = GabelwurfDatabase.getInstance(application),
            preferencesStore = PreferencesStore(application)
        )
    }
    private val offClient: OpenFoodFactsClient by lazy { OpenFoodFactsClient() }
    private val geminiClient: GeminiClient by lazy { GeminiClient() }

    private val isLoadingFlow = MutableStateFlow(true)
    private val selectedDateKeyFlow = MutableStateFlow(
        savedStateHandle.get<String>(KEY_SELECTED_DATE)
            ?.takeIf { DateUtil.isValidDateKey(it) }
            ?: DateUtil.todayKey()
    )
    private val activeTabFlow = MutableStateFlow(
        MainTab.fromRoute(savedStateHandle.get<String>(KEY_ACTIVE_TAB))
    )
    val activeTabState: StateFlow<MainTab> = activeTabFlow.asStateFlow()
    private val activeAddSubTabFlow = MutableStateFlow(
        AddSubTab.fromName(savedStateHandle.get<String>(KEY_ACTIVE_ADD_SUBTAB))
    )
    private val preferredMealOverrideFlow = MutableStateFlow<MealType?>(null)
    private val timeSnapshotFlow = MutableStateFlow(TimeSnapshot())

    private val onlineResultsFlow = MutableStateFlow<List<FoodProduct>>(emptyList())
    private val isSearchingOnlineFlow = MutableStateFlow(false)
    private val isChatLoadingFlow = MutableStateFlow(false)
    private val isOcrLoadingFlow = MutableStateFlow(false)
    private val pendingOcrFlow = MutableStateFlow<OcrNutritionResult?>(null)
    private val pendingBarcodeFlow = MutableStateFlow<String?>(savedStateHandle.get<String>(KEY_PENDING_BARCODE))
    private val pendingBundleFlow = MutableStateFlow<SharedMealBundle?>(null)

    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private var undoTimerJob: Job? = null
    private val lastUndoId = MutableStateFlow<String?>(null)
    private val lastDeletedEntry = MutableStateFlow<DiaryEntry?>(null)

    // Product favorites/edits NEVER trigger daily summary, 7-day analytics, or TDEE recomputation
    private val productsBundleFlow = repository.productsFlow
        .map { list ->
            val map = HashMap<String, FoodProduct>(list.size)
            for (p in list) map[p.id] = p
            ProductsBundle(products = list, productById = map)
        }
        .flowOn(Dispatchers.Default)

    private val entriesWithUsageFlow = repository.diaryEntriesFlow
        .map { entries -> entries to NutritionCalculator.buildRecentUsageMap(entries) }
        .flowOn(Dispatchers.Default)

    private val analyticsSourceFlow = combine(
        entriesWithUsageFlow,
        repository.bodyMeasurementsFlow,
        repository.activitiesFlow,
        repository.goalsFlow
    ) { (entries, recentUsage), measurements, activities, goals ->
        AnalyticsSourceBundle(entries, recentUsage, measurements, activities, goals)
    }.flowOn(Dispatchers.Default)

    private val includeActivityFlow = repository.preferencesFlow
        .map { it.includeActivityInRing }
        .distinctUntilChanged()

    private val todayKeyFlow = timeSnapshotFlow
        .map { it.todayKey }
        .distinctUntilChanged()

    // Heavy calculations only run when underlying diary/activity/body/goal data, selected date, day/midnight, or activity setting changes!
    private val computedAnalyticsFlow = combine(
        analyticsSourceFlow,
        selectedDateKeyFlow,
        todayKeyFlow,
        includeActivityFlow
    ) { source, selectedDate, todayKey, includeActivity ->
        val dailySummary = NutritionCalculator.computeDailySummary(
            dateKey = selectedDate,
            entries = source.entries,
            activities = source.activities,
            goals = source.goals,
            includeActivityInRing = includeActivity
        )
        val analytics = NutritionCalculator.computeSevenDayAnalytics(
            todayKey = todayKey,
            entries = source.entries,
            activities = source.activities,
            measurements = source.measurements,
            goals = source.goals
        )
        val tdee = NutritionCalculator.computeAdaptiveTdee(
            todayKey = todayKey,
            measurements = source.measurements,
            entries = source.entries,
            activities = source.activities,
            goals = source.goals
        )
        ComputedAnalyticsBundle(
            source = source,
            selectedDateKey = selectedDate,
            todayKey = todayKey,
            includeActivityInRing = includeActivity,
            dailySummary = dailySummary,
            sevenDayAnalytics = analytics,
            adaptiveTdee = tdee
        )
    }.flowOn(Dispatchers.Default)

    private val settingsBundleFlow = combine(
        repository.preferencesFlow,
        repository.chatAutoAddFlow,
        repository.apiKeyFlow,
        repository.chatMessagesFlow,
        repository.socialProfileFlow,
        repository.squadMembersFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SettingsDataBundle(
            preferences = values[0] as AppPreferences,
            chatAutoAdd = values[1] as Boolean,
            apiKey = values[2] as String?,
            chatMessages = values[3] as List<AIChatMessage>,
            socialProfile = values[4] as UserSocialProfile?,
            squadMembers = values[5] as List<SquadMember>
        )
    }.flowOn(Dispatchers.Default)

    private val uiMetaFlow = combine(
        isLoadingFlow,
        selectedDateKeyFlow,
        activeTabFlow,
        activeAddSubTabFlow,
        preferredMealOverrideFlow,
        timeSnapshotFlow
    ) { values ->
        UiMetaBundle(
            isLoading = values[0] as Boolean,
            selectedDateKey = values[1] as String,
            activeTab = values[2] as MainTab,
            activeAddSubTab = values[3] as AddSubTab,
            preferredMeal = values[4] as MealType?,
            timeSnapshot = values[5] as TimeSnapshot
        )
    }

    private val transientAsyncFlow = combine(
        onlineResultsFlow,
        isSearchingOnlineFlow,
        isChatLoadingFlow,
        isOcrLoadingFlow,
        pendingOcrFlow,
        pendingBarcodeFlow,
        pendingBundleFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        TransientAsyncBundle(
            onlineSearchResults = values[0] as List<FoodProduct>,
            isSearchingOnline = values[1] as Boolean,
            isChatLoading = values[2] as Boolean,
            isOcrLoading = values[3] as Boolean,
            pendingOcrResult = values[4] as OcrNutritionResult?,
            pendingScannedBarcode = values[5] as String?,
            pendingBundleImport = values[6] as SharedMealBundle?
        )
    }

    val uiState: StateFlow<GabelwurfUiState> = combine(
        productsBundleFlow,
        computedAnalyticsFlow,
        settingsBundleFlow,
        uiMetaFlow,
        transientAsyncFlow
    ) { productsBundle, computed, settings, meta, async ->
        val defaultMeal = DateUtil.resolveMealMode(
            settings.preferences.defaultMealMode,
            meta.timeSnapshot.hourOfDay
        )
        val detectedNow = DateUtil.detectMealForHour(meta.timeSnapshot.hourOfDay)
        val greeting = DateUtil.greetingForHour(meta.timeSnapshot.hourOfDay)
        GabelwurfUiState(
            isLoading = meta.isLoading,
            todayKey = meta.timeSnapshot.todayKey,
            selectedDateKey = meta.selectedDateKey,
            activeTab = meta.activeTab,
            activeAddSubTab = meta.activeAddSubTab,
            preferredMealForAdd = meta.preferredMeal ?: defaultMeal,
            detectedMealForNow = detectedNow,
            currentGreeting = greeting,
            products = productsBundle.products,
            productById = productsBundle.productById,
            recentProductUsage = computed.source.recentProductUsage,
            entries = computed.source.entries,
            bodyMeasurements = computed.source.measurements,
            activities = computed.source.activities,
            goals = computed.source.goals,
            preferences = settings.preferences,
            chatMessages = settings.chatMessages,
            chatAutoAdd = settings.chatAutoAdd,
            socialProfile = settings.socialProfile,
            squadMembers = settings.squadMembers,
            geminiApiKey = settings.apiKey,
            dailySummary = computed.dailySummary,
            sevenDayAnalytics = computed.sevenDayAnalytics,
            adaptiveTdee = computed.adaptiveTdee,
            onlineSearchResults = async.onlineSearchResults,
            isSearchingOnline = async.isSearchingOnline,
            isChatLoading = async.isChatLoading,
            isOcrLoading = async.isOcrLoading,
            pendingOcrResult = async.pendingOcrResult,
            pendingScannedBarcode = async.pendingScannedBarcode,
            pendingBundleImport = async.pendingBundleImport
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GabelwurfUiState()
        )

    init {
        viewModelScope.launch {
            runCatching { repository.initializeIfNeeded() }
                .onFailure { emitToast("Speicher konnte nicht vollständig initialisiert werden.") }
            isLoadingFlow.value = false
        }
        // Automatically refresh greeting, detected meal, and midnight date rollovers
        viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                refreshTimeSnapshot()
            }
        }
    }

    fun refreshTimeSnapshot() {
        val fresh = TimeSnapshot()
        if (fresh != timeSnapshotFlow.value) {
            val prevToday = timeSnapshotFlow.value.todayKey
            timeSnapshotFlow.value = fresh
            // If user was viewing "yesterday" simply because midnight passed, advance cleanly to new today
            if (selectedDateKeyFlow.value == prevToday && fresh.todayKey != prevToday) {
                selectDate(fresh.todayKey)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        activeTabFlow.value = tab
        savedStateHandle[KEY_ACTIVE_TAB] = tab.route
    }

    fun selectAddSubTab(subTab: AddSubTab) {
        activeAddSubTabFlow.value = subTab
        savedStateHandle[KEY_ACTIVE_ADD_SUBTAB] = subTab.name
    }

    fun openAddForMeal(meal: MealType, subTab: AddSubTab = AddSubTab.QUICK_ADD) {
        preferredMealOverrideFlow.value = meal
        selectAddSubTab(subTab)
        selectTab(MainTab.ADD)
    }

    fun setPreferredMealForAdd(meal: MealType) {
        preferredMealOverrideFlow.value = meal
    }

    fun selectDate(dateKey: String) {
        if (DateUtil.isValidDateKey(dateKey)) {
            selectedDateKeyFlow.value = dateKey
            savedStateHandle[KEY_SELECTED_DATE] = dateKey
        }
    }

    fun shiftDate(deltaDays: Int) {
        val next = DateUtil.shiftKey(selectedDateKeyFlow.value, deltaDays)
        selectDate(next)
    }

    fun logProduct(product: FoodProduct, grams: Int, meal: MealType, dateKey: String = selectedDateKeyFlow.value) {
        viewModelScope.launch {
            if (uiState.value.products.none { it.id == product.id }) {
                repository.upsertProduct(product)
            }
            val safeGrams = grams.coerceAtLeast(1)
            val macros = NutritionCalculator.computeMacros(product, safeGrams)
            val entry = DiaryEntry(
                id = UUID.randomUUID().toString(),
                dateKey = dateKey,
                meal = meal.id,
                productId = product.id,
                name = product.name,
                brand = product.brand,
                barcode = product.barcode,
                grams = safeGrams,
                kcal = macros.kcal,
                protein = macros.protein,
                carbs = macros.carbs,
                fat = macros.fat,
                fiber = macros.fiber,
                isQuickAdd = false,
                isCustomEntry = false,
                isDemo = false,
                createdAt = System.currentTimeMillis()
            )
            repository.upsertDiaryEntry(entry)
            emitUndoToast("${product.name} hinzugefügt", entry.id)
        }
    }

    fun logQuickAdd(
        label: String,
        meal: MealType,
        kcal: Int,
        protein: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        dateKey: String = selectedDateKeyFlow.value
    ) {
        viewModelScope.launch {
            val entry = DiaryEntry(
                id = UUID.randomUUID().toString(),
                dateKey = dateKey,
                meal = meal.id,
                productId = null,
                name = label.trim().ifBlank { "Schnell-Eintrag" },
                brand = null,
                barcode = null,
                grams = 100,
                kcal = kcal.coerceAtLeast(0),
                protein = protein.coerceAtLeast(0.0),
                carbs = carbs.coerceAtLeast(0.0),
                fat = fat.coerceAtLeast(0.0),
                fiber = fiber.coerceAtLeast(0.0),
                isQuickAdd = true,
                isCustomEntry = true,
                isDemo = false,
                createdAt = System.currentTimeMillis()
            )
            repository.upsertDiaryEntry(entry)
            emitUndoToast("${entry.name} geloggt", entry.id)
        }
    }

    fun createAndOptionalLogCustomProduct(
        product: FoodProduct,
        alsoLogForMeal: MealType? = null
    ) {
        viewModelScope.launch {
            repository.upsertProduct(product)
            if (alsoLogForMeal != null) {
                val macros = NutritionCalculator.computeMacros(product, product.defaultServingG)
                val entry = DiaryEntry(
                    id = UUID.randomUUID().toString(),
                    dateKey = selectedDateKeyFlow.value,
                    meal = alsoLogForMeal.id,
                    productId = product.id,
                    name = product.name,
                    brand = product.brand,
                    barcode = product.barcode,
                    grams = product.defaultServingG,
                    kcal = macros.kcal,
                    protein = macros.protein,
                    carbs = macros.carbs,
                    fat = macros.fat,
                    fiber = macros.fiber,
                    isQuickAdd = false,
                    isCustomEntry = false,
                    isDemo = false,
                    createdAt = System.currentTimeMillis()
                )
                repository.upsertDiaryEntry(entry)
                emitUndoToast("${product.name} gespeichert & geloggt", entry.id)
            } else {
                emitToast("${product.name} gespeichert")
            }
            pendingOcrFlow.value = null
            setPendingBarcode(null)
        }
    }

    fun updateCustomProduct(product: FoodProduct) {
        viewModelScope.launch {
            repository.upsertProduct(product)
            emitToast("${product.name} aktualisiert")
        }
    }

    fun deleteCustomProduct(product: FoodProduct) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
            emitToast("${product.name} gelöscht")
        }
    }

    fun toggleFavorite(product: FoodProduct) {
        viewModelScope.launch {
            repository.toggleFavorite(product.id, !product.isFavorite)
        }
    }

    fun updateDiaryEntry(
        original: DiaryEntry,
        newGrams: Int,
        newMeal: MealType,
        quickName: String? = null,
        quickKcal: Int? = null,
        quickProtein: Double? = null,
        quickCarbs: Double? = null,
        quickFat: Double? = null,
        quickFiber: Double? = null
    ) {
        viewModelScope.launch {
            val updated = if (original.isQuickAdd && quickKcal != null) {
                original.copy(
                    name = quickName?.trim()?.takeIf { it.isNotBlank() } ?: original.name,
                    meal = newMeal.id,
                    kcal = quickKcal.coerceAtLeast(0),
                    protein = (quickProtein ?: original.protein).coerceAtLeast(0.0),
                    carbs = (quickCarbs ?: original.carbs).coerceAtLeast(0.0),
                    fat = (quickFat ?: original.fat).coerceAtLeast(0.0),
                    fiber = (quickFiber ?: original.fiber).coerceAtLeast(0.0)
                )
            } else {
                val linked = original.productId?.let { pid ->
                    uiState.value.products.firstOrNull { it.id == pid }
                }
                NutritionCalculator.recalculateEntry(
                    original = original,
                    linkedProduct = linked,
                    newGrams = newGrams,
                    newMeal = newMeal
                )
            }
            repository.upsertDiaryEntry(updated)
            emitToast("Eintrag aktualisiert")
        }
    }

    fun duplicateDiaryEntryForToday(entry: DiaryEntry) {
        viewModelScope.launch {
            val today = DateUtil.todayKey()
            val copy = entry.copy(
                id = UUID.randomUUID().toString(),
                dateKey = today,
                isDemo = false,
                createdAt = System.currentTimeMillis()
            )
            repository.upsertDiaryEntry(copy)
            selectDate(today)
            emitUndoToast("${entry.name} für heute dupliziert", copy.id)
        }
    }

    fun copyMealFromDate(
        meal: MealType,
        sourceDateKey: String,
        targetDateKey: String = selectedDateKeyFlow.value
    ) {
        viewModelScope.launch {
            val sourceEntries = uiState.value.entries.filter {
                it.dateKey == sourceDateKey && MealType.fromId(it.meal) == meal
            }
            if (sourceEntries.isEmpty()) {
                emitToast("Kein ${meal.labelDe} am ${DateUtil.formatShortDe(sourceDateKey)} gefunden.")
                return@launch
            }
            val now = System.currentTimeMillis()
            val clones = sourceEntries.mapIndexed { idx, entry ->
                entry.copy(
                    id = UUID.randomUUID().toString(),
                    dateKey = targetDateKey,
                    isDemo = false,
                    createdAt = now + idx
                )
            }
            repository.upsertDiaryEntries(clones)
            emitToast("${clones.size} Einträge aus ${meal.labelDe} kopiert")
        }
    }

    fun deleteDiaryEntry(entryId: String) {
        viewModelScope.launch {
            val existing = uiState.value.entries.firstOrNull { it.id == entryId }
            repository.deleteDiaryEntry(entryId)
            if (existing != null) {
                emitRestoreUndoToast("„${existing.name}“ gelöscht", existing)
            } else {
                emitToast("Eintrag gelöscht")
            }
        }
    }

    fun restoreLastDeletedEntry() {
        val entry = lastDeletedEntry.value ?: return
        lastDeletedEntry.value = null
        undoTimerJob?.cancel()
        viewModelScope.launch {
            repository.upsertDiaryEntry(entry)
            emitToast("Eintrag wiederhergestellt")
        }
    }

    fun undoLastEntry() {
        val targetId = lastUndoId.value ?: return
        lastUndoId.value = null
        undoTimerJob?.cancel()
        viewModelScope.launch {
            repository.deleteDiaryEntry(targetId)
            emitToast("Eintrag rückgängig gemacht")
        }
    }

    fun addActivity(name: String, category: ActivityCategory, durationMin: Int, kcalBurned: Int, dateKey: String = selectedDateKeyFlow.value) {
        viewModelScope.launch {
            val activity = ActivityEntry(
                id = UUID.randomUUID().toString(),
                dateKey = dateKey,
                name = name.trim().ifBlank { category.labelDe },
                category = category.id,
                durationMin = durationMin.coerceAtLeast(1),
                kcalBurned = kcalBurned.coerceAtLeast(0),
                isDemo = false,
                createdAt = System.currentTimeMillis()
            )
            repository.upsertActivity(activity)
            emitToast("Aktivität hinzugefügt")
        }
    }

    fun updateActivity(original: ActivityEntry, name: String, category: ActivityCategory, durationMin: Int, kcalBurned: Int) {
        viewModelScope.launch {
            repository.upsertActivity(
                original.copy(
                    name = name.trim().ifBlank { category.labelDe },
                    category = category.id,
                    durationMin = durationMin.coerceAtLeast(1),
                    kcalBurned = kcalBurned.coerceAtLeast(0)
                )
            )
            emitToast("Aktivität aktualisiert")
        }
    }

    fun deleteActivity(id: String) {
        viewModelScope.launch {
            repository.deleteActivity(id)
            emitToast("Aktivität entfernt")
        }
    }

    fun addBodyMeasurement(dateKey: String, weightKg: Double, heightCm: Double?, note: String?) {
        viewModelScope.launch {
            val safeDate = if (DateUtil.isValidDateKey(dateKey)) dateKey else DateUtil.todayKey()
            val m = BodyMeasurement(
                id = UUID.randomUUID().toString(),
                dateKey = safeDate,
                weightKg = weightKg,
                heightCm = heightCm,
                note = note?.trim()?.takeIf { it.isNotBlank() },
                isDemo = false,
                createdAt = System.currentTimeMillis()
            )
            repository.upsertBodyMeasurement(m)
            if (heightCm != null) {
                val curGoals = uiState.value.goals
                repository.saveGoals(curGoals.copy(heightCm = heightCm))
            }
            emitToast("Körpermessung gespeichert")
        }
    }

    fun updateBodyMeasurement(original: BodyMeasurement, dateKey: String, weightKg: Double, heightCm: Double?, note: String?) {
        viewModelScope.launch {
            val safeDate = if (DateUtil.isValidDateKey(dateKey)) dateKey else original.dateKey
            repository.upsertBodyMeasurement(
                original.copy(
                    dateKey = safeDate,
                    weightKg = weightKg,
                    heightCm = heightCm,
                    note = note?.trim()?.takeIf { it.isNotBlank() }
                )
            )
            if (heightCm != null) {
                val curGoals = uiState.value.goals
                repository.saveGoals(curGoals.copy(heightCm = heightCm))
            }
            emitToast("Messung aktualisiert")
        }
    }

    fun deleteBodyMeasurement(id: String) {
        viewModelScope.launch {
            repository.deleteBodyMeasurement(id)
            emitToast("Messung entfernt")
        }
    }

    fun saveGoals(goals: DailyGoals) {
        viewModelScope.launch {
            repository.saveGoals(goals)
            emitToast("Richtwerte gespeichert")
        }
    }

    fun updatePreferences(preferences: AppPreferences) {
        val mealChanged = preferences.defaultMealMode != uiState.value.preferences.defaultMealMode
        if (mealChanged) {
            preferredMealOverrideFlow.value = null
        }
        viewModelScope.launch {
            repository.updatePreferences(preferences)
        }
    }

    fun setChatAutoAdd(enabled: Boolean) {
        viewModelScope.launch {
            repository.setChatAutoAdd(enabled)
        }
    }

    fun saveGeminiApiKey(key: String) {
        viewModelScope.launch {
            repository.saveGeminiApiKey(key).fold(
                onSuccess = {
                    emitToast(if (key.isBlank()) "API-Key entfernt" else "API-Key sicher verschlüsselt gespeichert")
                },
                onFailure = {
                    emitToast("API-Key konnte nicht sicher verschlüsselt gespeichert werden.")
                }
            )
        }
    }

    fun testGeminiApiKey(key: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            geminiClient.testApiKey(key).fold(
                onSuccess = { onResult(true, "Verbindung erfolgreich – Key ist gültig.") },
                onFailure = { err -> onResult(false, err.message ?: "Prüfung fehlgeschlagen.") }
            )
        }
    }

    fun clearGeminiApiKey() {
        viewModelScope.launch {
            repository.clearGeminiApiKey()
            emitToast("API-Key gelöscht")
        }
    }

    fun updateSocialDisplayName(name: String) {
        viewModelScope.launch {
            val clean = name.trim()
            if (clean.isNotEmpty()) {
                repository.updateSocialDisplayName(clean)
                emitToast("Anzeigename aktualisiert")
            }
        }
    }

    fun cheerSquadMember(memberId: String) {
        viewModelScope.launch {
            repository.cheerMember(memberId)
            emitToast("Cheer lokal gezählt!")
        }
    }

    fun removeSquadMember(memberId: String) {
        viewModelScope.launch {
            repository.removeSquadMember(memberId)
            emitToast("Mitglied entfernt")
        }
    }

    fun buildShareMealUrl(meal: MealType): String? {
        val entries = uiState.value.dailySummary.mealSummaries[meal]?.entries.orEmpty()
        if (entries.isEmpty()) return null
        val author = uiState.value.socialProfile?.displayName ?: "Gabelwurf-Nutzer"
        val bundle = BundleCodec.buildMealBundle(
            title = "${meal.labelDe} (${DateUtil.formatDisplayLabelDe(uiState.value.selectedDateKey)})",
            authorName = author,
            meal = meal,
            entries = entries
        )
        return BundleCodec.encodeMealBundleUrl(bundle)
    }

    fun handleIncomingDeepLinkOrCode(rawInput: String) {
        BundleCodec.parseDeepLinkOrCode(rawInput).fold(
            onSuccess = { payload ->
                when (payload) {
                    is DeepLinkPayload.SquadInvite -> {
                        viewModelScope.launch {
                            // Read directly from DB to prevent cold-start self-invite race condition
                            val myId = repository.getSocialProfileOnce()?.userId
                            if (myId != null && payload.userId == myId) {
                                emitToast("Du kannst dich nicht selbst zu deinem Squad hinzufügen.")
                                return@launch
                            }
                            val added = repository.addSquadMember(
                                SquadMember(
                                    id = UUID.randomUUID().toString(),
                                    userId = payload.userId,
                                    name = payload.name,
                                    code = payload.code,
                                    isDemo = false,
                                    cheersCount = 0
                                )
                            )
                            selectTab(MainTab.SQUAD)
                            emitToast(
                                if (added) "${payload.name} zum Squad hinzugefügt!"
                                else "${payload.name} ist bereits in deinem Squad."
                            )
                        }
                    }
                    is DeepLinkPayload.MealShare -> {
                        pendingBundleFlow.value = payload.bundle
                        selectTab(MainTab.DIARY)
                    }
                }
            },
            onFailure = { err ->
                emitToast(err.message ?: "Link oder Code konnte nicht gelesen werden.")
            }
        )
    }

    fun dismissPendingBundle() {
        pendingBundleFlow.value = null
    }

    fun confirmImportPendingBundle() {
        val bundle = pendingBundleFlow.value ?: return
        pendingBundleFlow.value = null
        viewModelScope.launch {
            val today = DateUtil.todayKey()
            val newEntries = BundleCodec.importMealBundle(bundle, today)
            repository.upsertDiaryEntries(newEntries)
            selectDate(today)
            selectTab(MainTab.DIARY)
            emitToast("${newEntries.size} Einträge aus „${bundle.title}“ importiert")
        }
    }

    fun sendChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val apiKey = uiState.value.geminiApiKey
        if (apiKey.isNullOrBlank()) {
            emitToast("Bitte zuerst einen Gemini API-Key in den Einstellungen hinterlegen.")
            return
        }

        viewModelScope.launch {
            val userMsg = AIChatMessage(
                id = UUID.randomUUID().toString(),
                text = clean,
                sender = ChatSender.USER.id,
                timestamp = System.currentTimeMillis(),
                parsedItems = null
            )
            repository.upsertChatMessage(userMsg)
            isChatLoadingFlow.value = true

            geminiClient.parseFoodMessage(apiKey, clean).fold(
                onSuccess = { (reply, items) ->
                    val autoAdd = uiState.value.chatAutoAdd && items.isNotEmpty()
                    val finalItems = if (autoAdd) {
                        val targetDate = selectedDateKeyFlow.value
                        val meal = uiState.value.preferredMealForAdd
                        val autoEntries = items.mapIndexed { idx, item ->
                            DiaryEntry(
                                id = UUID.randomUUID().toString(),
                                dateKey = targetDate,
                                meal = meal.id,
                                productId = null,
                                name = item.name,
                                grams = item.grams,
                                kcal = item.kcal,
                                protein = item.protein,
                                carbs = item.carbs,
                                fat = item.fat,
                                fiber = item.fiber,
                                isQuickAdd = false,
                                isCustomEntry = true,
                                isDemo = false,
                                createdAt = System.currentTimeMillis() + idx
                            )
                        }
                        repository.upsertDiaryEntries(autoEntries)
                        items.map { it.copy(isImported = true) }
                    } else {
                        items
                    }

                    val aiMsg = AIChatMessage(
                        id = UUID.randomUUID().toString(),
                        text = if (autoAdd) "$reply\n(Automatisch ins Tagebuch übernommen)" else reply,
                        sender = ChatSender.AI.id,
                        timestamp = System.currentTimeMillis(),
                        parsedItems = finalItems.takeIf { it.isNotEmpty() }
                    )
                    repository.upsertChatMessage(aiMsg)
                },
                onFailure = { err ->
                    val errMsg = AIChatMessage(
                        id = UUID.randomUUID().toString(),
                        text = err.message ?: "Verbindung zum KI-Dienst fehlgeschlagen.",
                        sender = ChatSender.AI.id,
                        timestamp = System.currentTimeMillis(),
                        parsedItems = null
                    )
                    repository.upsertChatMessage(errMsg)
                }
            )
            isChatLoadingFlow.value = false
        }
    }

    fun importParsedChatItem(message: AIChatMessage, item: ParsedFoodItem, meal: MealType) {
        if (item.isImported) return
        viewModelScope.launch {
            val entry = DiaryEntry(
                id = UUID.randomUUID().toString(),
                dateKey = selectedDateKeyFlow.value,
                meal = meal.id,
                productId = null,
                name = item.name,
                grams = item.grams,
                kcal = item.kcal,
                protein = item.protein,
                carbs = item.carbs,
                fat = item.fat,
                fiber = item.fiber,
                isQuickAdd = false,
                isCustomEntry = true,
                isDemo = false,
                createdAt = System.currentTimeMillis()
            )
            repository.upsertDiaryEntry(entry)
            val updatedItems = message.parsedItems?.map {
                if (it.id == item.id) it.copy(isImported = true) else it
            }
            repository.upsertChatMessage(message.copy(parsedItems = updatedItems))
            emitUndoToast("${item.name} übernommen", entry.id)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            emitToast("Chat-Verlauf gelöscht")
        }
    }

    fun analyzeNutritionImage(imageBytes: ByteArray, mimeType: String = "image/jpeg") {
        val apiKey = uiState.value.geminiApiKey
        if (apiKey.isNullOrBlank()) {
            emitToast("Nährwert-OCR benötigt einen Gemini API-Key in den Einstellungen.")
            return
        }
        viewModelScope.launch {
            isOcrLoadingFlow.value = true
            geminiClient.analyzeNutritionLabel(apiKey, imageBytes, mimeType).fold(
                onSuccess = { result ->
                    pendingOcrFlow.value = result
                    emitToast("Nährwerte aus Etikett ausgelesen")
                },
                onFailure = { err ->
                    emitToast(err.message ?: "Etikett konnte nicht gelesen werden.")
                }
            )
            isOcrLoadingFlow.value = false
        }
    }

    fun clearPendingOcrResult() {
        pendingOcrFlow.value = null
    }

    fun searchOnlineFoods(query: String) {
        val clean = query.trim()
        if (clean.length < 2) {
            emitToast("Bitte mindestens 2 Zeichen für die Online-Suche eingeben.")
            return
        }
        viewModelScope.launch {
            isSearchingOnlineFlow.value = true
            offClient.search(clean).fold(
                onSuccess = { results ->
                    onlineResultsFlow.value = results
                    if (results.isEmpty()) emitToast("Keine Online-Treffer gefunden.")
                },
                onFailure = {
                    emitToast("Online-Suche fehlgeschlagen (Offline oder Zeitüberschreitung).")
                }
            )
            isSearchingOnlineFlow.value = false
        }
    }

    fun clearOnlineResults() {
        if (onlineResultsFlow.value.isNotEmpty()) {
            onlineResultsFlow.value = emptyList()
        }
    }

    suspend fun resolveBarcode(barcode: String): FoodProduct? {
        val clean = barcode.trim()
        if (clean.isEmpty()) return null
        val variants = buildList {
            add(clean)
            if (clean.length == 12 && clean.all { it.isDigit() }) add("0$clean")
            if (clean.length == 13 && clean.startsWith("0") && clean.all { it.isDigit() }) add(clean.substring(1))
        }
        for (candidate in variants) {
            val local = repository.findProductByBarcode(candidate)
            if (local != null) return local
        }
        val online = offClient.findByBarcode(clean).getOrNull()
        if (online != null) {
            repository.upsertProduct(online)
            return online
        }
        return null
    }

    fun openNewProductWithBarcode(barcode: String) {
        setPendingBarcode(barcode)
        selectTab(MainTab.ADD)
        selectAddSubTab(AddSubTab.CUSTOM)
    }

    fun clearPendingBarcode() {
        setPendingBarcode(null)
    }

    private fun setPendingBarcode(barcode: String?) {
        pendingBarcodeFlow.value = barcode
        savedStateHandle[KEY_PENDING_BARCODE] = barcode
    }

    fun createDemoWeek() {
        viewModelScope.launch {
            repository.createDemoWeek()
            selectDate(DateUtil.todayKey())
            emitToast("14-tägige Beispielwoche angelegt")
        }
    }

    fun deleteDemoData() {
        viewModelScope.launch {
            repository.deleteDemoData()
            emitToast("Testdaten gelöscht")
        }
    }

    fun resetSeedFoods() {
        viewModelScope.launch {
            repository.resetSeedFoods()
            emitToast("Standard-Lebensmittel zurückgesetzt")
        }
    }

    fun resetAllUserData() {
        viewModelScope.launch {
            repository.resetAllUserData()
            preferredMealOverrideFlow.value = null
            onlineResultsFlow.value = emptyList()
            pendingOcrFlow.value = null
            setPendingBarcode(null)
            selectDate(DateUtil.todayKey())
            selectTab(MainTab.DIARY)
            emitToast("Alle Daten & Schlüssel auf Werkseinstellungen zurückgesetzt")
        }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson).fold(
                onSuccess = { count ->
                    emitToast("Backup wiederhergestellt ($count Tagebucheinträge)")
                },
                onFailure = { err ->
                    emitToast(err.message ?: "Backup-Datei konnte nicht geladen werden.")
                }
            )
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(ToastEvent(message = message, undoEntryId = null))
    }

    private fun emitUndoToast(message: String, entryId: String) {
        lastUndoId.value = entryId
        lastDeletedEntry.value = null
        undoTimerJob?.cancel()
        undoTimerJob = viewModelScope.launch {
            _toastEvents.emit(
                ToastEvent(
                    message = message,
                    undoEntryId = entryId,
                    undoAction = ToastUndoAction.DELETE_ADDED
                )
            )
            delay(4200)
            if (lastUndoId.value == entryId) {
                lastUndoId.value = null
            }
        }
    }

    private fun emitRestoreUndoToast(message: String, entry: DiaryEntry) {
        lastDeletedEntry.value = entry
        lastUndoId.value = null
        undoTimerJob?.cancel()
        undoTimerJob = viewModelScope.launch {
            _toastEvents.emit(
                ToastEvent(
                    message = message,
                    undoEntryId = entry.id,
                    undoAction = ToastUndoAction.RESTORE_DELETED
                )
            )
            delay(4500)
            if (lastDeletedEntry.value?.id == entry.id) {
                lastDeletedEntry.value = null
            }
        }
    }

    companion object {
        private const val KEY_SELECTED_DATE = "state_selected_date"
        private const val KEY_ACTIVE_TAB = "state_active_tab"
        private const val KEY_ACTIVE_ADD_SUBTAB = "state_active_add_subtab"
        private const val KEY_PENDING_BARCODE = "state_pending_barcode"
    }
}
