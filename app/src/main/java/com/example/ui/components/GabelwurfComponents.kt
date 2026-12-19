package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.DailyGoals
import com.example.domain.model.DailySummary
import com.example.domain.util.GermanNumberUtil
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.AquaGradients
import com.example.ui.theme.CalorieGood
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.Tactile3DPalette
import kotlin.math.abs

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Clears input focus when scrolling starts without subscribing the enclosing screen
 * to `listState.isScrollInProgress` recompositions.
 */
@Composable
fun ClearFocusOnScrollEffect(listState: LazyListState) {
    val focusManager = LocalFocusManager.current
    val view = LocalView.current
    LaunchedEffect(listState, focusManager, view) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling && view.findFocus() != null) {
                    focusManager.clearFocus()
                }
            }
    }
}

enum class Tactile3DButtonStyle {
    PRIMARY_DARK,
    SECONDARY_DARK,
    DESTRUCTIVE_DARK
}

@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: Tactile3DButtonStyle = Tactile3DButtonStyle.PRIMARY_DARK,
    cornerRadius: Dp = 15.dp,
    lipDepth: Dp = 4.dp,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    content: @Composable RowScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val lipPressPx = with(LocalDensity.current) { (lipDepth - 0.5.dp).coerceAtLeast(0.dp).toPx() }

    val faceBrush: Brush = remember(enabled, style) {
        when {
            !enabled -> SolidColor(Tactile3DPalette.DisabledFace)
            style == Tactile3DButtonStyle.PRIMARY_DARK -> Tactile3DPalette.PrimaryFaceBrush
            style == Tactile3DButtonStyle.SECONDARY_DARK -> Tactile3DPalette.SecondaryFaceBrush
            else -> SolidColor(Tactile3DPalette.DestructiveFace)
        }
    }
    val lipColor = when {
        !enabled -> Tactile3DPalette.DisabledLip
        style == Tactile3DButtonStyle.PRIMARY_DARK -> Tactile3DPalette.PrimaryLip
        style == Tactile3DButtonStyle.SECONDARY_DARK -> Tactile3DPalette.SecondaryLip
        else -> Tactile3DPalette.DestructiveLip
    }
    val topRimColor = when {
        !enabled -> Tactile3DPalette.DisabledRim
        style == Tactile3DButtonStyle.PRIMARY_DARK -> Tactile3DPalette.PrimaryRim
        style == Tactile3DButtonStyle.SECONDARY_DARK -> Tactile3DPalette.SecondaryRim
        else -> Tactile3DPalette.DestructiveRim
    }
    val contentColor = when {
        !enabled -> Tactile3DPalette.DisabledContent
        style == Tactile3DButtonStyle.PRIMARY_DARK -> Tactile3DPalette.PrimaryContent
        style == Tactile3DButtonStyle.SECONDARY_DARK -> Tactile3DPalette.SecondaryContent
        else -> Tactile3DPalette.DestructiveContent
    }

    val effectivePress = enabled && isPressed
    val pressProgress: State<Float> = animateFloatAsState(
        targetValue = if (effectivePress) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 950f
        ),
        label = "TactilePress"
    )

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val rimColor = remember(topRimColor) { topRimColor.copy(alpha = 0.7f) }

    // GPU-only graphicsLayer translation & scale: zero layout passes and zero recomposition per frame.
    // propagateMinConstraints lets fillMaxWidth()/weight(1f) expand the button while unconstrained
    // Row children (e.g., "Sichern" or "Cheer") wrap tightly to their label instead of crushing siblings.
    Box(
        modifier = modifier
            .graphicsLayer {
                if (!reducedMotion) {
                    val s = 1f - (pressProgress.value * 0.015f)
                    scaleX = s
                    scaleY = s
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipDepth)
                .background(lipColor, shape)
        )

        Box(
            modifier = Modifier
                .padding(bottom = lipDepth)
                .graphicsLayer {
                    translationY = pressProgress.value * lipPressPx
                }
                .heightIn(min = minHeight)
                .background(faceBrush, shape)
                .border(width = 1.dp, color = rimColor, shape = shape)
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(
                    value = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun GabelwurfTopHeader(
    title: String,
    subtitle: String? = null,
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = AquaCyan.copy(alpha = 0.28f),
                    shape = CircleShape
                )
                .testTag("streak_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Aktueller Streak",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (streakDays == 1) "1 Tag" else "$streakDays Tage",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun IosSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
    )
}

@Composable
fun IosHairlineDivider(
    insetStart: Boolean = true,
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.padding(start = if (insetStart) 16.dp else 0.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    )
}

@Composable
fun GabelwurfCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shape)
    ) {
        content()
    }
}

