package com.example.domain.logic

import android.net.Uri
import android.util.Base64
import com.example.data.local.GabelwurfMoshi
import com.example.domain.model.DeepLinkPayload
import com.example.domain.model.DiaryEntry
import com.example.domain.model.MealType
import com.example.domain.model.SharedMealBundle
import com.example.domain.model.SharedMealItem
import com.example.domain.model.UserSocialProfile
import java.nio.charset.StandardCharsets
import java.util.UUID

object BundleCodec {
    private val bundleAdapter by lazy { GabelwurfMoshi.moshi.adapter(SharedMealBundle::class.java) }
    private val allowedHttpHosts = setOf("gabelwurf.app", "www.gabelwurf.app")
    private const val MAX_TOKEN_LENGTH = 32768
    private const val MAX_BUNDLE_ITEMS = 100

    fun buildMealBundle(
        title: String,
        authorName: String,
        meal: MealType,
        entries: List<DiaryEntry>
    ): SharedMealBundle {
        val items = entries.take(MAX_BUNDLE_ITEMS).map { e ->
            SharedMealItem(
                name = e.name.trim().take(120),
                brand = e.brand?.trim()?.take(80),
                grams = e.grams.coerceIn(0, 10_000),
                kcal = e.kcal.coerceIn(0, 20_000),
                protein = e.protein.coerceIn(0.0, 2_000.0),
                carbs = e.carbs.coerceIn(0.0, 2_000.0),
                fat = e.fat.coerceIn(0.0, 2_000.0),
                fiber = e.fiber.coerceIn(0.0, 1_000.0)
            )
        }
        return SharedMealBundle(
            title = title.trim().take(120),
            authorName = authorName.trim().take(60),
            meal = meal.id,
            items = items,
            totalKcal = items.sumOf { it.kcal }
        )
    }

