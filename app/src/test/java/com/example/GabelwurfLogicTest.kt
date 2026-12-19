package com.example

import com.example.data.local.SeedDataProvider
import com.example.data.remote.OpenFoodFactsClient
import com.example.domain.logic.NutritionCalculator
import com.example.ui.state.AddSubTab
import com.example.domain.model.ActivityEntry
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DailyGoals
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodFilterMode
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.util.DateUtil
import com.example.domain.util.GermanNumberUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class GabelwurfLogicTest {

    @Test
    fun `dateKey UTC round-trip is stable across negative and positive timezones`() {
        val originalTz = TimeZone.getDefault()
        try {
            listOf("America/Los_Angeles", "UTC", "Europe/Berlin", "Asia/Tokyo").forEach { tzId ->
                TimeZone.setDefault(TimeZone.getTimeZone(tzId))
                val key = "2026-03-29"
                val millis = DateUtil.dateKeyToEpochMillis(key)
                assertEquals("Failed in timezone $tzId", key, DateUtil.epochMillisToDateKey(millis))
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `isValidDateKey accepts real dates and rejects malformed ones`() {
        assertTrue(DateUtil.isValidDateKey("2026-12-19"))
        assertFalse(DateUtil.isValidDateKey("2026-02-30"))
        assertFalse(DateUtil.isValidDateKey("19.12.2026"))
        assertFalse(DateUtil.isValidDateKey(""))
    }

    @Test
    fun `parseDecimal handles German comma, dot, spaces, and invalid inputs`() {
        assertEquals(72.5, GermanNumberUtil.parseDecimal("72,5")!!, 0.001)
        assertEquals(72.5, GermanNumberUtil.parseDecimal(" 72.5 ")!!, 0.001)
        assertNull(GermanNumberUtil.parseDecimal("NaN"))
        assertNull(GermanNumberUtil.parseDecimal("Infinity"))
        assertNull(GermanNumberUtil.parseDecimal("abc"))
    }

    @Test
    fun `formatOneDecimal and formatInt match German formatting without ICU overhead`() {
        assertEquals("0", GermanNumberUtil.formatOneDecimal(0.0))
        assertEquals("0", GermanNumberUtil.formatOneDecimal(-0.02))
        assertEquals("12", GermanNumberUtil.formatOneDecimal(12.0))
        assertEquals("12,5", GermanNumberUtil.formatOneDecimal(12.5))
        assertEquals("1.234,6", GermanNumberUtil.formatOneDecimal(1234.56))
        assertEquals("-42,3", GermanNumberUtil.formatOneDecimal(-42.3))
        assertEquals("999", GermanNumberUtil.formatInt(999))
        assertEquals("1.000", GermanNumberUtil.formatInt(1000))
        assertEquals("2.450", GermanNumberUtil.formatInt(2450))
        assertEquals("-12.345", GermanNumberUtil.formatInt(-12345))
    }

    @Test
    fun `recalculateEntry uses linked product to eliminate rounding drift`() {
        val oats = FoodProduct(
            id = "oats",
            name = "Haferflocken",
            kcalPer100g = 372.0,
            proteinPer100g = 13.5,
            carbsPer100g = 58.7,
            fatPer100g = 7.0,
            fiberPer100g = 10.0,
            defaultServingG = 50
        )
        val tinyOriginal = DiaryEntry(
            id = "e1",
            dateKey = "2026-12-19",
            meal = MealType.FRUEHSTUECK.id,
            productId = oats.id,
            name = oats.name,
            grams = 1,
            kcal = 4, // heavily rounded from 3.72
            protein = 0.1,
            carbs = 0.6,
            fat = 0.1,
            fiber = 0.1
        )
        val updated = NutritionCalculator.recalculateEntry(
            original = tinyOriginal,
            linkedProduct = oats,
            newGrams = 100,
            newMeal = MealType.MITTAGESSEN
        )
        assertEquals(MealType.MITTAGESSEN.id, updated.meal)
        assertEquals(100, updated.grams)
        // Exact product value (372), NOT drifted 400!
        assertEquals(372, updated.kcal)
        assertEquals(13.5, updated.protein, 0.05)
    }

    @Test
    fun `includeActivityInRing adjusts effectiveKcalTarget and remainingKcal`() {
        val goals = DailyGoals(kcalTarget = 2000)
        val entries = listOf(
            DiaryEntry(
                id = "e1",
                dateKey = "2026-12-19",
                meal = MealType.MITTAGESSEN.id,
                name = "Pasta",
                grams = 300,
                kcal = 800,
                protein = 25.0,
                carbs = 120.0,
                fat = 20.0,
                fiber = 5.0
            )
        )
        val activities = listOf(
            ActivityEntry(
                id = "a1",
                dateKey = "2026-12-19",
                name = "Laufen",
                category = "laufen",
                durationMin = 40,
                kcalBurned = 400
            )
        )
        val excluded = NutritionCalculator.computeDailySummary("2026-12-19", entries, activities, goals, includeActivityInRing = false)
        assertEquals(2000, excluded.effectiveKcalTarget)
        assertEquals(1200, excluded.remainingKcal)
        assertFalse(excluded.includesActivityInRing)

        val included = NutritionCalculator.computeDailySummary("2026-12-19", entries, activities, goals, includeActivityInRing = true)
        assertEquals(2400, included.effectiveKcalTarget)
        assertEquals(1600, included.remainingKcal)
        assertTrue(included.includesActivityInRing)
    }

    @Test
    fun `computeSevenDayAnalytics returns 7 ordered calorie points with today last`() {
        val today = "2026-12-19"
        val entries = listOf(
            DiaryEntry("e1", today, MealType.FRUEHSTUECK.id, null, "Brot", grams = 100, kcal = 300, protein = 10.0, carbs = 50.0, fat = 4.0, fiber = 6.0),
            DiaryEntry("e2", "2026-12-17", MealType.MITTAGESSEN.id, null, "Reis", grams = 200, kcal = 500, protein = 12.0, carbs = 90.0, fat = 2.0, fiber = 2.0)
        )
        val analytics = NutritionCalculator.computeSevenDayAnalytics(
            todayKey = today,
            entries = entries,
            activities = emptyList(),
            measurements = emptyList(),
            goals = DailyGoals(kcalTarget = 2000)
        )
        assertEquals(7, analytics.dailyCaloriePoints.size)
        assertEquals("2026-12-13", analytics.dailyCaloriePoints.first().dateKey)
        assertEquals(today, analytics.dailyCaloriePoints.last().dateKey)
        assertTrue(analytics.dailyCaloriePoints.last().isToday)
        assertEquals(300, analytics.dailyCaloriePoints.last().kcal)
        assertEquals(500, analytics.dailyCaloriePoints[4].kcal)
    }

    @Test
    fun `rankProducts respects FoodFilterMode`() {
        val fav = FoodProduct("p1", "Apfel", kcalPer100g = 52.0, proteinPer100g = 0.3, carbsPer100g = 11.0, fatPer100g = 0.2, fiberPer100g = 2.0, defaultServingG = 150, isFavorite = true, isCustom = false)
        val custom = FoodProduct("p2", "Mein Shake", kcalPer100g = 120.0, proteinPer100g = 20.0, carbsPer100g = 6.0, fatPer100g = 2.0, fiberPer100g = 1.0, defaultServingG = 300, isFavorite = false, isCustom = true)
        val plain = FoodProduct("p3", "Wasser", kcalPer100g = 0.0, proteinPer100g = 0.0, carbsPer100g = 0.0, fatPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 250, isFavorite = false, isCustom = false)
        val entries = listOf(
            DiaryEntry("e1", "2026-12-19", MealType.SNACKS.id, plain.id, plain.name, grams = 250, kcal = 0, protein = 0.0, carbs = 0.0, fat = 0.0, fiber = 0.0)
        )
        val list = listOf(fav, custom, plain)

        assertEquals(listOf("p1"), NutritionCalculator.rankProducts(list, entries, "", FoodFilterMode.FAVORITEN).map { it.id })
        assertEquals(listOf("p2"), NutritionCalculator.rankProducts(list, entries, "", FoodFilterMode.EIGENE).map { it.id })
        assertEquals(listOf("p3"), NutritionCalculator.rankProducts(list, entries, "", FoodFilterMode.ZULETZT).map { it.id })
    }

    @Test
    fun `computeAdaptiveTdee responds to configurable age, activityLevel, and bmrSexOffset`() {
        val measurements = listOf(BodyMeasurement("m1", "2026-12-19", weightKg = 80.0, heightCm = 180.0))
        val low = NutritionCalculator.computeAdaptiveTdee(
            todayKey = "2026-12-19",
            measurements = measurements,
            entries = emptyList(),
            activities = emptyList(),
            goals = DailyGoals(ageYears = 55, activityLevel = 1.2, bmrSexOffset = -161.0)
        )
        val high = NutritionCalculator.computeAdaptiveTdee(
            todayKey = "2026-12-19",
            measurements = measurements,
            entries = emptyList(),
            activities = emptyList(),
            goals = DailyGoals(ageYears = 25, activityLevel = 1.75, bmrSexOffset = 5.0)
        )
        assertTrue("Expected higher TDEE for younger/more active profile", high.adaptiveTdee > low.adaptiveTdee)
    }

    @Test
    fun `seed database has at least 213 unique everyday foods and zero default favorites`() {
        val seeds = SeedDataProvider.createSeedFoods()
        assertTrue("Expected at least 213 seed foods, got ${seeds.size}", seeds.size >= 213)
        assertEquals(
            "All seed food IDs must be unique",
            seeds.size,
            seeds.distinctBy { it.id }.size
        )
        assertTrue(
            "No seed food should be favorited by default",
            seeds.none { it.isFavorite }
        )
    }

    @Test
    fun `rankProducts resolves English aliases, regional synonyms, umlaut variants, and small typos`() {
        val seeds = SeedDataProvider.createSeedFoods()

        fun search(q: String): List<String> =
            NutritionCalculator.rankProducts(seeds, emptyList(), q).map { it.name }

        val pbResults = search("peanut butter")
        assertTrue("peanut butter -> Erdnussbutter: $pbResults", pbResults.any { it.contains("Erdnussbutter", ignoreCase = true) })

        val pbCompact = search("peanutbutter")
        assertTrue("peanutbutter -> Erdnussbutter: $pbCompact", pbCompact.any { it.contains("Erdnussbutter", ignoreCase = true) })

        val erdnussmus = search("Erdnussmus")
        assertTrue("Erdnussmus -> Erdnussbutter: $erdnussmus", erdnussmus.any { it.contains("Erdnussbutter", ignoreCase = true) })

        val erdnussTypo = search("erdnusbutter")
        assertTrue("erdnusbutter (1-typo) -> Erdnussbutter: $erdnussTypo", erdnussTypo.any { it.contains("Erdnussbutter", ignoreCase = true) })

        val chicken = search("chicken breast")
        assertTrue("chicken breast -> Hähnchenbrust: $chicken", chicken.any { it.contains("Hähnchenbrust", ignoreCase = true) })

        val oatmeal = search("oatmeal")
        assertTrue("oatmeal -> Haferflocken: $oatmeal", oatmeal.any { it.contains("Haferflocken", ignoreCase = true) })

        val scrambled = search("scrambled eggs")
        assertTrue("scrambled eggs -> Rührei: $scrambled", scrambled.any { it.contains("Rührei", ignoreCase = true) })

        val blueberries = search("blueberries")
        assertTrue("blueberries -> Heidelbeeren: $blueberries", blueberries.any { it.contains("Heidelbeeren", ignoreCase = true) })

        val blaubeeren = search("blaubeeren")
        assertTrue("blaubeeren -> Heidelbeeren: $blaubeeren", blaubeeren.any { it.contains("Heidelbeeren", ignoreCase = true) })

        val kaese = search("kaese")
        assertTrue("kaese -> Käse: $kaese", kaese.any { it.contains("Käse", ignoreCase = true) || it.contains("käse", ignoreCase = true) })

        val semmel = search("semmel")
        assertTrue("semmel -> Brötchen: $semmel", semmel.any { it.contains("Brötchen", ignoreCase = true) })

        val oatsTypo = search("haferfloken")
        assertTrue("haferfloken (1-typo) -> Haferflocken: $oatsTypo", oatsTypo.any { it.contains("Haferflocken", ignoreCase = true) })
    }

    @Test
    fun `AddSubTab order matches Quick Add, Scanner, Suche, KI-Chat, Eigenes`() {
        assertEquals(
            listOf(
                AddSubTab.QUICK_ADD,
                AddSubTab.SCANNER,
                AddSubTab.SEARCH,
                AddSubTab.CHAT,
                AddSubTab.CUSTOM
            ),
            AddSubTab.entries.toList()
        )
        assertEquals(AddSubTab.QUICK_ADD, AddSubTab.fromName(null))
        assertEquals(AddSubTab.QUICK_ADD, AddSubTab.fromName("UNKNOWN"))
    }

    @Test
    fun `OpenFoodFacts parseServingInfo extracts accurate grams and German labels`() {
        assertEquals(45 to "1 Riegel (45 g)", OpenFoodFactsClient.parseServingInfo(45.0, "1 Riegel (45 g)"))
        assertEquals(250 to "250 ml", OpenFoodFactsClient.parseServingInfo(null, "250 ml"))
        assertEquals(43 to "1,5 oz", OpenFoodFactsClient.parseServingInfo(null, "1,5 oz"))
        assertEquals(30 to "Portion (30 g)", OpenFoodFactsClient.parseServingInfo(30.0, null))
        assertEquals(60 to "Packung (60 g)", OpenFoodFactsClient.parseServingInfo(null, null, productQuantity = 60.0))
        assertEquals(100 to "Portion", OpenFoodFactsClient.parseServingInfo(null, null))
    }
}
