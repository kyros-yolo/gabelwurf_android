package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodProductDao {
    @Query("SELECT * FROM food_products ORDER BY is_favorite DESC, name ASC")
    fun observeAll(): Flow<List<FoodProductEntity>>

    @Query("SELECT * FROM food_products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): FoodProductEntity?

    @Query("SELECT COUNT(*) FROM food_products")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: FoodProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<FoodProductEntity>)

    @Query("UPDATE food_products SET is_favorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("DELETE FROM food_products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM food_products WHERE is_custom = 0")
    suspend fun deleteSeedProducts()

    @Query("DELETE FROM food_products")
    suspend fun deleteAll()
}

@Dao
interface DiaryEntryDao {
    @Query("SELECT * FROM diary_entries ORDER BY date_key DESC, created_at ASC")
    fun observeAll(): Flow<List<DiaryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<DiaryEntryEntity>)

    @Update
    suspend fun update(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM diary_entries WHERE is_demo = 1")
    suspend fun deleteDemoEntries()

    @Query("DELETE FROM diary_entries")
    suspend fun deleteAll()
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY date_key DESC, created_at DESC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(measurement: BodyMeasurementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(measurements: List<BodyMeasurementEntity>)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM body_measurements WHERE is_demo = 1")
    suspend fun deleteDemoMeasurements()

    @Query("DELETE FROM body_measurements")
    suspend fun deleteAll()
}

@Dao
interface ActivityEntryDao {
    @Query("SELECT * FROM activity_entries ORDER BY date_key DESC, created_at ASC")
    fun observeAll(): Flow<List<ActivityEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(activity: ActivityEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(activities: List<ActivityEntryEntity>)

    @Query("DELETE FROM activity_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM activity_entries WHERE is_demo = 1")
    suspend fun deleteDemoActivities()

    @Query("DELETE FROM activity_entries")
    suspend fun deleteAll()
}

@Dao
interface DailyGoalsDao {
    @Query("SELECT * FROM daily_goals WHERE id = 1 LIMIT 1")
    fun observe(): Flow<DailyGoalsEntity?>

    @Query("SELECT * FROM daily_goals WHERE id = 1 LIMIT 1")
    suspend fun getOnce(): DailyGoalsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goals: DailyGoalsEntity)

    @Query("DELETE FROM daily_goals")
    suspend fun deleteAll()
}

@Dao
interface SocialDao {
    @Query("SELECT * FROM user_social_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<UserSocialProfileEntity?>

    @Query("SELECT * FROM user_social_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): UserSocialProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserSocialProfileEntity)

    @Query("SELECT * FROM squad_members ORDER BY cheers_count DESC, name ASC")
    fun observeMembers(): Flow<List<SquadMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMember(member: SquadMemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<SquadMemberEntity>)

    @Query("UPDATE squad_members SET cheers_count = cheers_count + 1 WHERE id = :memberId")
    suspend fun incrementCheers(memberId: String)

    @Query("DELETE FROM squad_members WHERE id = :memberId")
    suspend fun deleteMember(memberId: String)

    @Query("DELETE FROM squad_members WHERE is_demo = 1")
    suspend fun deleteDemoMembers()

    @Query("DELETE FROM squad_members")
    suspend fun deleteAllMembers()

    @Query("DELETE FROM user_social_profile")
    suspend fun deleteProfile()
}

@Dao
interface AIChatDao {
    @Query("SELECT * FROM ai_chat_messages ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<AIChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: AIChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<AIChatMessageEntity>)

    @Query("DELETE FROM ai_chat_messages")
    suspend fun deleteAll()
}

@Dao
interface MaintenanceDao {
    @Transaction
    suspend fun replaceAllFromBackup(
        foodDao: FoodProductDao,
        diaryDao: DiaryEntryDao,
        bodyDao: BodyMeasurementDao,
        activityDao: ActivityEntryDao,
        goalsDao: DailyGoalsDao,
        socialDao: SocialDao,
        chatDao: AIChatDao,
        products: List<FoodProductEntity>,
        entries: List<DiaryEntryEntity>,
        measurements: List<BodyMeasurementEntity>,
        activities: List<ActivityEntryEntity>,
        goals: DailyGoalsEntity,
        profile: UserSocialProfileEntity?,
        members: List<SquadMemberEntity>,
        chatMessages: List<AIChatMessageEntity>
    ) {
        diaryDao.deleteAll()
        foodDao.deleteAll()
        bodyDao.deleteAll()
        activityDao.deleteAll()
        goalsDao.deleteAll()
        socialDao.deleteAllMembers()
        socialDao.deleteProfile()
        chatDao.deleteAll()

        foodDao.upsertAll(products)
        diaryDao.upsertAll(entries)
        bodyDao.upsertAll(measurements)
        activityDao.upsertAll(activities)
        goalsDao.upsert(goals)
        if (profile != null) {
            socialDao.upsertProfile(profile)
        }
        socialDao.upsertMembers(members)
        chatDao.upsertAll(chatMessages)
    }

    @Transaction
    suspend fun resetAllUserData(
        foodDao: FoodProductDao,
        diaryDao: DiaryEntryDao,
        bodyDao: BodyMeasurementDao,
        activityDao: ActivityEntryDao,
        goalsDao: DailyGoalsDao,
        socialDao: SocialDao,
        chatDao: AIChatDao,
        seedProducts: List<FoodProductEntity>,
        defaultGoals: DailyGoalsEntity,
        newProfile: UserSocialProfileEntity
    ) {
        diaryDao.deleteAll()
        foodDao.deleteAll()
        bodyDao.deleteAll()
        activityDao.deleteAll()
        goalsDao.deleteAll()
        socialDao.deleteAllMembers()
        socialDao.deleteProfile()
        chatDao.deleteAll()

        foodDao.upsertAll(seedProducts)
        goalsDao.upsert(defaultGoals)
        socialDao.upsertProfile(newProfile)
    }
}
