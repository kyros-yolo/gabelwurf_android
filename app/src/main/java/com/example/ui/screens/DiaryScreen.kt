package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sports
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEntry
import com.example.domain.model.DiaryEntry
import com.example.domain.model.MealSummary
import com.example.domain.model.MealType
import com.example.domain.util.DateUtil
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.CalorieHeroCard
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.state.GabelwurfUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    state: GabelwurfUiState,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenFoodModal: (MealType) -> Unit,
    onOpenEditEntry: (DiaryEntry) -> Unit,
    onShareMeal: (MealType) -> Unit,
    onCopyMealFromYesterday: (MealType) -> Unit,
    onCopyMealToToday: (MealType) -> Unit,
    onOpenAddActivity: () -> Unit,
    onEditActivity: (ActivityEntry) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onCreateDemoWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val dayActivities = remember(state.activities, state.selectedDateKey) {
        state.activities.filter { it.dateKey == state.selectedDateKey }
    }
    val hasAnyContentForDay = state.dailySummary.mealSummaries.values.any { it.entries.isNotEmpty() } || dayActivities.isNotEmpty()
    val isToday = state.selectedDateKey == state.todayKey
    val reducedMotion = LocalReducedMotion.current
    val yesterdayKey = remember(state.selectedDateKey) { DateUtil.shiftKey(state.selectedDateKey, -1) }
    val yesterdayMealsWithEntries = remember(state.entries, yesterdayKey) {
        state.entries.filter { it.dateKey == yesterdayKey }.map { MealType.fromId(it.meal) }.toSet()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "date_selector") {
            DateSelectorBar(
                selectedDateKey = state.selectedDateKey,
                todayKey = state.todayKey,
                reducedMotion = reducedMotion,
                onPrevious = { onShiftDate(-1) },
                onNext = { onShiftDate(1) },
                onOpenPicker = { showDatePicker = true },
                onJumpToday = { onSelectDate(state.todayKey) }
            )
        }

        item(key = "hero") {
            CalorieHeroCard(
                summary = state.dailySummary,
                goals = state.goals,
                showMacroPercentages = state.preferences.showMacroPercentages,
                reducedMotion = reducedMotion
            )
        }

        if (!hasAnyContentForDay) {
            item(key = "empty_state") {
                EmptyDiaryCard(
                    hasAnyDataAnywhere = state.entries.isNotEmpty(),
                    suggestedMeal = state.detectedMealForNow,
                    onAddFood = {
                        onOpenFoodModal(DateUtil.resolveMealMode(state.preferences.defaultMealMode))
                    },
                    onCreateDemo = onCreateDemoWeek
                )
            }
        }

        MealType.entries.forEach { mealType ->
            val mealSummary = state.dailySummary.mealSummaries[mealType]
                ?: MealSummary(mealType, emptyList(), 0, 0.0, 0.0, 0.0, 0.0)
            val canCopyFromYesterday = mealSummary.entries.isEmpty() && mealType in yesterdayMealsWithEntries
            val canCopyToToday = mealSummary.entries.isNotEmpty() && !isToday
            item(key = "meal_${mealType.id}") {
                MealSectionCard(
                    summary = mealSummary,
                    isCurrentTimeMeal = isToday && state.detectedMealForNow == mealType,
                    compactMode = state.preferences.compactDiary,
                    reducedMotion = reducedMotion,
                    canCopyFromYesterday = canCopyFromYesterday,
                    canCopyToToday = canCopyToToday,
                    onAddClick = { onOpenFoodModal(mealType) },
                    onEntryClick = onOpenEditEntry,
                    onShareClick = { onShareMeal(mealType) },
                    onCopyFromYesterday = { onCopyMealFromYesterday(mealType) },
                    onCopyToToday = { onCopyMealToToday(mealType) }
                )
            }
        }

        item(key = "activities") {
            ActivitiesSectionCard(
                activities = dayActivities,
                burnedTotal = state.dailySummary.burnedKcal,
                includeActivityInRing = state.preferences.includeActivityInRing,
                reducedMotion = reducedMotion,
                onAddActivity = onOpenAddActivity,
                onEditActivity = onEditActivity,
                onDeleteActivity = onDeleteActivity
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.dateKeyToEpochMillis(state.selectedDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onSelectDate(DateUtil.epochMillisToDateKey(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("Auswählen") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateSelectorBar(
    selectedDateKey: String,
    todayKey: String,
    reducedMotion: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    onJumpToday: () -> Unit
) {
    val isToday = selectedDateKey == todayKey
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    GabelwurfCard(
        modifier = Modifier.pointerInput(selectedDateKey) {
            detectHorizontalDragGestures(
                onDragStart = { dragAccumulator = 0f },
                onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                onDragEnd = {
                    when {
                        dragAccumulator > swipeThresholdPx -> onPrevious()
                        dragAccumulator < -swipeThresholdPx -> onNext()
                    }
                    dragAccumulator = 0f
                },
                onDragCancel = { dragAccumulator = 0f }
            )
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("date_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Vorheriger Tag"
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPicker)
                    .padding(vertical = 12.dp)
                    .testTag("date_picker_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = "Datum wählen",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(8.dp))
                AnimatedContent(
                    targetState = selectedDateKey,
                    transitionSpec = {
                        if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                        else fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    label = "DateTextAnim"
                ) { dateKey ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = DateUtil.formatDisplayLabelDe(dateKey),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (dateKey != todayKey) {
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = DateUtil.formatShortDe(dateKey),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isToday) {
                    TextButton(onClick = onJumpToday) {
                        Text("Heute", maxLines = 1, softWrap = false)
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("date_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Nächster Tag"
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDiaryCard(
    hasAnyDataAnywhere: Boolean,
    suggestedMeal: MealType,
    onAddFood: () -> Unit,
    onCreateDemo: () -> Unit
) {
    GabelwurfCard {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Restaurant,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = "Noch keine Einträge für diesen Tag",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Tippe auf + bei einer Mahlzeit oder starte direkt mit ${suggestedMeal.labelDe}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Tactile3DButton(
                    onClick = onAddFood,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("empty_add_food_button")
                ) {
                    Text(
                        "${suggestedMeal.labelDe} loggen",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!hasAnyDataAnywhere) {
                    Tactile3DButton(
                        onClick = onCreateDemo,
                        style = Tactile3DButtonStyle.SECONDARY_DARK,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("empty_demo_button")
                    ) {
                        Text(
                            "Beispielwoche",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealSectionCard(
    summary: MealSummary,
    isCurrentTimeMeal: Boolean,
    compactMode: Boolean,
    reducedMotion: Boolean,
    canCopyFromYesterday: Boolean,
    canCopyToToday: Boolean,
    onAddClick: () -> Unit,
    onEntryClick: (DiaryEntry) -> Unit,
    onShareClick: () -> Unit,
    onCopyFromYesterday: () -> Unit,
    onCopyToToday: () -> Unit
) {
    val animatedKcal by animateIntAsState(
        targetValue = summary.kcal,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "MealKcal_${summary.mealType.id}"
    )

    GabelwurfCard(
        modifier = if (reducedMotion) Modifier else Modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = summary.mealType.labelDe,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isCurrentTimeMeal) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Jetzt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (summary.entries.isEmpty()) "Noch keine Einträge"
                        else "${GermanNumberUtil.formatInt(animatedKcal)} kcal · P ${GermanNumberUtil.formatOneDecimal(summary.protein)} g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canCopyFromYesterday) {
                        TextButton(
                            onClick = onCopyFromYesterday,
                            modifier = Modifier.testTag("copy_yesterday_${summary.mealType.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("Wie gestern", maxLines = 1, softWrap = false)
                        }
                    } else if (canCopyToToday) {
                        IconButton(
                            onClick = onCopyToToday,
                            modifier = Modifier.testTag("copy_today_${summary.mealType.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "${summary.mealType.labelDe} nach heute kopieren",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (summary.entries.isNotEmpty()) {
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("share_meal_${summary.mealType.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "${summary.mealType.labelDe} teilen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("add_meal_${summary.mealType.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Zu ${summary.mealType.labelDe} hinzufügen",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            if (summary.entries.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                summary.entries.forEach { entry ->
                    IosHairlineDivider()
                    DiaryEntryRow(
                        entry = entry,
                        compactMode = compactMode,
                        onClick = { onEntryClick(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiaryEntryRow(
    entry: DiaryEntry,
    compactMode: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (compactMode) 10.dp else 11.dp)
            .testTag("diary_entry_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compactMode) {
                val subtitle = buildString {
                    if (!entry.isQuickAdd) append("${entry.grams} g · ")
                    append("P ${GermanNumberUtil.formatOneDecimal(entry.protein)}g")
                    append(" · KH ${GermanNumberUtil.formatOneDecimal(entry.carbs)}g")
                    append(" · F ${GermanNumberUtil.formatOneDecimal(entry.fat)}g")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${GermanNumberUtil.formatInt(entry.kcal)} kcal",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (compactMode && !entry.isQuickAdd) {
                Text(
                    text = "${entry.grams} g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActivitiesSectionCard(
    activities: List<ActivityEntry>,
    burnedTotal: Int,
    includeActivityInRing: Boolean,
    reducedMotion: Boolean,
    onAddActivity: () -> Unit,
    onEditActivity: (ActivityEntry) -> Unit,
    onDeleteActivity: (String) -> Unit
) {
    GabelwurfCard(
        modifier = if (reducedMotion) Modifier else Modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
        )
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Aktivitäten", style = MaterialTheme.typography.titleMedium)
                    val subtitle = if (activities.isEmpty()) {
                        "Heute noch keine Aktivität"
                    } else {
                        val ringNote = if (includeActivityInRing) "im Ring angerechnet" else "nur Info"
                        "${GermanNumberUtil.formatInt(burnedTotal)} kcal aktiv · $ringNote"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onAddActivity,
                    modifier = Modifier.testTag("add_activity_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Aktivität hinzufügen",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (activities.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                activities.forEach { act ->
                    IosHairlineDivider()
                    val cat = ActivityCategory.fromId(act.category)
                    val icon = when (cat) {
                        ActivityCategory.KRAFTTRAINING -> Icons.Filled.FitnessCenter
                        ActivityCategory.LAUFEN -> Icons.Filled.DirectionsRun
                        ActivityCategory.RADFAHREN -> Icons.Filled.DirectionsBike
                        ActivityCategory.SCHWIMMEN -> Icons.Filled.Pool
                        ActivityCategory.YOGA -> Icons.Filled.SelfImprovement
                        ActivityCategory.ANDERS -> Icons.Filled.Sports
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditActivity(act) }
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                            .testTag("activity_row_${act.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = cat.labelDe,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = act.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cat.labelDe} · ${act.durationMin} Min. · ${act.kcalBurned} kcal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteActivity(act.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Aktivität löschen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
