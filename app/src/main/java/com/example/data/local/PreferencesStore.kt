package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppPreferences
import com.example.domain.model.AppThemeMode
import com.example.domain.model.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.gabelwurfDataStore: DataStore<Preferences> by preferencesDataStore(name = "gabelwurf_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DEFAULT_MEAL_MODE = stringPreferencesKey("pref_default_meal_mode")
        val COMPACT_DIARY = booleanPreferencesKey("pref_compact_diary")
        val SHOW_MACRO_PERCENTAGES = booleanPreferencesKey("pref_show_macro_percentages")
        val REDUCED_MOTION = booleanPreferencesKey("pref_reduced_motion")
        val THEME_MODE = stringPreferencesKey("pref_theme_mode")
        val INCLUDE_ACTIVITY_IN_RING = booleanPreferencesKey("pref_include_activity_in_ring")
        val CHAT_AUTO_ADD = booleanPreferencesKey("pref_chat_auto_add")
        val SEED_VERSION = intPreferencesKey("meta_seed_version")
        val ENCRYPTED_GEMINI_KEY = stringPreferencesKey("secret_gemini_api_key_enc")
    }

    @Volatile
    private var cachedCipherPair: Pair<String, String?>? = null

    val preferencesFlow: Flow<AppPreferences> = context.gabelwurfDataStore.data.map { prefs ->
        AppPreferences(
            defaultMealMode = prefs[Keys.DEFAULT_MEAL_MODE] ?: MealType.AUTO_MODE,
            compactDiary = prefs[Keys.COMPACT_DIARY] ?: false,
            showMacroPercentages = prefs[Keys.SHOW_MACRO_PERCENTAGES] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            themeMode = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.id,
            includeActivityInRing = prefs[Keys.INCLUDE_ACTIVITY_IN_RING] ?: false
        )
    }.distinctUntilChanged()

    val chatAutoAddFlow: Flow<Boolean> = context.gabelwurfDataStore.data.map { prefs ->
        prefs[Keys.CHAT_AUTO_ADD] ?: false
    }.distinctUntilChanged()

    val apiKeyFlow: Flow<String?> = context.gabelwurfDataStore.data
        .map { prefs -> prefs[Keys.ENCRYPTED_GEMINI_KEY] }
        .distinctUntilChanged()
        .map { encoded ->
            if (encoded == null) {
                cachedCipherPair = null
                null
            } else {
                val cached = cachedCipherPair
                if (cached != null && cached.first == encoded) {
                    cached.second
                } else {
                    val decrypted = decryptSecret(encoded)?.takeIf { it.isNotBlank() }
                    cachedCipherPair = encoded to decrypted
                    decrypted
                }
            }
        }
        .flowOn(Dispatchers.IO)

    suspend fun updatePreferences(preferences: AppPreferences) {
        context.gabelwurfDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_MEAL_MODE] = preferences.defaultMealMode
            prefs[Keys.COMPACT_DIARY] = preferences.compactDiary
            prefs[Keys.SHOW_MACRO_PERCENTAGES] = preferences.showMacroPercentages
            prefs[Keys.REDUCED_MOTION] = preferences.reducedMotion
            prefs[Keys.THEME_MODE] = preferences.themeMode
            prefs[Keys.INCLUDE_ACTIVITY_IN_RING] = preferences.includeActivityInRing
        }
    }

    suspend fun setChatAutoAdd(enabled: Boolean) {
        context.gabelwurfDataStore.edit { prefs ->
            prefs[Keys.CHAT_AUTO_ADD] = enabled
        }
    }

    suspend fun getSeedVersion(): Int =
        context.gabelwurfDataStore.data.first()[Keys.SEED_VERSION] ?: 0

    suspend fun setSeedVersion(version: Int) {
        context.gabelwurfDataStore.edit { prefs ->
            prefs[Keys.SEED_VERSION] = version
        }
    }

    /**
     * Encrypts and stores the Gemini API key using Android Keystore AES/GCM.
     * Never falls back to plaintext/Base64 encoding; returns Result.failure if encryption fails.
     */
    suspend fun saveGeminiApiKey(rawKey: String): Result<Unit> = runCatching {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearGeminiApiKey()
            return@runCatching
        }
        val encrypted = encryptSecretStrict(trimmed)
        context.gabelwurfDataStore.edit { prefs ->
            cachedCipherPair = encrypted to trimmed
            prefs[Keys.ENCRYPTED_GEMINI_KEY] = encrypted
        }
    }

    suspend fun clearGeminiApiKey() {
        context.gabelwurfDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_GEMINI_KEY)
            cachedCipherPair = null
        }
    }

    suspend fun resetAllForFactoryReset(seedVersion: Int) {
        context.gabelwurfDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.SEED_VERSION] = seedVersion
        }
        cachedCipherPair = null
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptSecretStrict(plainText: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        require(iv.size == 12) { "Unerwartete IV-Länge bei AES-GCM." }
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptSecret(encoded: String): String? {
        return runCatching {
            val payload = if (encoded.startsWith(ENCRYPTED_PREFIX)) {
                encoded.removePrefix(ENCRYPTED_PREFIX)
            } else {
                // Legacy format check: only accept valid 12-byte GCM IV payloads, reject plaintext
                encoded
            }
            val combined = Base64.decode(payload, Base64.NO_WRAP)
            if (combined.size <= 14 || combined[0].toInt() != 12) {
                return null
            }
            val ivLen = combined[0].toInt()
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "gabelwurf_api_key_aes"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ENCRYPTED_PREFIX = "enc_v2:"
    }
}
