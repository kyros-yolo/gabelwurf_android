package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.DailyGoals
import com.example.domain.model.DailySummary
import com.example.domain.util.GermanNumberUtil
import com.example.ui.theme.CalorieGood
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.Tactile3DPalette
import kotlin.math.abs

val LocalReducedMotion = staticCompositionLocalOf { false }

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

    val faceColor = when {
        !enabled -> Tactile3DPalette.DisabledFace
        style == Tactile3DButtonStyle.PRIMARY_DARK -> Tactile3DPalette.PrimaryFace
        style == Tactile3DButtonStyle.SECONDARY_DARK -> Tactile3DPalette.SecondaryFace
        else -> Tactile3DPalette.DestructiveFace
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
    val pressOffset by animateDpAsState(
        targetValue = if (effectivePress) (lipDepth - 0.5.dp).coerceAtLeast(0.dp) else 0.dp,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 950f
        ),
        label = "TactilePressOffset"
    )
    val scale by animateFloatAsState(
        targetValue = if (effectivePress && !reducedMotion) 0.985f else 1f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 850f
        ),
        label = "TactileScale"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = minHeight + lipDepth)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = lipDepth)
                .clip(shape)
                .background(lipColor)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipDepth)
                .offset(y = pressOffset)
                .heightIn(min = minHeight)
                .clip(shape)
                .background(faceColor)
                .border(width = 1.dp, color = topRimColor.copy(alpha = 0.7f), shape = shape)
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
    val reducedMotion = LocalReducedMotion.current
    val animatedStreak by animateIntAsState(
        targetValue = streakDays,
        animationSpec = if (reducedMotion) snap() else spring(stiffness = 400f),
        label = "StreakCount"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = title,
                transitionSpec = {
                    if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "HeaderTitle"
            ) { targetTitle ->
                Text(
                    text = targetTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
            modifier = Modifier.testTag("streak_badge")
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
                    text = if (animatedStreak == 1) "1 Tag" else "$animatedStreak Tage",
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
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
    val ringColor = when {
        summary.isOverTarget -> MaterialTheme.colorScheme.secondary
        summary.goalProgressRatio >= 0.90f -> CalorieGood
        else -> MaterialTheme.colorScheme.primary
    }

    val motionSpecFloat = if (reducedMotion) snap<Float>() else spring(
        dampingRatio = 0.72f,
        stiffness = 260f
    )
    val motionSpecInt = if (reducedMotion) snap<Int>() else spring(
        dampingRatio = 0.80f,
        stiffness = 320f
    )

    val animatedSweep by animateFloatAsState(
        targetValue = (summary.goalProgressRatio.coerceIn(0f, 1.0f) * 360f),
        animationSpec = motionSpecFloat,
        label = "CalorieRingSweep"
    )
    val animatedCenterKcal by animateIntAsState(
        targetValue = abs(summary.remainingKcal),
        animationSpec = motionSpecInt,
        label = "HeroRemainingKcal"
    )
    val animatedTotalKcal by animateIntAsState(
        targetValue = summary.totalKcal,
        animationSpec = motionSpecInt,
        label = "HeroTotalKcal"
    )
    val animatedBurnedKcal by animateIntAsState(
        targetValue = summary.burnedKcal,
        animationSpec = motionSpecInt,
        label = "HeroBurnedKcal"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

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
                    Canvas(modifier = Modifier.size(114.dp)) {
                        val strokePx = 11.dp.toPx()
                        val diameter = size.minDimension - strokePx
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (summary.isOverTarget) {
                                "+${GermanNumberUtil.formatInt(animatedCenterKcal)}"
                            } else {
                                GermanNumberUtil.formatInt(animatedCenterKcal)
                            },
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
                    HeroStatRow("Aufgenommen", "${GermanNumberUtil.formatInt(animatedTotalKcal)} kcal")
                    IosHairlineDivider(insetStart = false)
                    HeroStatRow(
                        if (summary.includesActivityInRing && summary.burnedKcal > 0) "Effektives Ziel" else "Richtwert",
                        "${GermanNumberUtil.formatInt(summary.effectiveKcalTarget)} kcal"
                    )
                    if (summary.burnedKcal > 0) {
                        IosHairlineDivider(insetStart = false)
                        HeroStatRow(
                            label = if (summary.includesActivityInRing) "Aktivität (+)" else "Aktivität (info)",
                            value = "${GermanNumberUtil.formatInt(animatedBurnedKcal)} kcal",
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
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                    MacroMiniStat(
                        label = "Fett",
                        grams = summary.totalFat,
                        targetGrams = goals.fatTarget.toDouble(),
                        percentLabel = if (showMacroPercentages && summary.fatPercent > 0) "${summary.fatPercent}%" else null,
                        color = MacroFat,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                    MacroMiniStat(
                        label = "Ballastst.",
                        grams = summary.totalFiber,
                        targetGrams = goals.fiberTarget.toDouble(),
                        percentLabel = null,
                        color = MacroFiber,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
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
    reducedMotion: Boolean
) {
    val rawProgress = if (targetGrams > 0) (grams / targetGrams).toFloat().coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 280f),
        label = "MacroProgress"
    )
    val animatedGrams by animateFloatAsState(
        targetValue = grams.toFloat(),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "MacroGrams"
    )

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
                        .clip(CircleShape)
                        .background(color)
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
                text = "${GermanNumberUtil.formatOneDecimal(animatedGrams.toDouble())} / ${GermanNumberUtil.formatOneDecimal(targetGrams)} g",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun MacroMiniStat(
    label: String,
    grams: Double,
    targetGrams: Double,
    percentLabel: String?,
    color: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val rawProgress = if (targetGrams > 0) (grams / targetGrams).toFloat().coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 280f),
        label = "MiniMacroProgress"
    )
    val animatedGrams by animateFloatAsState(
        targetValue = grams.toFloat(),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "MiniMacroGrams"
    )
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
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
                text = buildString {
                    append("${GermanNumberUtil.formatOneDecimal(animatedGrams.toDouble())} g")
                    if (percentLabel != null) append(" · $percentLabel")
                },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
            }
            if (targetGrams > 0) {
                Text(
                    text = "Ziel ${GermanNumberUtil.formatOneDecimal(targetGrams)} g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
