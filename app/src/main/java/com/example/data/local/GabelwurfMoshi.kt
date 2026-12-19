package com.example.data.local

import com.squareup.moshi.Moshi

/**
 * Single shared Moshi instance backed purely by KSP-generated adapters (@JsonClass(generateAdapter = true)).
 * Avoids duplicate instances and Kotlin reflection overhead across the app.
 */
object GabelwurfMoshi {
    val moshi: Moshi by lazy {
        Moshi.Builder().build()
    }
}
