package com.example.data.local

import com.example.domain.model.AIChatMessage
import com.example.domain.model.ActivityEntry
import com.example.domain.model.AppPreferences
import com.example.domain.model.BackupMergeState
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DailyGoals
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodProduct
import com.example.domain.model.SquadMember
import com.example.domain.model.UserSocialProfile
import com.example.domain.util.DateUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class GabelwurfRepository(
    private val db: GabelwurfDatabase,
    private val preferencesStore: PreferencesStore
) {
    private val backupAdapter by lazy {
        GabelwurfMoshi.moshi.adapter(BackupMergeState::class.java).indent("  ")
    }

    val productsFlow: Flow<List<FoodProduct>> =
        db.foodProductDao().observeAll()
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val diaryEntriesFlow: Flow<List<DiaryEntry>> =
        db.diaryEntryDao().observeAll()
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val bodyMeasurementsFlow: Flow<List<BodyMeasurement>> =
        db.bodyMeasurementDao().observeAll()
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val activitiesFlow: Flow<List<ActivityEntry>> =
        db.activityEntryDao().observeAll()
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val goalsFlow: Flow<DailyGoals> =
        db.dailyGoalsDao().observe()
            .map { it?.toDomain() ?: DailyGoals() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val socialProfileFlow: Flow<UserSocialProfile?> =
        db.socialDao().observeProfile()
            .map { it?.toDomain() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val squadMembersFlow: Flow<List<SquadMember>> =
        db.socialDao().observeMembers()
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val chatMessagesFlow: Flow<List<AIChatMessage>> =
        db.aiChatDao().observeAll()
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    val preferencesFlow: Flow<AppPreferences> = preferencesStore.preferencesFlow.distinctUntilChanged()
    val chatAutoAddFlow: Flow<Boolean> = preferencesStore.chatAutoAddFlow.distinctUntilChanged()
    val apiKeyFlow: Flow<String?> = preferencesStore.apiKeyFlow.distinctUntilChanged()

    suspend fun initializeIfNeeded() = withContext(Dispatchers.IO) {
        val foodDao = db.foodProductDao()
        val currentSeedVer = preferencesStore.getSeedVersion()
        if (currentSeedVer < SeedDataProvider.SEED_VERSION || foodDao.countAll() == 0) {
            val rawFavIds = productsFlow.first().filter { it.isFavorite }.map { it.id }.toSet()
            val shouldClearLegacyDefaults = currentSeedVer in 1 until 4 &&
                rawFavIds == SeedDataProvider.LEGACY_DEFAULT_FAVORITE_IDS
            val existingFavIds = if (shouldClearLegacyDefaults) emptySet() else rawFavIds
            val seedEntities = SeedDataProvider.createSeedFoods().map { food ->
                val keepFav = if (existingFavIds.isNotEmpty()) food.id in existingFavIds else food.isFavorite
                food.copy(isFavorite = keepFav).toEntity()
            }
            foodDao.upsertAll(seedEntities)
            preferencesStore.setSeedVersion(SeedDataProvider.SEED_VERSION)
        }
        if (db.dailyGoalsDao().getOnce() == null) {
            db.dailyGoalsDao().upsert(DailyGoals().toEntity())
        }
        if (db.socialDao().getProfileOnce() == null) {
            db.socialDao().upsertProfile(
                UserSocialProfile(
                    userId = UUID.randomUUID().toString(),
                    displayName = "Du"
                ).toEntity()
            )
        }
    }

    suspend fun upsertProduct(product: FoodProduct) = withContext(Dispatchers.IO) {
        db.foodProductDao().upsert(product.toEntity())
    }

    suspend fun deleteProduct(id: String) = withContext(Dispatchers.IO) {
        db.foodProductDao().deleteById(id)
    }

    suspend fun findProductByBarcode(barcode: String): FoodProduct? = withContext(Dispatchers.IO) {
        db.foodProductDao().findByBarcode(barcode)?.toDomain()
    }

    suspend fun toggleFavorite(id: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        db.foodProductDao().setFavorite(id, isFavorite)
    }

    suspend fun upsertDiaryEntry(entry: DiaryEntry) = withContext(Dispatchers.IO) {
        db.diaryEntryDao().upsert(entry.toEntity())
    }

    suspend fun upsertDiaryEntries(entries: List<DiaryEntry>) = withContext(Dispatchers.IO) {
        db.diaryEntryDao().upsertAll(entries.map { it.toEntity() })
    }

    suspend fun deleteDiaryEntry(id: String) = withContext(Dispatchers.IO) {
        db.diaryEntryDao().deleteById(id)
    }

    suspend fun upsertBodyMeasurement(measurement: BodyMeasurement) = withContext(Dispatchers.IO) {
        db.bodyMeasurementDao().upsert(measurement.toEntity())
    }

    suspend fun deleteBodyMeasurement(id: String) = withContext(Dispatchers.IO) {
        db.bodyMeasurementDao().deleteById(id)
    }

    suspend fun upsertActivity(activity: ActivityEntry) = withContext(Dispatchers.IO) {
        db.activityEntryDao().upsert(activity.toEntity())
    }

    suspend fun deleteActivity(id: String) = withContext(Dispatchers.IO) {
        db.activityEntryDao().deleteById(id)
    }

    suspend fun saveGoals(goals: DailyGoals) = withContext(Dispatchers.IO) {
        db.dailyGoalsDao().upsert(goals.toEntity())
    }

    suspend fun updatePreferences(preferences: AppPreferences) =
        preferencesStore.updatePreferences(preferences)

    suspend fun setChatAutoAdd(enabled: Boolean) =
        preferencesStore.setChatAutoAdd(enabled)

    suspend fun saveGeminiApiKey(key: String): Result<Unit> =
        preferencesStore.saveGeminiApiKey(key)

    suspend fun clearGeminiApiKey() =
        preferencesStore.clearGeminiApiKey()

    suspend fun getSocialProfileOnce(): UserSocialProfile? = withContext(Dispatchers.IO) {
        db.socialDao().getProfileOnce()?.toDomain()
    }

    suspend fun updateSocialDisplayName(displayName: String) = withContext(Dispatchers.IO) {
        val current = db.socialDao().getProfileOnce()?.toDomain()
            ?: UserSocialProfile(UUID.randomUUID().toString(), displayName)
        db.socialDao().upsertProfile(current.copy(displayName = displayName).toEntity())
    }

    suspend fun addSquadMember(member: SquadMember): Boolean = withContext(Dispatchers.IO) {
        val rowId = db.socialDao().insertMember(member.toEntity())
        rowId != -1L
    }

    suspend fun cheerMember(memberId: String) = withContext(Dispatchers.IO) {
        db.socialDao().incrementCheers(memberId)
    }

    suspend fun removeSquadMember(memberId: String) = withContext(Dispatchers.IO) {
        db.socialDao().deleteMember(memberId)
    }

    suspend fun upsertChatMessage(message: AIChatMessage) = withContext(Dispatchers.IO) {
        db.aiChatDao().upsert(message.toEntity())
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        db.aiChatDao().deleteAll()
    }

    suspend fun resetSeedFoods() = withContext(Dispatchers.IO) {
        db.foodProductDao().deleteSeedProducts()
        db.foodProductDao().upsertAll(SeedDataProvider.createSeedFoods().map { it.toEntity() })
    }

    suspend fun createDemoWeek() = withContext(Dispatchers.IO) {
        deleteDemoData()
        val demo = SeedDataProvider.createDemoWeek()
        db.diaryEntryDao().upsertAll(demo.entries.map { it.toEntity() })
        db.bodyMeasurementDao().upsertAll(demo.measurements.map { it.toEntity() })
        db.activityEntryDao().upsertAll(demo.activities.map { it.toEntity() })
        demo.squadMembers.forEach { db.socialDao().insertMember(it.toEntity()) }
    }

    suspend fun deleteDemoData() = withContext(Dispatchers.IO) {
        db.diaryEntryDao().deleteDemoEntries()
        db.bodyMeasurementDao().deleteDemoMeasurements()
        db.activityEntryDao().deleteDemoActivities()
        db.socialDao().deleteDemoMembers()
    }

    suspend fun resetAllUserData() = withContext(Dispatchers.IO) {
        val freshProfile = UserSocialProfile(
            userId = UUID.randomUUID().toString(),
            displayName = "Du"
        )
        db.maintenanceDao().resetAllUserData(
            foodDao = db.foodProductDao(),
            diaryDao = db.diaryEntryDao(),
            bodyDao = db.bodyMeasurementDao(),
            activityDao = db.activityEntryDao(),
            goalsDao = db.dailyGoalsDao(),
            socialDao = db.socialDao(),
            chatDao = db.aiChatDao(),
            seedProducts = SeedDataProvider.createSeedFoods().map { it.toEntity() },
            defaultGoals = DailyGoals().toEntity(),
            newProfile = freshProfile.toEntity()
        )
        preferencesStore.resetAllForFactoryReset(SeedDataProvider.SEED_VERSION)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val snapshot = BackupMergeState(
            schemaVersion = 3,
            exportedAt = System.currentTimeMillis(),
            goals = goalsFlow.first(),
            products = productsFlow.first(),
            entries = diaryEntriesFlow.first(),
            bodyMeasurements = bodyMeasurementsFlow.first(),
            activities = activitiesFlow.first(),
            chatMessages = chatMessagesFlow.first(),
            chatAutoAdd = chatAutoAddFlow.first(),
            socialProfile = socialProfileFlow.first(),
            squadMembers = squadMembersFlow.first(),
            preferences = preferencesFlow.first()
        )
        backupAdapter.toJson(snapshot)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(rawJson.length <= MAX_BACKUP_JSON_CHARS) {
                "Die Backup-Datei ist zu groß (max. 10 MB)."
            }
            val state = backupAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Ungültiges Backup-Format.")
            require(state.schemaVersion in 1..SUPPORTED_BACKUP_SCHEMA) {
                "Nicht unterstützte Backup-Version (${state.schemaVersion})."
            }
            val validProducts = state.products
                .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                .map { p ->
                    p.copy(
                        kcalPer100g = p.kcalPer100g.coerceIn(0.0, 2000.0),
                        proteinPer100g = p.proteinPer100g.coerceIn(0.0, 100.0),
                        carbsPer100g = p.carbsPer100g.coerceIn(0.0, 100.0),
                        fatPer100g = p.fatPer100g.coerceIn(0.0, 100.0),
                        fiberPer100g = p.fiberPer100g.coerceIn(0.0, 100.0),
                        defaultServingG = p.defaultServingG.coerceIn(1, 5000)
                    )
                }
            val validProductIds = validProducts.map { it.id }.toSet()
            val validEntries = state.entries
                .filter { it.id.isNotBlank() && it.name.isNotBlank() && DateUtil.isValidDateKey(it.dateKey) }
                .map { e ->
                    e.copy(
                        productId = e.productId?.takeIf { it in validProductIds },
                        grams = e.grams.coerceIn(0, 20_000),
                        kcal = e.kcal.coerceIn(0, 30_000),
                        protein = e.protein.coerceIn(0.0, 2000.0),
                        carbs = e.carbs.coerceIn(0.0, 2000.0),
                        fat = e.fat.coerceIn(0.0, 2000.0),
                        fiber = e.fiber.coerceIn(0.0, 1000.0)
                    )
                }
            val validMeasurements = state.bodyMeasurements
                .filter { it.id.isNotBlank() && DateUtil.isValidDateKey(it.dateKey) && it.weightKg in 20.0..400.0 }
            val validActivities = state.activities
                .filter { it.id.isNotBlank() && DateUtil.isValidDateKey(it.dateKey) }
                .map { a ->
                    a.copy(
                        durationMin = a.durationMin.coerceIn(1, 1440),
                        kcalBurned = a.kcalBurned.coerceIn(0, 15_000)
                    )
                }
            val safeGoals = state.goals.copy(
                kcalTarget = state.goals.kcalTarget.coerceIn(500, 12_000),
                proteinTarget = state.goals.proteinTarget.coerceIn(10, 600),
                carbTarget = state.goals.carbTarget.coerceIn(0, 1500),
                fatTarget = state.goals.fatTarget.coerceIn(10, 500),
                fiberTarget = state.goals.fiberTarget.coerceIn(5, 200)
            )
            val safeProfile = state.socialProfile ?: UserSocialProfile(
                userId = UUID.randomUUID().toString(),
                displayName = "Du"
            )

            db.maintenanceDao().replaceAllFromBackup(
                foodDao = db.foodProductDao(),
                diaryDao = db.diaryEntryDao(),
                bodyDao = db.bodyMeasurementDao(),
                activityDao = db.activityEntryDao(),
                goalsDao = db.dailyGoalsDao(),
                socialDao = db.socialDao(),
                chatDao = db.aiChatDao(),
                products = validProducts.map { it.toEntity() },
                entries = validEntries.map { it.toEntity() },
                measurements = validMeasurements.map { it.toEntity() },
                activities = validActivities.map { it.toEntity() },
                goals = safeGoals.toEntity(),
                profile = safeProfile.toEntity(),
                members = state.squadMembers.orEmpty().map { it.toEntity() },
                chatMessages = state.chatMessages.map { it.toEntity() }
            )
            state.preferences?.let { preferencesStore.updatePreferences(it) }
            preferencesStore.setChatAutoAdd(state.chatAutoAdd)
            validEntries.size
        }
    }

    companion object {
        private const val SUPPORTED_BACKUP_SCHEMA = 3
        private const val MAX_BACKUP_JSON_CHARS = 10 * 1024 * 1024
    }
}
