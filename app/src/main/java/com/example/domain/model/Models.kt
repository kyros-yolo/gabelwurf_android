package com.example.domain.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

enum class MealType(val id: String, val labelDe: String) {
    FRUEHSTUECK("fruehstueck", "Frühstück"),
    MITTAGESSEN("mittagessen", "Mittagessen"),
    ABENDESSEN("abendessen", "Abendessen"),
    SNACKS("snacks", "Snacks");

    companion object {
        const val AUTO_MODE = "auto"

        fun fromId(id: String?): MealType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FRUEHSTUECK
    }
}

enum class ActivityCategory(val id: String, val labelDe: String) {
    KRAFTTRAINING("krafttraining", "Krafttraining"),
    LAUFEN("laufen", "Laufen"),
    RADFAHREN("radfahren", "Radfahren"),
    SCHWIMMEN("schwimmen", "Schwimmen"),
    YOGA("yoga", "Yoga"),
    ANDERS("anders", "Anders");

    companion object {
        fun fromId(id: String?): ActivityCategory =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ANDERS
    }
}

enum class ChatSender(val id: String) {
    USER("user"),
    AI("ai");

    companion object {
        fun fromId(id: String?): ChatSender =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AI
    }
}

enum class TrendDirection(val labelDe: String) {
    STEIGEND("Steigend"),
    FALLEND("Fallend"),
    STABIL("Stabil"),
    UNBEKANNT("Noch unklar")
}

enum class FoodFilterMode(val labelDe: String) {
    ALLE("Alle"),
    FAVORITEN("Favoriten"),
    ZULETZT("Zuletzt"),
    EIGENE("Eigene")
}

enum class AppThemeMode(val id: String, val labelDe: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Hell"),
    DARK("dark", "Dunkel");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SYSTEM
    }
}

@Immutable
@JsonClass(generateAdapter = true)
data class FoodProduct(
    val id: String,
    val name: String,
    val brand: String? = null,
    val barcode: String? = null,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int = 100,
    val servingUnitLabel: String? = null,
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@JsonClass(generateAdapter = true)
data class DiaryEntry(
    val id: String,
    val dateKey: String,
    val meal: String,
    val productId: String? = null,
    val name: String,
    val brand: String? = null,
    val barcode: String? = null,
    val grams: Int,
    val kcal: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double,
    val isQuickAdd: Boolean = false,
    val isCustomEntry: Boolean = false,
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@JsonClass(generateAdapter = true)
data class BodyMeasurement(
    val id: String,
    val dateKey: String,
    val weightKg: Double,
    val heightCm: Double? = null,
    val note: String? = null,
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@JsonClass(generateAdapter = true)
data class ActivityEntry(
    val id: String,
    val dateKey: String,
    val name: String,
    val category: String,
    val durationMin: Int,
    val kcalBurned: Int,
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@JsonClass(generateAdapter = true)
data class DailyGoals(
    val kcalTarget: Int = 2100,
    val proteinTarget: Int = 140,
    val carbTarget: Int = 220,
    val fatTarget: Int = 70,
    val fiberTarget: Int = 30,
    val heightCm: Double? = 176.0,
    val targetWeightKg: Double? = null,
    val ageYears: Int? = 30,
    val activityLevel: Double? = 1.35,
    val bmrSexOffset: Double? = -78.0
)

@Immutable
@JsonClass(generateAdapter = true)
data class AppPreferences(
    val defaultMealMode: String = MealType.AUTO_MODE,
    val compactDiary: Boolean = false,
    val showMacroPercentages: Boolean = true,
    val reducedMotion: Boolean = false,
    val themeMode: String = AppThemeMode.SYSTEM.id,
    val includeActivityInRing: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class UserSocialProfile(
    val userId: String,
    val displayName: String
)

@Immutable
@JsonClass(generateAdapter = true)
data class SquadMember(
    val id: String,
    val userId: String,
    val name: String,
    val code: String? = null,
    val isDemo: Boolean = false,
    val cheersCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class SharedMealItem(
    val name: String,
    val brand: String? = null,
    val grams: Int,
    val kcal: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double
)

@JsonClass(generateAdapter = true)
data class SharedMealBundle(
    val title: String,
    val authorName: String,
    val meal: String,
    val items: List<SharedMealItem>,
    val totalKcal: Int
)

@Immutable
@JsonClass(generateAdapter = true)
data class ParsedFoodItem(
    val id: String,
    val name: String,
    val grams: Int,
    val kcal: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double,
    val isImported: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class AIChatMessage(
    val id: String,
    val text: String,
    val sender: String,
    val timestamp: Long,
    val parsedItems: List<ParsedFoodItem>? = null
)

@JsonClass(generateAdapter = true)
data class BackupMergeState(
    val schemaVersion: Int = 3,
    val exportedAt: Long = System.currentTimeMillis(),
    val goals: DailyGoals,
    val products: List<FoodProduct>,
    val entries: List<DiaryEntry>,
    val bodyMeasurements: List<BodyMeasurement>,
    val activities: List<ActivityEntry>,
    val chatMessages: List<AIChatMessage>,
    val chatAutoAdd: Boolean,
    val socialProfile: UserSocialProfile? = null,
    val squadMembers: List<SquadMember>? = null,
    val preferences: AppPreferences? = null
)

@Immutable
data class ComputedMacros(
    val kcal: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double
)

@Immutable
data class MealSummary(
    val mealType: MealType,
    val entries: List<DiaryEntry>,
    val kcal: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double
)

@Immutable
data class DailySummary(
    val dateKey: String,
    val mealSummaries: Map<MealType, MealSummary>,
    val totalKcal: Int,
    val totalProtein: Double,
    val totalCarbs: Double,
    val totalFat: Double,
    val totalFiber: Double,
    val remainingKcal: Int,
    val effectiveKcalTarget: Int,
    val goalProgressRatio: Float,
    val isOverTarget: Boolean,
    val proteinPercent: Int,
    val carbsPercent: Int,
    val fatPercent: Int,
    val burnedKcal: Int,
    val activityMinutes: Int,
    val includesActivityInRing: Boolean
)

@Immutable
data class AdaptiveTdeeResult(
    val adaptiveTdee: Int,
    val weightChangeKg: Double,
    val trend: TrendDirection,
    val hasEnoughData: Boolean,
    val latestWeightKg: Double?
)

@Immutable
data class DayCaloriePoint(
    val dateKey: String,
    val labelShort: String,
    val kcal: Int,
    val burnedKcal: Int,
    val isToday: Boolean
)

@Immutable
data class SevenDayAnalytics(
    val avgKcal: Int,
    val avgProtein: Double,
    val streakDays: Int,
    val adherenceRatePercent: Int,
    val activeDaysCount: Int,
    val totalActivityMinutes: Int,
    val avgWeightKg: Double?,
    val dailyCaloriePoints: List<DayCaloriePoint> = emptyList()
)

@Immutable
@JsonClass(generateAdapter = true)
data class OcrNutritionResult(
    val name: String? = null,
    val kcalPer100g: Double = 0.0,
    val proteinPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
    val fatPer100g: Double = 0.0,
    val fiberPer100g: Double = 0.0,
    val defaultServingG: Int = 100
)

sealed interface DeepLinkPayload {
    data class SquadInvite(val userId: String, val name: String, val code: String?) : DeepLinkPayload
    data class MealShare(val bundle: SharedMealBundle) : DeepLinkPayload
}