    fun encodeMealBundleUrl(bundle: SharedMealBundle): String {
        val json = bundleAdapter.toJson(bundle)
        val token = Base64.encodeToString(
            json.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "gabelwurf://share/meal?token=$token"
    }

    fun decodeMealBundle(rawUrlOrToken: String): Result<SharedMealBundle> {
        return runCatching {
            val trimmed = rawUrlOrToken.trim()
            val token = if (trimmed.contains("://")) {
                val uri = Uri.parse(trimmed)
                validateAllowedUri(uri)
                uri.getQueryParameter("token")
                    ?: throw IllegalArgumentException("Kein Mahlzeiten-Token im Link gefunden.")
            } else {
                trimmed
            }
            require(token.length in 4..MAX_TOKEN_LENGTH) { "Geteilte Mahlzeit überschreitet die maximale Größe." }
            val bytes = Base64.decode(token, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val json = String(bytes, StandardCharsets.UTF_8)
            val rawBundle = bundleAdapter.fromJson(json)
                ?: throw IllegalArgumentException("Mahlzeiten-Paket konnte nicht gelesen werden.")
            val validItems = rawBundle.items
                .take(MAX_BUNDLE_ITEMS)
                .filter { it.name.isNotBlank() }
                .map { item ->
                    item.copy(
                        name = item.name.trim().take(120),
                        brand = item.brand?.trim()?.take(80),
                        grams = item.grams.coerceIn(0, 10_000),
                        kcal = item.kcal.coerceIn(0, 20_000),
                        protein = sanitizeMacro(item.protein, 2_000.0),
                        carbs = sanitizeMacro(item.carbs, 2_000.0),
                        fat = sanitizeMacro(item.fat, 2_000.0),
                        fiber = sanitizeMacro(item.fiber, 1_000.0)
                    )
                }
            require(rawBundle.title.isNotBlank() && validItems.isNotEmpty()) {
                "Mahlzeiten-Paket enthält keine gültigen Einträge."
            }
            rawBundle.copy(
                title = rawBundle.title.trim().take(120),
                authorName = rawBundle.authorName.trim().ifBlank { "Gabelwurf-Nutzer" }.take(60),
                meal = MealType.fromId(rawBundle.meal).id,
                items = validItems,
                totalKcal = validItems.sumOf { it.kcal }
            )
        }
    }

    fun importMealBundle(bundle: SharedMealBundle, todayDateKey: String): List<DiaryEntry> {
        val now = System.currentTimeMillis()
        return bundle.items.mapIndexed { idx, item ->
            DiaryEntry(
                id = UUID.randomUUID().toString(),
                dateKey = todayDateKey,
                meal = MealType.fromId(bundle.meal).id,
                productId = null,
                name = item.name,
                brand = item.brand,
                barcode = null,
                grams = item.grams.coerceAtLeast(0),
                kcal = item.kcal.coerceAtLeast(0),
                protein = item.protein.coerceAtLeast(0.0),
                carbs = item.carbs.coerceAtLeast(0.0),
                fat = item.fat.coerceAtLeast(0.0),
                fiber = item.fiber.coerceAtLeast(0.0),
                isQuickAdd = false,
                isCustomEntry = true,
                isDemo = false,
                createdAt = now + idx
            )
        }
    }

    fun personalInviteCode(profile: UserSocialProfile): String {
        val prefix = profile.userId.replace("-", "").take(6).uppercase()
        return "GW-$prefix"
    }

    fun encodeSquadInviteUrl(profile: UserSocialProfile): String {
        val code = personalInviteCode(profile)
        return Uri.Builder()
            .scheme("gabelwurf")
            .authority("invite")
            .appendQueryParameter("userId", profile.userId.trim().take(64))
            .appendQueryParameter("name", profile.displayName.trim().ifBlank { "Gabelwurf-Nutzer" }.take(60))
            .appendQueryParameter("code", code)
            .build()
            .toString()
    }

    fun parseDeepLinkOrCode(rawInput: String): Result<DeepLinkPayload> {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Bitte einen gültigen Link oder Code eingeben."))
        }

        if (trimmed.contains("://")) {
            return runCatching {
                val uri = Uri.parse(trimmed)
                validateAllowedUri(uri)
                val host = uri.host?.lowercase().orEmpty()
                val path = uri.path?.lowercase().orEmpty()
                when {
                    host == "invite" || path.contains("invite") -> {
                        val userId = uri.getQueryParameter("userId").orEmpty().trim().take(64)
                        val name = uri.getQueryParameter("name")?.trim().takeUnless { it.isNullOrBlank() }?.take(60)
                            ?: "Squad-Freund"
                        val code = uri.getQueryParameter("code")?.trim()?.take(24)
                        require(userId.isNotBlank()) { "Einladungslink enthält keine Nutzer-ID." }
                        DeepLinkPayload.SquadInvite(userId, name, code)
                    }
                    host == "share" || path.contains("meal") || uri.getQueryParameter("token") != null -> {
                        DeepLinkPayload.MealShare(decodeMealBundle(trimmed).getOrThrow())
                    }
                    else -> throw IllegalArgumentException("Unbekannter Gabelwurf-Link.")
                }
            }
        }

        // Support compact invite code like "GW-AB12CD" or "GW-AB12CD:Name"
        if (trimmed.startsWith("GW-", ignoreCase = true)) {
            val parts = trimmed.split(":", limit = 2)
            val code = parts[0].uppercase().take(24)
            require(code.length in 5..24) { "Ungültiger Einladungscode." }
            val name = parts.getOrNull(1)?.trim().takeUnless { it.isNullOrBlank() }?.take(60) ?: "Freund ($code)"
            return Result.success(
                DeepLinkPayload.SquadInvite(
                    userId = "code_${code.lowercase()}",
                    name = name,
                    code = code
                )
            )
        }

        // Fallback: try decoding as raw meal bundle token
        return decodeMealBundle(trimmed).map { DeepLinkPayload.MealShare(it) }
    }

    private fun validateAllowedUri(uri: Uri) {
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        when (scheme) {
            "gabelwurf" -> Unit
            "https", "http" -> require(host in allowedHttpHosts) {
                "Nicht unterstützte Link-Quelle."
            }
            else -> throw IllegalArgumentException("Nicht unterstütztes Link-Format.")
        }
    }

    private fun sanitizeMacro(value: Double, maxValue: Double): Double =
        if (value.isFinite()) value.coerceIn(0.0, maxValue) else 0.0
}
