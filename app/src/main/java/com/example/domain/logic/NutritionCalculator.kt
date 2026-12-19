package com.example.domain.logic

import com.example.domain.model.ActivityEntry
import com.example.domain.model.AdaptiveTdeeResult
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.ComputedMacros
import com.example.domain.model.DailyGoals
import com.example.domain.model.DailySummary
import com.example.domain.model.DayCaloriePoint
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodFilterMode
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealSummary
import com.example.domain.model.MealType
import com.example.domain.model.SevenDayAnalytics
import com.example.domain.model.TrendDirection
import com.example.domain.util.DateUtil
import kotlin.math.max
import kotlin.math.roundToInt

object NutritionCalculator {

    private fun round1(value: Double): Double =
        (value * 10.0).roundToInt() / 10.0

    fun computeMacros(product: FoodProduct, grams: Int): ComputedMacros {
        val safeGrams = max(0, grams)
        val factor = safeGrams / 100.0
        return ComputedMacros(
            kcal = (product.kcalPer100g * factor).roundToInt(),
            protein = round1(product.proteinPer100g * factor),
            carbs = round1(product.carbsPer100g * factor),
            fat = round1(product.fatPer100g * factor),
            fiber = round1(product.fiberPer100g * factor)
        )
    }

    /**
     * Recalculates a diary entry from its linked FoodProduct whenever available to avoid rounding drift.
     * Falls back to proportional scaling only for unlinked entries.
     */
    fun recalculateEntry(
        original: DiaryEntry,
        linkedProduct: FoodProduct?,
        newGrams: Int,
        newMeal: MealType
    ): DiaryEntry {
        val safeGrams = newGrams.coerceAtLeast(1)
        return if (linkedProduct != null) {
            val macros = computeMacros(linkedProduct, safeGrams)
            original.copy(
                meal = newMeal.id,
                grams = safeGrams,
                kcal = macros.kcal,
                protein = macros.protein,
                carbs = macros.carbs,
                fat = macros.fat,
                fiber = macros.fiber
            )
        } else {
            val baseGrams = original.grams.coerceAtLeast(1)
            val ratio = safeGrams.toDouble() / baseGrams.toDouble()
            original.copy(
                meal = newMeal.id,
                grams = safeGrams,
                kcal = (original.kcal * ratio).roundToInt().coerceAtLeast(0),
                protein = round1((original.protein * ratio).coerceAtLeast(0.0)),
                carbs = round1((original.carbs * ratio).coerceAtLeast(0.0)),
                fat = round1((original.fat * ratio).coerceAtLeast(0.0)),
                fiber = round1((original.fiber * ratio).coerceAtLeast(0.0))
            )
        }
    }

    fun computeDailySummary(
        dateKey: String,
        entries: List<DiaryEntry>,
        activities: List<ActivityEntry>,
        goals: DailyGoals,
        includeActivityInRing: Boolean = false
    ): DailySummary {
        val dayEntries = entries.filter { it.dateKey == dateKey }
        val dayActivities = activities.filter { it.dateKey == dateKey }

        val mealMap = MealType.entries.associateWith { mealType ->
            val mealEntries = dayEntries.filter { MealType.fromId(it.meal) == mealType }
            MealSummary(
                mealType = mealType,
                entries = mealEntries,
                kcal = mealEntries.sumOf { it.kcal },
                protein = round1(mealEntries.sumOf { it.protein }),
                carbs = round1(mealEntries.sumOf { it.carbs }),
                fat = round1(mealEntries.sumOf { it.fat }),
                fiber = round1(mealEntries.sumOf { it.fiber })
            )
        }

        val totalKcal = dayEntries.sumOf { it.kcal }
        val totalProtein = round1(dayEntries.sumOf { it.protein })
        val totalCarbs = round1(dayEntries.sumOf { it.carbs })
        val totalFat = round1(dayEntries.sumOf { it.fat })
        val totalFiber = round1(dayEntries.sumOf { it.fiber })
        val burnedKcal = dayActivities.sumOf { it.kcalBurned }

        val effectiveTarget = if (includeActivityInRing) goals.kcalTarget + burnedKcal else goals.kcalTarget
        val remainingKcal = effectiveTarget - totalKcal
        val progressRatio = if (effectiveTarget > 0) {
            totalKcal.toFloat() / effectiveTarget.toFloat()
        } else 0f

        val macroKcal = (totalProtein * 4.0) + (totalCarbs * 4.0) + (totalFat * 9.0)
        val proteinPct: Int
        val carbsPct: Int
        val fatPct: Int
        if (macroKcal > 0.0) {
            proteinPct = ((totalProtein * 4.0 / macroKcal) * 100.0).roundToInt()
            carbsPct = ((totalCarbs * 4.0 / macroKcal) * 100.0).roundToInt()
            fatPct = max(0, 100 - proteinPct - carbsPct)
        } else {
            proteinPct = 0
            carbsPct = 0
            fatPct = 0
        }

        return DailySummary(
            dateKey = dateKey,
            mealSummaries = mealMap,
            totalKcal = totalKcal,
            totalProtein = totalProtein,
            totalCarbs = totalCarbs,
            totalFat = totalFat,
            totalFiber = totalFiber,
            remainingKcal = remainingKcal,
            effectiveKcalTarget = effectiveTarget,
            goalProgressRatio = progressRatio,
            isOverTarget = totalKcal > effectiveTarget,
            proteinPercent = proteinPct,
            carbsPercent = carbsPct,
            fatPercent = fatPct,
            burnedKcal = burnedKcal,
            activityMinutes = dayActivities.sumOf { it.durationMin },
            includesActivityInRing = includeActivityInRing
        )
    }

