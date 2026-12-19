package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.domain.model.AIChatMessage
import com.example.domain.model.ActivityEntry
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DailyGoals
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodProduct
import com.example.domain.model.ParsedFoodItem
import com.example.domain.model.SquadMember
import com.example.domain.model.UserSocialProfile
import com.squareup.moshi.Types

@Entity(
    tableName = "food_products",
    indices = [
        Index(value = ["is_favorite", "name"]),
        Index(value = ["barcode"]),
        Index(value = ["is_custom"])
    ]
)
data class FoodProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String?,
    val barcode: String?,
    @ColumnInfo(name = "kcal_per_100g") val kcalPer100g: Double,
    @ColumnInfo(name = "protein_per_100g") val proteinPer100g: Double,
    @ColumnInfo(name = "carbs_per_100g") val carbsPer100g: Double,
    @ColumnInfo(name = "fat_per_100g") val fatPer100g: Double,
    @ColumnInfo(name = "fiber_per_100g") val fiberPer100g: Double,
    @ColumnInfo(name = "default_serving_g") val defaultServingG: Int,
    @ColumnInfo(name = "serving_unit_label") val servingUnitLabel: String? = null,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(
    tableName = "diary_entries",
    foreignKeys = [
        ForeignKey(
            entity = FoodProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["date_key", "meal", "created_at"]),
        Index(value = ["product_id", "created_at"]),
        Index(value = ["is_demo"])
    ]
)
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_key") val dateKey: String,
    val meal: String,
    @ColumnInfo(name = "product_id") val productId: String?,
    val name: String,
    val brand: String?,
    val barcode: String?,
    val grams: Int,
    val kcal: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double,
    @ColumnInfo(name = "is_quick_add") val isQuickAdd: Boolean,
    @ColumnInfo(name = "is_custom_entry") val isCustomEntry: Boolean,
    @ColumnInfo(name = "is_demo") val isDemo: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(
    tableName = "body_measurements",
    indices = [
        Index(value = ["date_key", "created_at"]),
        Index(value = ["is_demo"])
    ]
)
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_key") val dateKey: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "height_cm") val heightCm: Double?,
    val note: String?,
    @ColumnInfo(name = "is_demo") val isDemo: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(
    tableName = "activity_entries",
    indices = [
        Index(value = ["date_key", "created_at"]),
        Index(value = ["is_demo"])
    ]
)
data class ActivityEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_key") val dateKey: String,
    val name: String,
    val category: String,
    @ColumnInfo(name = "duration_min") val durationMin: Int,
    @ColumnInfo(name = "kcal_burned") val kcalBurned: Int,
    @ColumnInfo(name = "is_demo") val isDemo: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(tableName = "daily_goals")
data class DailyGoalsEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "kcal_target") val kcalTarget: Int,
    @ColumnInfo(name = "protein_target") val proteinTarget: Int,
    @ColumnInfo(name = "carb_target") val carbTarget: Int = 220,
    @ColumnInfo(name = "fat_target") val fatTarget: Int = 70,
    @ColumnInfo(name = "fiber_target") val fiberTarget: Int = 30,
    @ColumnInfo(name = "height_cm") val heightCm: Double?,
    @ColumnInfo(name = "target_weight_kg") val targetWeightKg: Double?,
    @ColumnInfo(name = "age_years") val ageYears: Int? = 30,
    @ColumnInfo(name = "activity_level") val activityLevel: Double? = 1.35,
    @ColumnInfo(name = "bmr_sex_offset") val bmrSexOffset: Double? = -78.0
)

@Entity(tableName = "user_social_profile")
data class UserSocialProfileEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "display_name") val displayName: String
)

@Entity(
    tableName = "squad_members",
    indices = [Index(value = ["user_id"], unique = true)]
)
data class SquadMemberEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "user_id") val userId: String,
    val name: String,
    val code: String?,
    @ColumnInfo(name = "is_demo") val isDemo: Boolean,
    @ColumnInfo(name = "cheers_count") val cheersCount: Int
)

@Entity(
    tableName = "ai_chat_messages",
    indices = [Index(value = ["timestamp"])]
)
data class AIChatMessageEntity(
    @PrimaryKey val id: String,
    val text: String,
    val sender: String,
    val timestamp: Long,
    @ColumnInfo(name = "parsed_items") val parsedItems: List<ParsedFoodItem>?
)

class RoomConverters {
    private val listType = Types.newParameterizedType(List::class.java, ParsedFoodItem::class.java)
    private val adapter by lazy { GabelwurfMoshi.moshi.adapter<List<ParsedFoodItem>>(listType) }

    @TypeConverter
    fun fromParsedItems(items: List<ParsedFoodItem>?): String? =
        items?.let { adapter.toJson(it) }

    @TypeConverter
    fun toParsedItems(json: String?): List<ParsedFoodItem>? =
        json?.let { runCatching { adapter.fromJson(it) }.getOrNull() }
}

