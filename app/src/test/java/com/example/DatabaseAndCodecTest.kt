package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GabelwurfDatabase
import com.example.domain.logic.BundleCodec
import com.example.domain.model.DeepLinkPayload
import com.example.domain.model.UserSocialProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseAndCodecTest {

    @Test
    fun `BundleCodec accepts gabelwurf scheme and gabelwurf app host but rejects untrusted hosts`() {
        val profile = UserSocialProfile(userId = "usr_123456", displayName = "Anna")
        val inviteUrl = BundleCodec.encodeSquadInviteUrl(profile)

        val validCustomScheme = BundleCodec.parseDeepLinkOrCode(inviteUrl)
        assertTrue(validCustomScheme.isSuccess)
        val payload = validCustomScheme.getOrNull() as DeepLinkPayload.SquadInvite
        assertEquals("usr_123456", payload.userId)
        assertEquals("Anna", payload.name)

        val validHttps = BundleCodec.parseDeepLinkOrCode(
            inviteUrl.replace("gabelwurf://", "https://gabelwurf.app/")
        )
        assertTrue(validHttps.isSuccess)

        val rejectedHost = BundleCodec.parseDeepLinkOrCode(
            inviteUrl.replace("gabelwurf://", "https://evil.example/")
        )
        assertTrue("Untrusted host must be rejected", rejectedHost.isFailure)
    }

    @Test
    fun `MIGRATION_1_2 preserves existing rows and adds new default columns`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_v2.db"
        context.deleteDatabase(dbName)

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE food_products (
                                id TEXT NOT NULL PRIMARY KEY,
                                name TEXT NOT NULL,
                                brand TEXT,
                                barcode TEXT,
                                kcal_per_100g REAL NOT NULL,
                                protein_per_100g REAL NOT NULL,
                                carbs_per_100g REAL NOT NULL,
                                fat_per_100g REAL NOT NULL,
                                fiber_per_100g REAL NOT NULL,
                                default_serving_g INTEGER NOT NULL,
                                is_custom INTEGER NOT NULL,
                                is_favorite INTEGER NOT NULL,
                                created_at INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE daily_goals (
                                id INTEGER NOT NULL PRIMARY KEY,
                                kcal_target INTEGER NOT NULL,
                                protein_target INTEGER NOT NULL,
                                height_cm REAL,
                                target_weight_kg REAL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO food_products VALUES (
                                'legacy_1', 'Vollkornbrot', 'Bäcker', NULL, 215.0, 7.5, 40.0, 1.5, 6.5, 50, 1, 1, 1000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO daily_goals VALUES (1, 2250, 140, 180.0, 76.0)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val db = v1Helper.writableDatabase
        GabelwurfDatabase.MIGRATION_1_2.migrate(db)

        db.query("SELECT id, name, serving_unit_label FROM food_products WHERE id = 'legacy_1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Vollkornbrot", c.getString(1))
            assertTrue(c.isNull(2))
        }
        db.query(
            "SELECT kcal_target, protein_target, carb_target, fat_target, fiber_target, age_years, activity_level, bmr_sex_offset FROM daily_goals WHERE id = 1"
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(2250, c.getInt(0))
            assertEquals(140, c.getInt(1))
            assertEquals(220, c.getInt(2))
            assertEquals(70, c.getInt(3))
            assertEquals(30, c.getInt(4))
            assertEquals(30, c.getInt(5))
            assertEquals(1.35, c.getDouble(6), 0.001)
            assertEquals(-78.0, c.getDouble(7), 0.001)
        }

        db.close()
        v1Helper.close()
        context.deleteDatabase(dbName)
    }
}
