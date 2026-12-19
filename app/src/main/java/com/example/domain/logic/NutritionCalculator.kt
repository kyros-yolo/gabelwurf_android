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
        val grouped = HashMap<MealType, MutableList<DiaryEntry>>(4)
        for (mt in MealType.entries) grouped[mt] = ArrayList()

        var totalKcal = 0
        var totalProteinRaw = 0.0
        var totalCarbsRaw = 0.0
        var totalFatRaw = 0.0
        var totalFiberRaw = 0.0

        for (entry in entries) {
            if (entry.dateKey != dateKey) continue
            grouped[MealType.fromId(entry.meal)]?.add(entry)
            totalKcal += entry.kcal
            totalProteinRaw += entry.protein
            totalCarbsRaw += entry.carbs
            totalFatRaw += entry.fat
            totalFiberRaw += entry.fiber
        }

        var burnedKcal = 0
        var activityMinutes = 0
        for (act in activities) {
            if (act.dateKey != dateKey) continue
            burnedKcal += act.kcalBurned
            activityMinutes += act.durationMin
        }

        val mealMap = LinkedHashMap<MealType, MealSummary>(MealType.entries.size)
        for (mealType in MealType.entries) {
            val mealEntries = grouped[mealType].orEmpty()
            var mKcal = 0
            var mP = 0.0
            var mC = 0.0
            var mF = 0.0
            var mFi = 0.0
            for (e in mealEntries) {
                mKcal += e.kcal
                mP += e.protein
                mC += e.carbs
                mF += e.fat
                mFi += e.fiber
            }
            mealMap[mealType] = MealSummary(
                mealType = mealType,
                entries = mealEntries,
                kcal = mKcal,
                protein = round1(mP),
                carbs = round1(mC),
                fat = round1(mF),
                fiber = round1(mFi)
            )
        }

        val totalProtein = round1(totalProteinRaw)
        val totalCarbs = round1(totalCarbsRaw)
        val totalFat = round1(totalFatRaw)
        val totalFiber = round1(totalFiberRaw)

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
            activityMinutes = activityMinutes,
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
        if (measurements.isEmpty()) {
            return AdaptiveTdeeResult(
                adaptiveTdee = goals.kcalTarget,
                weightChangeKg = 0.0,
                trend = TrendDirection.UNBEKANNT,
                hasEnoughData = false,
                latestWeightKg = null
            )
        }

        val sorted = measurements.sortedWith(compareBy<BodyMeasurement> { it.dateKey }.thenBy { it.createdAt })
        val latest = sorted.last()
        val heightCm = latest.heightCm ?: goals.heightCm ?: 175.0
        val ageAssumption = (goals.ageYears ?: 30).coerceIn(14, 100).toDouble()
        val sexOffset = (goals.bmrSexOffset ?: -78.0).coerceIn(-200.0, 50.0)
        val activityFactor = (goals.activityLevel ?: 1.35).coerceIn(1.1, 2.2)
        val bmr = (10.0 * latest.weightKg) + (6.25 * heightCm) - (5.0 * ageAssumption) + sexOffset

        val windowStartKey = DateUtil.shiftKey(todayKey, -13)
        var sportKcalSum = 0
        for (act in activities) {
            if (act.dateKey in windowStartKey..todayKey) {
                sportKcalSum += act.kcalBurned
            }
        }
        val baseTdee = (bmr * activityFactor) + (sportKcalSum / 14.0)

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

        val dayCalories = HashMap<String, Int>()
        for (e in entries) {
            if (e.dateKey in windowStartKey..todayKey) {
                dayCalories[e.dateKey] = (dayCalories[e.dateKey] ?: 0) + e.kcal
            }
        }
        val positiveDays = dayCalories.values.filter { it > 0 }

        val adaptiveRaw = if (positiveDays.size >= 3 && spanDays >= 3) {
            val avgIntake = positiveDays.average()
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
        val last7DaysOrdered = Array(7) { idx -> DateUtil.shiftKey(todayKey, -(6 - idx)) }
        val last7DaysSet = HashSet<String>(10).apply { addAll(last7DaysOrdered) }

        val kcalByDay = HashMap<String, Int>()
        val proteinByDay = HashMap<String, Double>()
        val daysWithEntries = HashSet<String>()
        for (e in entries) {
            daysWithEntries.add(e.dateKey)
            if (e.dateKey in last7DaysSet) {
                kcalByDay[e.dateKey] = (kcalByDay[e.dateKey] ?: 0) + e.kcal
                proteinByDay[e.dateKey] = (proteinByDay[e.dateKey] ?: 0.0) + e.protein
            }
        }

        val burnedByDay = HashMap<String, Int>()
        var activityMinutes = 0
        for (act in activities) {
            if (act.dateKey in last7DaysSet) {
                burnedByDay[act.dateKey] = (burnedByDay[act.dateKey] ?: 0) + act.kcalBurned
                activityMinutes += act.durationMin
            }
        }

        var activeDays = 0
        var adherentDays = 0
        var sumKcal = 0
        var sumProtein = 0.0
        val minBalanced = (goals.kcalTarget * 0.70).roundToInt()
        val maxBalanced = (goals.kcalTarget * 1.15).roundToInt()

        val chartPoints = ArrayList<DayCaloriePoint>(7)
        for (day in last7DaysOrdered) {
            val dayKcal = kcalByDay[day] ?: 0
            val dayBurned = burnedByDay[day] ?: 0
            chartPoints += DayCaloriePoint(
                dateKey = day,
                labelShort = DateUtil.formatWeekdayShortDe(day),
                kcal = dayKcal,
                burnedKcal = dayBurned,
                isToday = day == todayKey
            )
            if (day in daysWithEntries) {
                activeDays++
                sumKcal += dayKcal
                sumProtein += proteinByDay[day] ?: 0.0
                if (dayKcal in minBalanced..maxBalanced) {
                    adherentDays++
                }
            }
        }

        val avgKcal = if (activeDays > 0) (sumKcal.toDouble() / activeDays).roundToInt() else 0
        val avgProtein = if (activeDays > 0) round1(sumProtein / activeDays) else 0.0
        val adherenceRate = if (activeDays > 0) ((adherentDays.toDouble() / activeDays) * 100.0).roundToInt() else 0

        val streakDays = computeStreakFromDaySet(todayKey, daysWithEntries)

        var weightSum = 0.0
        var weightCount = 0
        for (m in measurements) {
            if (m.dateKey in last7DaysSet) {
                weightSum += m.weightKg
                weightCount++
            }
        }
        val avgWeight = if (weightCount > 0) round1(weightSum / weightCount) else null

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
        val daySet = entriesByDay.filterValues { it.isNotEmpty() }.keys
        return computeStreakFromDaySet(todayKey, daySet)
    }

    private fun computeStreakFromDaySet(todayKey: String, daysWithEntries: Set<String>): Int {
        var checkDate = if (todayKey in daysWithEntries) {
            todayKey
        } else {
            DateUtil.shiftKey(todayKey, -1)
        }
        var streak = 0
        while (checkDate in daysWithEntries && streak < 3650) {
            streak++
            checkDate = DateUtil.shiftKey(checkDate, -1)
        }
        return streak
    }

    fun buildRecentUsageMap(entries: List<DiaryEntry>): Map<String, Long> {
        val recentUsage = HashMap<String, Long>(64)
        for (entry in entries) {
            val pid = entry.productId ?: continue
            val prev = recentUsage[pid] ?: 0L
            if (entry.createdAt > prev) recentUsage[pid] = entry.createdAt
        }
        return recentUsage
    }

    fun rankProducts(
        products: List<FoodProduct>,
        entries: List<DiaryEntry>,
        query: String,
        filterMode: FoodFilterMode = FoodFilterMode.ALLE
    ): List<FoodProduct> = rankProducts(
        products = products,
        recentUsage = buildRecentUsageMap(entries),
        query = query,
        filterMode = filterMode
    )

    private class ScoredProduct(
        val product: FoodProduct,
        val favBucket: Boolean,
        val recentAt: Long,
        val startsWith: Boolean,
        val lowerName: String
    )

    fun rankProducts(
        products: List<FoodProduct>,
        recentUsage: Map<String, Long>,
        query: String,
        filterMode: FoodFilterMode = FoodFilterMode.ALLE
    ): List<FoodProduct> {
        val trimmed = query.trim().lowercase()
        val hasQuery = trimmed.isNotEmpty()
        val scored = ArrayList<ScoredProduct>(products.size)

        for (p in products) {
            val recentAt = recentUsage[p.id] ?: 0L
            when (filterMode) {
                FoodFilterMode.ALLE -> Unit
                FoodFilterMode.FAVORITEN -> if (!p.isFavorite) continue
                FoodFilterMode.ZULETZT -> if (recentAt <= 0L) continue
                FoodFilterMode.EIGENE -> if (!p.isCustom) continue
            }

            val lowerName = p.name.lowercase()
            if (hasQuery) {
                val nameHit = lowerName.contains(trimmed)
                val brandHit = !nameHit && (p.brand?.lowercase()?.contains(trimmed) == true)
                val barcodeHit = !nameHit && !brandHit && (p.barcode?.contains(trimmed) == true)
                if (!nameHit && !brandHit && !barcodeHit) continue
            }

            scored += ScoredProduct(
                product = p,
                favBucket = if (filterMode == FoodFilterMode.ZULETZT) false else p.isFavorite,
                recentAt = recentAt,
                startsWith = hasQuery && lowerName.startsWith(trimmed),
                lowerName = lowerName
            )
        }

        scored.sortWith(
            compareByDescending<ScoredProduct> { it.favBucket }
                .thenByDescending { it.recentAt }
                .thenByDescending { it.startsWith }
                .thenBy { it.lowerName }
        )

        return scored.map { it.product }
    }
}