fun FoodProductEntity.toDomain() = FoodProduct(
    id = id,
    name = name,
    brand = brand,
    barcode = barcode,
    kcalPer100g = kcalPer100g,
    proteinPer100g = proteinPer100g,
    carbsPer100g = carbsPer100g,
    fatPer100g = fatPer100g,
    fiberPer100g = fiberPer100g,
    defaultServingG = defaultServingG,
    servingUnitLabel = servingUnitLabel,
    isCustom = isCustom,
    isFavorite = isFavorite,
    createdAt = createdAt
)

fun FoodProduct.toEntity() = FoodProductEntity(
    id = id,
    name = name,
    brand = brand,
    barcode = barcode,
    kcalPer100g = kcalPer100g,
    proteinPer100g = proteinPer100g,
    carbsPer100g = carbsPer100g,
    fatPer100g = fatPer100g,
    fiberPer100g = fiberPer100g,
    defaultServingG = defaultServingG,
    servingUnitLabel = servingUnitLabel,
    isCustom = isCustom,
    isFavorite = isFavorite,
    createdAt = createdAt
)

fun DiaryEntryEntity.toDomain() = DiaryEntry(
    id = id,
    dateKey = dateKey,
    meal = meal,
    productId = productId,
    name = name,
    brand = brand,
    barcode = barcode,
    grams = grams,
    kcal = kcal,
    protein = protein,
    carbs = carbs,
    fat = fat,
    fiber = fiber,
    isQuickAdd = isQuickAdd,
    isCustomEntry = isCustomEntry,
    isDemo = isDemo,
    createdAt = createdAt
)

fun DiaryEntry.toEntity() = DiaryEntryEntity(
    id = id,
    dateKey = dateKey,
    meal = meal,
    productId = productId,
    name = name,
    brand = brand,
    barcode = barcode,
    grams = grams,
    kcal = kcal,
    protein = protein,
    carbs = carbs,
    fat = fat,
    fiber = fiber,
    isQuickAdd = isQuickAdd,
    isCustomEntry = isCustomEntry,
    isDemo = isDemo,
    createdAt = createdAt
)

fun BodyMeasurementEntity.toDomain() = BodyMeasurement(
    id = id,
    dateKey = dateKey,
    weightKg = weightKg,
    heightCm = heightCm,
    note = note,
    isDemo = isDemo,
    createdAt = createdAt
)

fun BodyMeasurement.toEntity() = BodyMeasurementEntity(
    id = id,
    dateKey = dateKey,
    weightKg = weightKg,
    heightCm = heightCm,
    note = note,
    isDemo = isDemo,
    createdAt = createdAt
)

fun ActivityEntryEntity.toDomain() = ActivityEntry(
    id = id,
    dateKey = dateKey,
    name = name,
    category = category,
    durationMin = durationMin,
    kcalBurned = kcalBurned,
    isDemo = isDemo,
    createdAt = createdAt
)

fun ActivityEntry.toEntity() = ActivityEntryEntity(
    id = id,
    dateKey = dateKey,
    name = name,
    category = category,
    durationMin = durationMin,
    kcalBurned = kcalBurned,
    isDemo = isDemo,
    createdAt = createdAt
)

fun DailyGoalsEntity.toDomain() = DailyGoals(
    kcalTarget = kcalTarget,
    proteinTarget = proteinTarget,
    carbTarget = carbTarget,
    fatTarget = fatTarget,
    fiberTarget = fiberTarget,
    heightCm = heightCm,
    targetWeightKg = targetWeightKg,
    ageYears = ageYears,
    activityLevel = activityLevel,
    bmrSexOffset = bmrSexOffset
)

fun DailyGoals.toEntity() = DailyGoalsEntity(
    id = 1,
    kcalTarget = kcalTarget,
    proteinTarget = proteinTarget,
    carbTarget = carbTarget,
    fatTarget = fatTarget,
    fiberTarget = fiberTarget,
    heightCm = heightCm,
    targetWeightKg = targetWeightKg,
    ageYears = ageYears,
    activityLevel = activityLevel,
    bmrSexOffset = bmrSexOffset
)

fun UserSocialProfileEntity.toDomain() = UserSocialProfile(
    userId = userId,
    displayName = displayName
)

fun UserSocialProfile.toEntity() = UserSocialProfileEntity(
    id = 1,
    userId = userId,
    displayName = displayName
)

fun SquadMemberEntity.toDomain() = SquadMember(
    id = id,
    userId = userId,
    name = name,
    code = code,
    isDemo = isDemo,
    cheersCount = cheersCount
)

fun SquadMember.toEntity() = SquadMemberEntity(
    id = id,
    userId = userId,
    name = name,
    code = code,
    isDemo = isDemo,
    cheersCount = cheersCount
)

fun AIChatMessageEntity.toDomain() = AIChatMessage(
    id = id,
    text = text,
    sender = sender,
    timestamp = timestamp,
    parsedItems = parsedItems
)

fun AIChatMessage.toEntity() = AIChatMessageEntity(
    id = id,
    text = text,
    sender = sender,
    timestamp = timestamp,
    parsedItems = parsedItems
)
