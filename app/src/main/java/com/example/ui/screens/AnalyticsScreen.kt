package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DayCaloriePoint
import com.example.domain.model.TrendDirection
import com.example.domain.util.DateUtil
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.state.GabelwurfUiState
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.AquaGradients
import com.example.ui.theme.AquaMint
import kotlin.math.abs
import kotlin.math.max

@Composable
fun AnalyticsScreen(
    state: GabelwurfUiState,
    onOpenAddMeasurement: () -> Unit,
    onEditMeasurement: (BodyMeasurement) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onOpenEditGoals: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onCreateDemoWeek: () -> Unit,
    onDeleteDemoData: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val analytics = state.sevenDayAnalytics
    val tdee = state.adaptiveTdee
    val reducedMotion = LocalReducedMotion.current
    var showAllMeasurements by remember { mutableStateOf(false) }

    val hasDemoData = remember(state.entries, state.bodyMeasurements, state.activities) {
        state.entries.any { it.isDemo } || state.bodyMeasurements.any { it.isDemo } || state.activities.any { it.isDemo }
    }
    val hasRealData = remember(state.entries, state.bodyMeasurements, state.activities) {
        state.entries.any { !it.isDemo } || state.bodyMeasurements.any { !it.isDemo } || state.activities.any { !it.isDemo }
    }
    val displayedMeasurements = remember(state.bodyMeasurements, showAllMeasurements) {
        if (showAllMeasurements) state.bodyMeasurements else state.bodyMeasurements.take(10)
    }

    val avgKcalText = remember(analytics.avgKcal) { "${GermanNumberUtil.formatInt(analytics.avgKcal)} kcal" }
    val avgProteinText = remember(analytics.avgProtein) { "${GermanNumberUtil.formatOneDecimal(analytics.avgProtein)} g" }
    val balanceText = remember(analytics.adherenceRatePercent) { "${analytics.adherenceRatePercent}%" }
    val actMinText = remember(analytics.totalActivityMinutes) { "${analytics.totalActivityMinutes} Min." }
    val tdeeText = remember(tdee.adaptiveTdee) { "${GermanNumberUtil.formatInt(tdee.adaptiveTdee)} kcal" }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "7day_grid", contentType = "analytics_grid") {
            Column {
                IosSectionHeader("7-Tage-Überblick")
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Ø Energie / Tag",
                                value = avgKcalText,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Ø Protein / Tag",
                                value = avgProteinText,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Energie-Balance",
                                value = balanceText,
                                subtitle = "${analytics.activeDaysCount} erfasste Tage",
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Bewegung (7 Tage)",
                                value = actMinText,
                                subtitle = "Streak: ${analytics.streakDays} Tage",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (analytics.dailyCaloriePoints.isNotEmpty()) {
            item(key = "7day_chart", contentType = "analytics_chart") {
                Column {
                    IosSectionHeader("Kalorienverlauf (7 Tage)")
                    GabelwurfCard {
                        SevenDayCalorieBarChart(
                            points = analytics.dailyCaloriePoints,
                            targetKcal = state.goals.kcalTarget,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        item(key = "adaptive_tdee", contentType = "analytics_tdee") {
            Column {
                IosSectionHeader("Energiebedarf & Verlauf")
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Geschätzter täglicher Energiebedarf aus Grundumsatz, Aktivität & Körperdaten",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val trendIcon = when (tdee.trend) {
                                TrendDirection.STEIGEND -> Icons.AutoMirrored.Filled.TrendingUp
                                TrendDirection.FALLEND -> Icons.AutoMirrored.Filled.TrendingDown
                                else -> Icons.AutoMirrored.Filled.TrendingFlat
                            }
                            val trendTint = when (tdee.trend) {
                                TrendDirection.STABIL -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.secondary
                            }
                            Icon(
                                imageVector = trendIcon,
                                contentDescription = tdee.trend.labelDe,
                                tint = trendTint,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "Energiebedarf (TDEE)",
                                value = tdeeText,
                                subtitle = if (tdee.hasEnoughData) "14-Tage-Kalibrierung" else "Basis-Schätzung",
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Körperverlauf (14 T.)",
                                value = if (tdee.latestWeightKg == null) "–"
                                else "${if (tdee.weightChangeKg > 0) "+" else ""}${GermanNumberUtil.formatOneDecimal(tdee.weightChangeKg)} kg",
                                subtitle = tdee.latestWeightKg?.let { "Aktuell ${GermanNumberUtil.formatOneDecimal(it)} kg" } ?: "Optional",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val targetWeight = state.goals.targetWeightKg
                        if (targetWeight != null) {
                            val latest = tdee.latestWeightKg
                            val diffText = if (latest != null) {
                                val diff = latest - targetWeight
                                if (abs(diff) < 0.1) "Richtgewicht erreicht"
                                else "Abstand: ${if (diff > 0) "+" else ""}${GermanNumberUtil.formatOneDecimal(diff)} kg"
                            } else {
                                "Noch keine Messung vorhanden"
                            }
                            MetricTile(
                                label = "Richtgewicht",
                                value = "${GermanNumberUtil.formatOneDecimal(targetWeight)} kg",
                                subtitle = diffText,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val chartPoints = remember(state.bodyMeasurements) {
                            state.bodyMeasurements
                                .sortedWith(compareBy({ it.dateKey }, { it.createdAt }))
                                .takeLast(14)
                        }
                        if (chartPoints.size >= 2) {
                            WeightSparkline(
                                measurements = chartPoints,
                                targetWeightKg = targetWeight,
                                reducedMotion = reducedMotion
                            )
                        }
                    }
                }
            }
        }

        item(key = "actions", contentType = "analytics_actions") {
            Column {
                IosSectionHeader("Schnellzugriff")
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Tactile3DButton(
                                onClick = onOpenAddMeasurement,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("analytics_add_weight_button")
                            ) {
                                Icon(Icons.Filled.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Körperdaten", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Tactile3DButton(
                                onClick = onOpenEditGoals,
                                style = Tactile3DButtonStyle.SECONDARY_DARK,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("analytics_edit_goals_button")
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Richtwerte", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Tactile3DButton(
                            onClick = onOpenQuickAdd,
                            style = Tactile3DButtonStyle.SECONDARY_DARK,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("analytics_quick_add_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Schnell-Log öffnen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (hasDemoData) {
                            TextButton(
                                onClick = onDeleteDemoData,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("analytics_delete_demo_button")
                            ) {
                                Text(
                                    "Testdaten entfernen",
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1
                                )
                            }
                        } else if (!hasRealData) {
                            TextButton(
                                onClick = onCreateDemoWeek,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("analytics_create_demo_button")
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Beispielwoche zum Testen laden", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (displayedMeasurements.isNotEmpty()) {
            item(key = "measurements_list", contentType = "analytics_measurements") {
                Column {
                    IosSectionHeader("Erfasste Körperdaten (${state.bodyMeasurements.size})")
                    GabelwurfCard {
                        Column {
                            displayedMeasurements.forEachIndexed { idx, m ->
                                if (idx > 0) IosHairlineDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onEditMeasurement(m) }
                                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                        .testTag("measurement_row_${m.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${GermanNumberUtil.formatOneDecimal(m.weightKg)} kg",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = buildString {
                                                append(DateUtil.formatDisplayLabelDe(m.dateKey))
                                                if (!m.note.isNullOrBlank()) append(" · ${m.note}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteMeasurement(m.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Messung löschen",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (state.bodyMeasurements.size > 10) {
                                IosHairlineDivider()
                                TextButton(
                                    onClick = { showAllMeasurements = !showAllMeasurements },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (showAllMeasurements) "Weniger anzeigen"
                                        else "Alle anzeigen (${state.bodyMeasurements.size})"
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

@Composable
private fun SevenDayCalorieBarChart(
    points: List<DayCaloriePoint>,
    targetKcal: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val inactiveBarColor = MaterialTheme.colorScheme.surfaceVariant
    val guidelineColor = MaterialTheme.colorScheme.outline
    val maxVal = max(targetKcal.toFloat(), (points.maxOfOrNull { it.kcal } ?: 0).toFloat()).coerceAtLeast(500f) * 1.12f

    val progress = remember(points) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(points, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        }
    }

    val dashedEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }
    val targetLabel = remember(targetKcal) { "Richtwert: ${GermanNumberUtil.formatInt(targetKcal)} kcal" }
    val todayLabel = remember(points) {
        points.lastOrNull()?.let { "Heute: ${GermanNumberUtil.formatInt(it.kcal)} kcal" }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = targetLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            todayLabel?.let { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = barColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .drawWithCache {
                    val slotWidth = size.width / points.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())
                    val chartBottom = size.height - 4.dp.toPx()
                    val chartHeight = chartBottom - 6.dp.toPx()
                    val targetY = chartBottom - (targetKcal / maxVal).coerceIn(0f, 1f) * chartHeight
                    val strokePx = 1.5.dp.toPx()
                    val minBarPx = 4.dp.toPx()
                    val zeroBarPx = 2.dp.toPx()
                    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    val halfBar = barWidth / 2f

                    onDrawBehind {
                        drawLine(
                            color = guidelineColor,
                            start = Offset(0f, targetY),
                            end = Offset(size.width, targetY),
                            strokeWidth = strokePx,
                            pathEffect = dashedEffect
                        )

                        val animVal = progress.value
                        points.forEachIndexed { idx, pt ->
                            val centerX = idx * slotWidth + slotWidth / 2f
                            val ratio = (pt.kcal / maxVal).coerceIn(0f, 1f) * animVal
                            val barHeight = if (pt.kcal > 0) (ratio * chartHeight).coerceAtLeast(minBarPx) else zeroBarPx
                            val topY = chartBottom - barHeight
                            if (pt.kcal == 0) {
                                drawRoundRect(
                                    color = inactiveBarColor,
                                    topLeft = Offset(centerX - halfBar, topY),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = radius
                                )
                            } else {
                                drawRoundRect(
                                    brush = if (pt.isToday) AquaGradients.VerticalAccent else AquaGradients.VerticalAccentSoft,
                                    topLeft = Offset(centerX - halfBar, topY),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.labelShort,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pt.isToday) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WeightSparkline(
    measurements: List<BodyMeasurement>,
    targetWeightKg: Double?,
    reducedMotion: Boolean
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val targetLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)

    val dashedEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) }
    val stats = remember(measurements, targetWeightKg) {
        var minW = measurements.first().weightKg
        var maxW = measurements.first().weightKg
        for (m in measurements) {
            if (m.weightKg < minW) minW = m.weightKg
            if (m.weightKg > maxW) maxW = m.weightKg
        }
        val minWithTarget = if (targetWeightKg != null) minOf(minW, targetWeightKg) else minW
        val maxWithTarget = if (targetWeightKg != null) maxOf(maxW, targetWeightKg) else maxW
        val spanVal = (maxWithTarget - minWithTarget).takeIf { it > 0.1 } ?: 1.0
        val start = measurements.first().dateKey
        val end = measurements.last().dateKey
        Triple(
            minWithTarget to spanVal,
            start to end,
            "Min ${GermanNumberUtil.formatOneDecimal(minW)} kg" to "Max ${GermanNumberUtil.formatOneDecimal(maxW)} kg"
        )
    }
    val minVal = stats.first.first
    val span = stats.first.second
    val startKey = stats.second.first
    val endKey = stats.second.second
    val totalDays = remember(startKey, endKey) { DateUtil.daysBetween(startKey, endKey).coerceAtLeast(0) }
    val startShort = remember(startKey) { DateUtil.formatShortDe(startKey) }
    val endShort = remember(endKey) { DateUtil.formatShortDe(endKey) }

    val reveal = remember(measurements) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(measurements, reducedMotion) {
        if (reducedMotion) {
            reveal.snapTo(1f)
        } else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stats.third.first,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stats.third.second,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(vertical = 4.dp)
                .drawWithCache {
                    val verticalPad = 12f
                    val usableHeight = (size.height - verticalPad * 2).coerceAtLeast(1f)
                    val coords = measurements.mapIndexed { index, m ->
                        val x = if (totalDays > 0) {
                            val d = DateUtil.daysBetween(startKey, m.dateKey).coerceIn(0, totalDays)
                            (d.toFloat() / totalDays.toFloat()) * size.width
                        } else {
                            if (measurements.size > 1) {
                                index.toFloat() / (measurements.size - 1).toFloat() * size.width
                            } else size.width / 2f
                        }
                        val normalizedY = ((m.weightKg - minVal) / span).toFloat()
                        val y = size.height - (normalizedY * usableHeight) - verticalPad
                        Offset(x, y)
                    }
                    val targetY = targetWeightKg?.let { t ->
                        val normalizedY = ((t - minVal) / span).toFloat()
                        size.height - (normalizedY * usableHeight) - verticalPad
                    }
                    val smoothPath = Path().apply {
                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                moveTo(pt.x, pt.y)
                            } else {
                                val prev = coords[idx - 1]
                                val midX = (prev.x + pt.x) / 2f
                                cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                            }
                        }
                    }
                    val measure = PathMeasure().apply { setPath(smoothPath, false) }
                    val drawnPath = Path()
                    val fillPath = if (coords.size >= 2) {
                        Path().apply {
                            addPath(smoothPath)
                            lineTo(coords.last().x, size.height)
                            lineTo(coords.first().x, size.height)
                            close()
                        }
                    } else null
                    val lineBrush = Brush.horizontalGradient(
                        colors = listOf(AquaCyan, AquaMint),
                        startX = 0f,
                        endX = size.width
                    )
                    val fillBrush = Brush.verticalGradient(
                        colors = listOf(
                            AquaCyan.copy(alpha = 0.24f),
                            AquaMint.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )

                    onDrawBehind {
                        if (targetY != null) {
                            drawLine(
                                color = targetLineColor,
                                start = Offset(0f, targetY),
                                end = Offset(size.width, targetY),
                                strokeWidth = 2.5f,
                                pathEffect = dashedEffect
                            )
                        }

                        val progress = reveal.value
                        drawnPath.reset()
                        measure.getSegment(0f, measure.length * progress, drawnPath, true)

                        if (fillPath != null && progress > 0.15f) {
                            drawPath(
                                path = fillPath,
                                brush = fillBrush,
                                alpha = progress
                            )
                        }

                        drawPath(
                            path = drawnPath,
                            brush = lineBrush,
                            style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                        )

                        val visibleDots = (coords.size * progress).toInt().coerceAtLeast(1)
                        for (i in 0 until visibleDots) {
                            val pt = coords[i]
                            val dotColor = if (i == coords.lastIndex) AquaMint else lineColor
                            drawCircle(color = dotColor, radius = 6.5f, center = pt)
                            drawCircle(color = Color.White, radius = 2.6f, center = pt)
                        }
                    }
                }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = startShort,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (targetWeightKg != null) {
                Text(
                    text = "Ziel ${GermanNumberUtil.formatOneDecimal(targetWeightKg)} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = endShort,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
