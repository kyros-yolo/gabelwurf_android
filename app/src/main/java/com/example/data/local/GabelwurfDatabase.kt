package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FoodProductEntity::class,
        DiaryEntryEntity::class,
        BodyMeasurementEntity::class,
        ActivityEntryEntity::class,
        DailyGoalsEntity::class,
        UserSocialProfileEntity::class,
        SquadMemberEntity::class,
        AIChatMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class GabelwurfDatabase : RoomDatabase() {
    abstract fun foodProductDao(): FoodProductDao
    abstract fun diaryEntryDao(): DiaryEntryDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun activityEntryDao(): ActivityEntryDao
    abstract fun dailyGoalsDao(): DailyGoalsDao
    abstract fun socialDao(): SocialDao
    abstract fun aiChatDao(): AIChatDao
    abstract fun maintenanceDao(): MaintenanceDao

    companion object {
        @Volatile
        private var INSTANCE: GabelwurfDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_products ADD COLUMN serving_unit_label TEXT")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN carb_target INTEGER NOT NULL DEFAULT 220")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN fat_target INTEGER NOT NULL DEFAULT 70")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN fiber_target INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN age_years INTEGER DEFAULT 30")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN activity_level REAL DEFAULT 1.35")
                db.execSQL("ALTER TABLE daily_goals ADD COLUMN bmr_sex_offset REAL DEFAULT -78.0")
            }
        }

        fun getInstance(context: Context): GabelwurfDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GabelwurfDatabase::class.java,
                    "gabelwurf_v2.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
