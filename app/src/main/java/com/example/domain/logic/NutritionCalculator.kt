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
        val matchTier: Int,
        val favBucket: Boolean,
        val recentAt: Long,
        val startsWith: Boolean,
        val lowerName: String
    )

    private val SEARCH_PHRASE_ALIASES: Map<String, List<String>> = normalizeAliasMap(
        mapOf(
            "peanut butter" to listOf("erdnussbutter"),
            "peanutbutter" to listOf("erdnussbutter"),
            "erdnuss mus" to listOf("erdnussbutter"),
            "erdnussmus" to listOf("erdnussbutter"),
            "almond butter" to listOf("mandelmus"),
            "almondbutter" to listOf("mandelmus"),
            "almond milk" to listOf("mandeldrink"),
            "almondmilk" to listOf("mandeldrink"),
            "oat milk" to listOf("haferdrink"),
            "oatmilk" to listOf("haferdrink"),
            "soy yogurt" to listOf("soja joghurtalternative"),
            "soy yoghurt" to listOf("soja joghurtalternative"),
            "greek yogurt" to listOf("griechischer joghurt"),
            "greek yoghurt" to listOf("griechischer joghurt"),
            "cottage cheese" to listOf("körniger frischkäse", "hüttenkäse"),
            "cream cheese" to listOf("frischkäse"),
            "goat cheese" to listOf("ziegenfrischkäse"),
            "sour cream" to listOf("saure sahne", "schmand", "creme fraiche"),
            "whipped cream" to listOf("schlagsahne"),
            "heavy cream" to listOf("schlagsahne"),
            "ice cream" to listOf("vanilleeis"),
            "icecream" to listOf("vanilleeis"),
            "scrambled eggs" to listOf("rührei"),
            "scrambled egg" to listOf("rührei"),
            "egg white" to listOf("eiklar"),
            "egg whites" to listOf("eiklar"),
            "chicken breast" to listOf("hähnchenbrust"),
            "chicken thigh" to listOf("hähnchenkeule"),
            "turkey breast" to listOf("putenbrust"),
            "ground beef" to listOf("rinderhackfleisch"),
            "minced beef" to listOf("rinderhackfleisch"),
            "smoked salmon" to listOf("räucherlachs"),
            "smoked tofu" to listOf("räuchertofu"),
            "fish sticks" to listOf("fischstäbchen"),
            "fish fingers" to listOf("fischstäbchen"),
            "sweet potato" to listOf("süßkartoffel"),
            "sweet potatoes" to listOf("süßkartoffel"),
            "mashed potatoes" to listOf("kartoffelpüree"),
            "french fries" to listOf("pommes"),
            "bell pepper" to listOf("paprika"),
            "red pepper" to listOf("paprika"),
            "red cabbage" to listOf("rotkohl", "apfelrotkohl"),
            "brussels sprouts" to listOf("rosenkohl"),
            "green beans" to listOf("grüne bohnen"),
            "kidney beans" to listOf("kidneybohnen"),
            "white beans" to listOf("weiße bohnen"),
            "black beans" to listOf("schwarze bohnen"),
            "cherry tomatoes" to listOf("cherrytomaten", "cocktailtomaten"),
            "olive oil" to listOf("olivenöl"),
            "canola oil" to listOf("rapsöl"),
            "rapeseed oil" to listOf("rapsöl"),
            "coconut oil" to listOf("kokosöl"),
            "coconut milk" to listOf("kokosmilch"),
            "soy sauce" to listOf("sojasauce"),
            "maple syrup" to listOf("ahornsirup"),
            "apple sauce" to listOf("apfelmus"),
            "applesauce" to listOf("apfelmus"),
            "apple spritzer" to listOf("apfelschorle"),
            "orange juice" to listOf("orangensaft"),
            "dark chocolate" to listOf("zartbitter schokolade"),
            "milk chocolate" to listOf("alpenvollmilch schokolade"),
            "protein powder" to listOf("whey protein"),
            "protein shake" to listOf("whey protein"),
            "protein bar" to listOf("proteinriegel"),
            "gummy bears" to listOf("gummibärchen", "goldbären"),
            "gummibears" to listOf("gummibärchen", "goldbären"),
            "sunflower seeds" to listOf("sonnenblumenkerne"),
            "pumpkin seeds" to listOf("kürbiskerne"),
            "chia seeds" to listOf("chiasamen"),
            "flax seeds" to listOf("leinsamen"),
            "rolled oats" to listOf("haferflocken"),
            "black coffee" to listOf("kaffee schwarz"),
            "coke zero" to listOf("cola zero"),
            "diet coke" to listOf("cola zero"),
            "red wine" to listOf("rotwein"),
            "white wine" to listOf("weißwein"),
            "wiener schnitzel" to listOf("schweineschnitzel paniert")
        )
    )

    private val SEARCH_TOKEN_ALIASES: Map<String, List<String>> = normalizeAliasMap(
        mapOf(
            "peanut" to listOf("erdnuss"),
            "peanuts" to listOf("erdnuss"),
            "almond" to listOf("mandel"),
            "almonds" to listOf("mandeln", "mandel"),
            "walnut" to listOf("walnuss"),
            "walnuts" to listOf("walnusskerne", "walnuss"),
            "hazelnut" to listOf("haselnuss"),
            "hazelnuts" to listOf("haselnusskerne", "haselnuss"),
            "pistachio" to listOf("pistazien"),
            "pistachios" to listOf("pistazien"),
            "cashew" to listOf("cashew"),
            "cashews" to listOf("cashewkerne"),
            "oat" to listOf("hafer"),
            "oats" to listOf("haferflocken", "hafer"),
            "oatmeal" to listOf("haferflocken"),
            "porridge" to listOf("haferflocken"),
            "muesli" to listOf("müsli"),
            "müsli" to listOf("müsli"),
            "bread" to listOf("brot"),
            "baguette" to listOf("baguette"),
            "bun" to listOf("brötchen"),
            "roll" to listOf("brötchen"),
            "semmel" to listOf("brötchen"),
            "schrippe" to listOf("brötchen"),
            "wecken" to listOf("brötchen"),
            "brezn" to listOf("brezel"),
            "pretzel" to listOf("brezel", "salzstangen"),
            "milk" to listOf("milch", "drink"),
            "buttermilk" to listOf("buttermilch"),
            "cream" to listOf("sahne", "schmand", "creme"),
            "cheese" to listOf("käse", "gouda", "cheddar", "mozzarella", "feta", "parmesan", "emmentaler", "camembert", "ricotta"),
            "käse" to listOf("käse", "gouda", "cheddar", "mozzarella", "feta", "parmesan", "emmentaler", "camembert", "ricotta", "harzer", "frischkäse"),
            "yogurt" to listOf("joghurt", "skyr"),
            "yoghurt" to listOf("joghurt", "skyr"),
            "curd" to listOf("quark", "speisequark"),
            "topfen" to listOf("speisequark"),
            "egg" to listOf("hühner", "ei", "rührei"),
            "eggs" to listOf("hühner", "ei", "rührei"),
            "eier" to listOf("hühnerei", "rührei", "eier"),
            "chicken" to listOf("hähnchen"),
            "poulet" to listOf("hähnchen"),
            "turkey" to listOf("puten"),
            "beef" to listOf("rinder", "rind"),
            "pork" to listOf("schweine"),
            "bacon" to listOf("speck", "bacon"),
            "ham" to listOf("schinken"),
            "sausage" to listOf("wurst", "bratwurst", "wiener"),
            "meatball" to listOf("frikadelle"),
            "boulette" to listOf("frikadelle"),
            "fleischpflanzerl" to listOf("frikadelle"),
            "salmon" to listOf("lachs"),
            "tuna" to listOf("thunfisch"),
            "trout" to listOf("forelle"),
            "shrimp" to listOf("garnelen"),
            "prawns" to listOf("garnelen"),
            "cod" to listOf("kabeljau"),
            "pollock" to listOf("seelachs"),
            "rice" to listOf("reis"),
            "pasta" to listOf("pasta", "penne", "spaghetti", "nudeln"),
            "noodles" to listOf("nudeln", "spaghetti"),
            "potato" to listOf("kartoffel"),
            "potatoes" to listOf("kartoffeln"),
            "erdapfel" to listOf("kartoffel"),
            "fries" to listOf("pommes"),
            "chips" to listOf("kartoffelchips"),
            "crisps" to listOf("kartoffelchips"),
            "lentils" to listOf("linsen"),
            "chickpeas" to listOf("kichererbsen"),
            "beans" to listOf("bohnen"),
            "peas" to listOf("erbsen"),
            "corn" to listOf("mais"),
            "broccoli" to listOf("brokkoli"),
            "cauliflower" to listOf("blumenkohl"),
            "cucumber" to listOf("gurke"),
            "carrot" to listOf("karotten", "möhren"),
            "carrots" to listOf("karotten", "möhren"),
            "mohrrüben" to listOf("karotten", "möhren"),
            "tomato" to listOf("tomaten"),
            "tomatoes" to listOf("tomaten"),
            "pepper" to listOf("paprika"),
            "spinach" to listOf("spinat"),
            "mushroom" to listOf("champignons"),
            "mushrooms" to listOf("champignons"),
            "pilze" to listOf("champignons"),
            "onion" to listOf("zwiebeln"),
            "onions" to listOf("zwiebeln"),
            "garlic" to listOf("knoblauch"),
            "asparagus" to listOf("spargel"),
            "eggplant" to listOf("aubergine"),
            "aubergines" to listOf("aubergine"),
            "courgette" to listOf("zucchini"),
            "leek" to listOf("lauch"),
            "celery" to listOf("sellerie"),
            "radish" to listOf("radieschen"),
            "beetroot" to listOf("rote bete"),
            "pumpkin" to listOf("kürbis"),
            "lettuce" to listOf("rucola", "eisbergsalat"),
            "arugula" to listOf("rucola"),
            "rocket" to listOf("rucola"),
            "salad" to listOf("salat"),
            "apple" to listOf("apfel"),
            "apples" to listOf("apfel"),
            "banana" to listOf("banane"),
            "bananas" to listOf("banane"),
            "pear" to listOf("birne"),
            "blueberry" to listOf("heidelbeeren"),
            "blueberries" to listOf("heidelbeeren"),
            "blaubeeren" to listOf("heidelbeeren"),
            "strawberry" to listOf("erdbeeren"),
            "strawberries" to listOf("erdbeeren"),
            "raspberry" to listOf("himbeeren"),
            "raspberries" to listOf("himbeeren"),
            "blackberry" to listOf("brombeeren"),
            "blackberries" to listOf("brombeeren"),
            "grape" to listOf("weintrauben"),
            "grapes" to listOf("weintrauben"),
            "watermelon" to listOf("wassermelone"),
            "pineapple" to listOf("ananas"),
            "peach" to listOf("pfirsich"),
            "nectarine" to listOf("nektarine"),
            "plum" to listOf("pflaume", "zwetschge"),
            "cherry" to listOf("kirschen"),
            "cherries" to listOf("kirschen"),
            "tangerine" to listOf("mandarine"),
            "clementine" to listOf("clementine", "mandarine"),
            "lemon" to listOf("zitrone"),
            "pomegranate" to listOf("granatapfel"),
            "dates" to listOf("datteln"),
            "raisins" to listOf("rosinen"),
            "olives" to listOf("oliven"),
            "honey" to listOf("honig"),
            "jam" to listOf("konfitüre"),
            "marmalade" to listOf("konfitüre"),
            "marmelade" to listOf("konfitüre"),
            "nutella" to listOf("nuss nougat", "nutella"),
            "chocolate" to listOf("schokolade"),
            "cookie" to listOf("butterkeks"),
            "cookies" to listOf("butterkeks"),
            "biscuit" to listOf("butterkeks"),
            "keks" to listOf("butterkeks"),
            "pancake" to listOf("pfannkuchen"),
            "pancakes" to listOf("pfannkuchen"),
            "palatschinken" to listOf("pfannkuchen"),
            "waffle" to listOf("waffel"),
            "waffles" to listOf("waffel"),
            "kebab" to listOf("döner"),
            "döner" to listOf("döner"),
            "mustard" to listOf("senf"),
            "mayo" to listOf("mayonnaise"),
            "vinegar" to listOf("balsamico"),
            "oil" to listOf("olivenöl", "rapsöl", "kokosöl"),
            "coffee" to listOf("kaffee", "cappuccino", "latte"),
            "coke" to listOf("cola"),
            "beer" to listOf("bier"),
            "wine" to listOf("rotwein", "weißwein"),
            "flaxseed" to listOf("leinsamen"),
            "linseed" to listOf("leinsamen"),
            "chia" to listOf("chiasamen"),
            "sesame" to listOf("sesam", "tahini")
        )
    )

    private fun normalizeAliasMap(raw: Map<String, List<String>>): Map<String, List<String>> {
        val result = HashMap<String, List<String>>(raw.size)
        for ((k, v) in raw) {
            result[normalizeSearchText(k)] = v.map { normalizeSearchText(it) }.distinct()
        }
        return result
    }

    private fun normalizeSearchText(raw: String): String {
        val sb = StringBuilder(raw.length + 8)
        var i = 0
        var lastWasSpace = true
        val lower = raw.lowercase()
        while (i < lower.length) {
            val ch = lower[i]
            val next = if (i + 1 < lower.length) lower[i + 1] else '\u0000'
            when {
                ch == 'ä' || ch == 'á' || ch == 'à' || ch == 'â' -> {
                    sb.append('a')
                    lastWasSpace = false
                }
                ch == 'ö' || ch == 'ó' || ch == 'ò' || ch == 'ô' -> {
                    sb.append('o')
                    lastWasSpace = false
                }
                ch == 'ü' || ch == 'ú' || ch == 'ù' || ch == 'û' -> {
                    sb.append('u')
                    lastWasSpace = false
                }
                ch == 'é' || ch == 'è' || ch == 'ê' -> {
                    sb.append('e')
                    lastWasSpace = false
                }
                ch == 'ß' -> {
                    sb.append("ss")
                    lastWasSpace = false
                }
                ch == 'a' && next == 'e' -> {
                    sb.append('a')
                    i++
                    lastWasSpace = false
                }
                ch == 'o' && next == 'e' -> {
                    sb.append('o')
                    i++
                    lastWasSpace = false
                }
                ch == 'u' && next == 'e' -> {
                    sb.append('u')
                    i++
                    lastWasSpace = false
                }
                ch.isLetterOrDigit() -> {
                    sb.append(ch)
                    lastWasSpace = false
                }
                else -> {
                    if (!lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }
            }
            i++
        }
        return sb.toString().trim()
    }

    private fun editDistanceWithin1(a: String, b: String): Boolean {
        val la = a.length
        val lb = b.length
        if (kotlin.math.abs(la - lb) > 1) return false
        var i = 0
        var j = 0
        var diffs = 0
        while (i < la && j < lb) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                diffs++
                if (diffs > 1) return false
                when {
                    la > lb -> i++
                    lb > la -> j++
                    else -> {
                        i++
                        j++
                    }
                }
            }
        }
        if (i < la || j < lb) diffs++
        return diffs <= 1
    }

    private fun computeSearchTier(
        normQuery: String,
        compactQuery: String,
        queryTokens: List<String>,
        phraseTargets: List<String>,
        product: FoodProduct
    ): Int {
        val rawBarcode = product.barcode.orEmpty()
        if (rawBarcode.contains(normQuery)) return 4

        val normName = normalizeSearchText(product.name)
        val normBrand = product.brand?.let { normalizeSearchText(it) }.orEmpty()
        val combinedText = if (normBrand.isNotEmpty()) "$normName $normBrand" else normName
        val compactCombined = combinedText.replace(" ", "")

        if (normName.contains(normQuery)) return 4
        if (normBrand.isNotEmpty() && normBrand.contains(normQuery)) return 3
        if (compactQuery.length >= 4 && compactCombined.contains(compactQuery)) return 3

        for (alias in phraseTargets) {
            if (combinedText.contains(alias) || compactCombined.contains(alias.replace(" ", ""))) {
                return 3
            }
        }

        if (queryTokens.isEmpty()) return 0

        var usedFuzzy = false
        var wordTokensCache: List<String>? = null

        for (token in queryTokens) {
            var tokenMatched = combinedText.contains(token)
            if (!tokenMatched) {
                val aliases = SEARCH_TOKEN_ALIASES[token]
                if (aliases != null) {
                    for (alias in aliases) {
                        if (combinedText.contains(alias) || compactCombined.contains(alias.replace(" ", ""))) {
                            tokenMatched = true
                            break
                        }
                    }
                }
            }
            if (!tokenMatched && token.length >= 5) {
                val words = wordTokensCache ?: combinedText.split(' ').also { wordTokensCache = it }
                for (w in words) {
                    if (w.length >= 4 && (editDistanceWithin1(token, w) || (w.length > token.length && editDistanceWithin1(token, w.take(token.length))))) {
                        tokenMatched = true
                        usedFuzzy = true
                        break
                    }
                }
            }
            if (!tokenMatched) return 0
        }

        return if (usedFuzzy) 1 else 2
    }

    fun rankProducts(
        products: List<FoodProduct>,
        recentUsage: Map<String, Long>,
        query: String,
        filterMode: FoodFilterMode = FoodFilterMode.ALLE
    ): List<FoodProduct> {
        val rawTrimmed = query.trim().lowercase()
        val normQuery = normalizeSearchText(rawTrimmed)
        val hasQuery = normQuery.isNotEmpty()
        val compactQuery = normQuery.replace(" ", "")
        val queryTokens = if (hasQuery) normQuery.split(' ').filter { it.isNotEmpty() } else emptyList()
        val phraseTargets = if (hasQuery) {
            (SEARCH_PHRASE_ALIASES[normQuery].orEmpty() + SEARCH_PHRASE_ALIASES[compactQuery].orEmpty()).distinct()
        } else emptyList()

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
            val matchTier = if (hasQuery) {
                val tier = computeSearchTier(
                    normQuery = normQuery,
                    compactQuery = compactQuery,
                    queryTokens = queryTokens,
                    phraseTargets = phraseTargets,
                    product = p
                )
                if (tier == 0) continue
                tier
            } else {
                0
            }

            val normName = if (hasQuery) normalizeSearchText(p.name) else ""
            scored += ScoredProduct(
                product = p,
                matchTier = matchTier,
                favBucket = if (filterMode == FoodFilterMode.ZULETZT) false else p.isFavorite,
                recentAt = recentAt,
                startsWith = hasQuery && (lowerName.startsWith(rawTrimmed) || normName.startsWith(normQuery)),
                lowerName = lowerName
            )
        }

        if (hasQuery) {
            scored.sortWith(
                compareByDescending<ScoredProduct> { it.matchTier }
                    .thenByDescending { it.startsWith }
                    .thenByDescending { it.favBucket }
                    .thenByDescending { it.recentAt }
                    .thenBy { it.lowerName }
            )
        } else {
            scored.sortWith(
                compareByDescending<ScoredProduct> { it.favBucket }
                    .thenByDescending { it.recentAt }
                    .thenBy { it.lowerName }
            )
        }

        return scored.map { it.product }
    }
}