@Composable
fun CalorieHeroCard(
    summary: DailySummary,
    goals: DailyGoals,
    showMacroPercentages: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val ringBrush = when {
        summary.isOverTarget -> AquaGradients.OverRingSweep
        summary.goalProgressRatio >= 0.90f -> AquaGradients.GoodRingSweep
        else -> AquaGradients.RingSweep
    }
    val glowBrush = AquaGradients.RingGlow

    val motionSpecFloat = remember(reducedMotion) {
        if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.78f, stiffness = 280f)
    }

    // Ring sweep state is read ONLY in Canvas draw phase -> zero CalorieHeroCard recomposition per frame!
    val sweepState: State<Float> = animateFloatAsState(
        targetValue = (summary.goalProgressRatio.coerceIn(0f, 1.0f) * 360f),
        animationSpec = motionSpecFloat,
        label = "CalorieRingSweep"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val remainingAbs = abs(summary.remainingKcal)

    GabelwurfCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(118.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(114.dp)
                            .drawWithCache {
                                val strokePx = 11.dp.toPx()
                                val glowStrokePx = 17.dp.toPx()
                                val diameter = size.minDimension - strokePx
                                val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                                val arcSize = Size(diameter, diameter)
                                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                                val glowStroke = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
                                onDrawBehind {
                                    val sweep = sweepState.value
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = stroke
                                    )
                                    if (sweep > 1f) {
                                        drawArc(
                                            brush = glowBrush,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = glowStroke
                                        )
                                    }
                                    drawArc(
                                        brush = ringBrush,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = stroke
                                    )
                                }
                            }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedKcalText(
                            targetValue = remainingAbs,
                            prefix = if (summary.isOverTarget) "+" else "",
                            reducedMotion = reducedMotion,
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (summary.isOverTarget) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (summary.isOverTarget) "über Richtwert" else "kcal offen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroStatRowAnimated("Aufgenommen", summary.totalKcal, reducedMotion)
                    IosHairlineDivider(insetStart = false)
                    HeroStatRow(
                        if (summary.includesActivityInRing && summary.burnedKcal > 0) "Effektives Ziel" else "Richtwert",
                        "${GermanNumberUtil.formatInt(summary.effectiveKcalTarget)} kcal"
                    )
                    if (summary.burnedKcal > 0) {
                        IosHairlineDivider(insetStart = false)
                        HeroStatRow(
                            label = if (summary.includesActivityInRing) "Aktivität (+)" else "Aktivität (info)",
                            value = "${GermanNumberUtil.formatInt(summary.burnedKcal)} kcal",
                            valueColor = CalorieGood
                        )
                    }
                }
            }

            IosHairlineDivider(insetStart = false)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MacroProgressBar(
                    label = "Protein",
                    grams = summary.totalProtein,
                    targetGrams = goals.proteinTarget.toDouble(),
                    percentLabel = if (showMacroPercentages && summary.proteinPercent > 0) "${summary.proteinPercent} %" else null,
                    color = MacroProtein,
                    brush = AquaGradients.ProteinBar,
                    reducedMotion = reducedMotion
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroMiniStat(
                        label = "Kohlenh.",
                        grams = summary.totalCarbs,
                        targetGrams = goals.carbTarget.toDouble(),
                        percentLabel = if (showMacroPercentages && summary.carbsPercent > 0) "${summary.carbsPercent}%" else null,
                        color = MacroCarbs,
                        brush = AquaGradients.CarbsBar,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                    MacroMiniStat(
                        label = "Fett",
                        grams = summary.totalFat,
                        targetGrams = goals.fatTarget.toDouble(),
                        percentLabel = if (showMacroPercentages && summary.fatPercent > 0) "${summary.fatPercent}%" else null,
                        color = MacroFat,
                        brush = AquaGradients.FatBar,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                    MacroMiniStat(
                        label = "Ballastst.",
                        grams = summary.totalFiber,
                        targetGrams = goals.fiberTarget.toDouble(),
                        percentLabel = null,
                        color = MacroFiber,
                        brush = AquaGradients.FiberBar,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedKcalText(
    targetValue: Int,
    prefix: String = "",
    suffix: String = "",
    reducedMotion: Boolean,
    style: androidx.compose.ui.text.TextStyle,
    color: Color
) {
    val animated by animateIntAsState(
        targetValue = targetValue,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "HeroKcalLeaf"
    )
    Text(
        text = "$prefix${GermanNumberUtil.formatInt(animated)}$suffix",
        style = style,
        color = color,
        maxLines = 1
    )
}

@Composable
private fun HeroStatRowAnimated(
    label: String,
    kcal: Int,
    reducedMotion: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        )
        AnimatedKcalText(
            targetValue = kcal,
            suffix = " kcal",
            reducedMotion = reducedMotion,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun HeroStatRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MacroProgressBar(
    label: String,
    grams: Double,
    targetGrams: Double,
    percentLabel: String?,
    color: Color,
    brush: Brush,
    reducedMotion: Boolean
) {
    val rawProgress = if (targetGrams > 0) (grams / targetGrams).toFloat().coerceIn(0f, 1f) else 0f
    // Read strictly in drawBehind -> zero layout passes & zero recomposition per frame!
    val progressState: State<Float> = animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "MacroProgress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gramsText = remember(grams, targetGrams) {
        "${GermanNumberUtil.formatOneDecimal(grams)} / ${GermanNumberUtil.formatOneDecimal(targetGrams)} g"
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(color, CircleShape)
                )
                Text(text = label, style = MaterialTheme.typography.labelLarge)
                if (percentLabel != null) {
                    Text(
                        text = percentLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = gramsText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = trackColor, cornerRadius = radius)
                    val w = (size.width * progressState.value).coerceAtLeast(0f)
                    if (w > 0f) {
                        drawRoundRect(brush = brush, size = Size(w, size.height), cornerRadius = radius)
                    }
                }
        )
    }
}

@Composable
private fun MacroMiniStat(
    label: String,
    grams: Double,
    targetGrams: Double,
    percentLabel: String?,
    color: Color,
    brush: Brush,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val rawProgress = if (targetGrams > 0) (grams / targetGrams).toFloat().coerceIn(0f, 1f) else 0f
    val progressState: State<Float> = animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "MiniMacroProgress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val valueText = remember(grams, percentLabel) {
        if (percentLabel != null) "${GermanNumberUtil.formatOneDecimal(grams)} g · $percentLabel"
        else "${GermanNumberUtil.formatOneDecimal(grams)} g"
    }
    val targetText = remember(targetGrams) {
        if (targetGrams > 0) "Ziel ${GermanNumberUtil.formatOneDecimal(targetGrams)} g" else null
    }

    Column(
        modifier = modifier
            .background(bgColor, MaterialTheme.shapes.small)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = trackColor, cornerRadius = radius)
                    val w = (size.width * progressState.value).coerceAtLeast(0f)
                    if (w > 0f) {
                        drawRoundRect(brush = brush, size = Size(w, size.height), cornerRadius = radius)
                    }
                }
        )
        if (targetText != null) {
            Text(
                text = targetText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
