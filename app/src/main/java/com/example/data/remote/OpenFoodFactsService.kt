package com.example.data.remote

import com.example.data.local.GabelwurfMoshi
import com.example.domain.model.FoodProduct
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val OFF_PRODUCT_FIELDS =
    "code,product_name,product_name_de,brands,serving_size,serving_quantity,product_quantity,quantity,nutriments"

@JsonClass(generateAdapter = true)
data class OffNutriments(
    @Json(name = "energy-kcal_100g") val energyKcal100g: Double? = null,
    @Json(name = "energy-kcal") val energyKcalFallback: Double? = null,
    @Json(name = "proteins_100g") val proteins100g: Double? = null,
    @Json(name = "carbohydrates_100g") val carbs100g: Double? = null,
    @Json(name = "fat_100g") val fat100g: Double? = null,
    @Json(name = "fiber_100g") val fiber100g: Double? = null
)

@JsonClass(generateAdapter = true)
data class OffProductDto(
    @Json(name = "code") val code: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "product_name_de") val productNameDe: String? = null,
    @Json(name = "brands") val brands: String? = null,
    @Json(name = "serving_size") val servingSize: String? = null,
    @Json(name = "serving_quantity") val servingQuantity: Double? = null,
    @Json(name = "product_quantity") val productQuantity: Double? = null,
    @Json(name = "quantity") val quantity: String? = null,
    @Json(name = "nutriments") val nutriments: OffNutriments? = null
)

@JsonClass(generateAdapter = true)
data class OffSingleResponse(
    @Json(name = "status") val status: Int = 0,
    @Json(name = "product") val product: OffProductDto? = null
)

@JsonClass(generateAdapter = true)
data class OffSearchResponse(
    @Json(name = "products") val products: List<OffProductDto> = emptyList()
)

interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = OFF_PRODUCT_FIELDS
    ): OffSingleResponse

    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") searchTerms: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("lc") lc: String = "de",
        @Query("fields") fields: String = OFF_PRODUCT_FIELDS
    ): OffSearchResponse
}

class OpenFoodFactsClient {
    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "GabelwurfAndroid/1.0 (Datenschutzfreundlicher Kalorien-Tracker)")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    private val api: OpenFoodFactsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(GabelwurfMoshi.moshi))
            .build()
            .create(OpenFoodFactsApi::class.java)
    }

    suspend fun findByBarcode(barcode: String): Result<FoodProduct?> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = barcode.trim()
            if (clean.isEmpty()) return@runCatching null

            val candidates = buildList {
                add(clean)
                if (clean.length == 12 && clean.all { it.isDigit() }) add("0$clean")
                if (clean.length == 13 && clean.startsWith("0") && clean.all { it.isDigit() }) add(clean.substring(1))
            }

            var lastError: Throwable? = null
            for (candidate in candidates) {
                try {
                    val resp = api.getProductByBarcode(candidate)
                    if (resp.status == 1 && resp.product != null) {
                        val product = resp.product.toFoodProduct(fallbackBarcode = clean)
                        if (product != null) return@runCatching product
                    }
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            if (lastError != null && candidates.size == 1) throw lastError
            null
        }
    }

    suspend fun search(query: String): Result<List<FoodProduct>> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = api.searchProducts(searchTerms = query.trim())
            resp.products.mapNotNull { it.toFoodProduct(fallbackBarcode = null) }
        }
    }

    private fun OffProductDto.toFoodProduct(fallbackBarcode: String?): FoodProduct? {
        val title = productNameDe?.takeIf { it.isNotBlank() }
            ?: productName?.takeIf { it.isNotBlank() }
            ?: return null
        val n = nutriments ?: return null
        val kcal = n.energyKcal100g ?: n.energyKcalFallback ?: 0.0
        val (servingG, servingLabel) = parseServingInfo(
            servingQuantity = servingQuantity,
            servingSize = servingSize,
            productQuantity = productQuantity,
            rawQuantity = quantity
        )
        return FoodProduct(
            id = "off_${code ?: UUID.randomUUID()}",
            name = title.trim(),
            brand = brands?.split(",")?.firstOrNull()?.trim()?.takeIf { it.isNotBlank() },
            barcode = code?.takeIf { it.isNotBlank() } ?: fallbackBarcode,
            kcalPer100g = kcal.takeIf { it.isFinite() }?.coerceIn(0.0, 2000.0) ?: 0.0,
            proteinPer100g = (n.proteins100g ?: 0.0).takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0,
            carbsPer100g = (n.carbs100g ?: 0.0).takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0,
            fatPer100g = (n.fat100g ?: 0.0).takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0,
            fiberPer100g = (n.fiber100g ?: 0.0).takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0,
            defaultServingG = servingG,
            servingUnitLabel = servingLabel,
            isCustom = true,
            isFavorite = false,
            createdAt = System.currentTimeMillis()
        )
    }

    companion object {
        private val GRAMS_OR_ML_REGEX = Regex("""(\d+(?:[.,]\d+)?)\s*(g|gr|gramm|ml|cl|dl|l|oz)\b""", RegexOption.IGNORE_CASE)
        private val LEADING_NUMBER_REGEX = Regex("""^\s*(\d+(?:[.,]\d+)?)""")

        internal fun parseServingInfo(
            servingQuantity: Double?,
            servingSize: String?,
            productQuantity: Double? = null,
            rawQuantity: String? = null
        ): Pair<Int, String> {
            val cleanedLabel = servingSize
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.replace(Regex("""\s+"""), " ")

            val parsedFromServingQty = servingQuantity
                ?.takeIf { it.isFinite() && it > 0.0 }
                ?.roundToInt()
                ?.takeIf { it in 5..1500 }

            val parsedFromServingStr = cleanedLabel?.let { extractGramsFromText(it) }
            val parsedFromProductQty = productQuantity
                ?.takeIf { it.isFinite() && it in 5.0..600.0 }
                ?.roundToInt()
            val parsedFromRawQty = rawQuantity
                ?.let { extractGramsFromText(it) }
                ?.takeIf { it in 5..600 }

            val servingG = parsedFromServingQty
                ?: parsedFromServingStr
                ?: parsedFromProductQty
                ?: parsedFromRawQty
                ?: 100

            val label = when {
                cleanedLabel != null -> cleanedLabel
                parsedFromServingQty != null -> "Portion ($parsedFromServingQty g)"
                parsedFromProductQty != null -> "Packung ($parsedFromProductQty g)"
                else -> "Portion"
            }

            return servingG to label
        }

        private fun extractGramsFromText(text: String): Int? {
            val match = GRAMS_OR_ML_REGEX.find(text)
            if (match != null) {
                val rawNum = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
                val unit = match.groupValues[2].lowercase()
                val grams = when (unit) {
                    "l" -> rawNum * 1000.0
                    "dl" -> rawNum * 100.0
                    "cl" -> rawNum * 10.0
                    "oz" -> rawNum * 28.3495
                    else -> rawNum
                }
                return grams.roundToInt().takeIf { it in 5..1500 }
            }
            val numOnly = LEADING_NUMBER_REGEX.find(text)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
            return numOnly?.roundToInt()?.takeIf { it in 5..1500 }
        }
    }
}