    fun computeAdaptiveTdee(
        todayKey: String,
        measurements: List<BodyMeasurement>,
        entries: List<DiaryEntry>,
        activities: List<ActivityEntry>,
        goals: DailyGoals
    ): AdaptiveTdeeResult {
        val sorted = measurements.sortedWith(compareBy<BodyMeasurement> { it.dateKey }.thenBy { it.createdAt })
        if (sorted.isEmpty()) {
            return AdaptiveTdeeResult(
                adaptiveTdee = goals.kcalTarget,
                weightChangeKg = 0.0,
                trend = TrendDirection.UNBEKANNT,
                hasEnoughData = false,
                latestWeightKg = null
            )
        }

        val latest = sorted.last()
        val heightCm = latest.heightCm ?: goals.heightCm ?: 175.0
        val ageAssumption = (goals.ageYears ?: 30).coerceIn(14, 100).toDouble()
        val sexOffset = (goals.bmrSexOffset ?: -78.0).coerceIn(-200.0, 50.0)
        val activityFactor = (goals.activityLevel ?: 1.35).coerceIn(1.1, 2.2)
        val bmr = (10.0 * latest.weightKg) + (6.25 * heightCm) - (5.0 * ageAssumption) + sexOffset

        val windowStartKey = DateUtil.shiftKey(todayKey, -13)
        val recentActivities = activities.filter { it.dateKey in windowStartKey..todayKey }
        val avgSportKcalPerDay = recentActivities.sumOf { it.kcalBurned } / 14.0
        val baseTdee = (bmr * activityFactor) + avgSportKcalPerDay

        val recentMeasurements = sorted.filter { it.dateKey in windowStartKey..todayKey }
        if (recentMeasurements.size < 2) {
            return AdaptiveTdeeResult(
                adaptiveTdee = baseTdee.roundToInt().coerceAtLeast(1000),
                weightChangeKg = 0.0,
                trend = TrendDirection.UNBEKANNT,
                hasEnoughData = false,
                latestWeightKg = latest.weightKg
            )
        }

        val firstDate = recentMeasurements.first().dateKey
        val points = recentMeasurements.map {
            DateUtil.daysBetween(firstDate, it.dateKey).toDouble() to it.weightKg
        }
        val spanDays = max(1, DateUtil.daysBetween(firstDate, recentMeasurements.last().dateKey))
        val slopeKgPerDay = linearRegressionSlope(points)
        val weightChangeKg = round1(slopeKgPerDay * spanDays)

        val dayCalories = entries
            .filter { it.dateKey in windowStartKey..todayKey }
            .groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.kcal } }
            .filterValues { it > 0 }

        val adaptiveRaw = if (dayCalories.size >= 3 && spanDays >= 3) {
            val avgIntake = dayCalories.values.average()
            val empiricalTdee = avgIntake - (slopeKgPerDay * 7700.0)
            val blended = (empiricalTdee * 0.6) + (baseTdee * 0.4)
            blended.coerceIn(baseTdee - 600.0, baseTdee + 600.0)
        } else {
            baseTdee - (slopeKgPerDay * 7700.0 * 0.3)
        }

        val trend = when {
            weightChangeKg > 0.2 -> TrendDirection.STEIGEND
            weightChangeKg < -0.2 -> TrendDirection.FALLEND
            else -> TrendDirection.STABIL
        }

        return AdaptiveTdeeResult(
            adaptiveTdee = max(1000, adaptiveRaw.roundToInt()),
            weightChangeKg = weightChangeKg,
            trend = trend,
            hasEnoughData = true,
            latestWeightKg = latest.weightKg
        )
    }

    private fun linearRegressionSlope(points: List<Pair<Double, Double>>): Double {
        if (points.size < 2) return 0.0
        val meanX = points.sumOf { it.first } / points.size
        val meanY = points.sumOf { it.second } / points.size
        var num = 0.0
        var den = 0.0
        for ((x, y) in points) {
            val dx = x - meanX
            num += dx * (y - meanY)
            den += dx * dx
        }
        return if (den == 0.0) 0.0 else num / den
    }

    fun computeSevenDayAnalytics(
        todayKey: String,
        entries: List<DiaryEntry>,
        activities: List<ActivityEntry>,
        measurements: List<BodyMeasurement>,
        goals: DailyGoals
    ): SevenDayAnalytics {
        val last7DaysOrdered = (6 downTo 0).map { DateUtil.shiftKey(todayKey, -it) }
        val last7Days = last7DaysOrdered.toSet()
        val entriesByDay = entries.groupBy { it.dateKey }
        val activitiesByDay = activities.groupBy { it.dateKey }

        var activeDays = 0
        var adherentDays = 0
        var sumKcal = 0
        var sumProtein = 0.0

        val chartPoints = mutableListOf<DayCaloriePoint>()

        for (day in last7DaysOrdered) {
            val list = entriesByDay[day].orEmpty()
            val dayKcal = list.sumOf { it.kcal }
            val dayBurned = activitiesByDay[day].orEmpty().sumOf { it.kcalBurned }
            chartPoints += DayCaloriePoint(
                dateKey = day,
                labelShort = DateUtil.formatWeekdayShortDe(day),
                kcal = dayKcal,
                burnedKcal = dayBurned,
                isToday = day == todayKey
            )
            if (list.isNotEmpty()) {
                activeDays++
                sumKcal += dayKcal
                sumProtein += list.sumOf { it.protein }
                val minBalanced = (goals.kcalTarget * 0.70).roundToInt()
                val maxBalanced = (goals.kcalTarget * 1.15).roundToInt()
                if (dayKcal in minBalanced..maxBalanced) {
                    adherentDays++
                }
            }
        }

        val avgKcal = if (activeDays > 0) (sumKcal.toDouble() / activeDays).roundToInt() else 0
        val avgProtein = if (activeDays > 0) round1(sumProtein / activeDays) else 0.0
        val adherenceRate = if (activeDays > 0) ((adherentDays.toDouble() / activeDays) * 100.0).roundToInt() else 0

        val streakDays = computeStreak(todayKey, entriesByDay)

        val activityMinutes = activities
            .filter { it.dateKey in last7Days }
            .sumOf { it.durationMin }

        val recentWeights = measurements
            .filter { it.dateKey in last7Days }
            .map { it.weightKg }
        val avgWeight = if (recentWeights.isNotEmpty()) round1(recentWeights.average()) else null

        return SevenDayAnalytics(
            avgKcal = avgKcal,
            avgProtein = avgProtein,
            streakDays = streakDays,
            adherenceRatePercent = adherenceRate,
            activeDaysCount = activeDays,
            totalActivityMinutes = activityMinutes,
            avgWeightKg = avgWeight,
            dailyCaloriePoints = chartPoints
        )
    }

    fun computeStreak(todayKey: String, entriesByDay: Map<String, List<DiaryEntry>>): Int {
        var checkDate = if (!entriesByDay[todayKey].isNullOrEmpty()) {
            todayKey
        } else {
            DateUtil.shiftKey(todayKey, -1)
        }
        var streak = 0
        while (!entriesByDay[checkDate].isNullOrEmpty() && streak < 3650) {
            streak++
            checkDate = DateUtil.shiftKey(checkDate, -1)
        }
        return streak
    }

    fun rankProducts(
        products: List<FoodProduct>,
        entries: List<DiaryEntry>,
        query: String,
        filterMode: FoodFilterMode = FoodFilterMode.ALLE
    ): List<FoodProduct> {
        val trimmed = query.trim().lowercase()
        val recentUsage = mutableMapOf<String, Long>()
        for (entry in entries) {
            val pid = entry.productId ?: continue
            val prev = recentUsage[pid] ?: 0L
            if (entry.createdAt > prev) recentUsage[pid] = entry.createdAt
        }

        val byMode = when (filterMode) {
            FoodFilterMode.ALLE -> products
            FoodFilterMode.FAVORITEN -> products.filter { it.isFavorite }
            FoodFilterMode.ZULETZT -> products.filter { (recentUsage[it.id] ?: 0L) > 0L }
            FoodFilterMode.EIGENE -> products.filter { it.isCustom }
        }

        val filtered = if (trimmed.isEmpty()) {
            byMode
        } else {
            byMode.filter { p ->
                p.name.lowercase().contains(trimmed) ||
                    (p.brand?.lowercase()?.contains(trimmed) == true) ||
                    (p.barcode?.contains(trimmed) == true)
            }
        }

        return filtered.sortedWith(
            compareByDescending<FoodProduct> { if (filterMode == FoodFilterMode.ZULETZT) false else it.isFavorite }
                .thenByDescending { recentUsage[it.id] ?: 0L }
                .thenByDescending { trimmed.isNotEmpty() && it.name.lowercase().startsWith(trimmed) }
                .thenBy { it.name.lowercase() }
        )
    }
}
