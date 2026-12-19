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
    @Json(name = "serving_quantity") val servingQuantity: Double? = null,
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
    suspend fun getProductByBarcode(@Path("barcode") barcode: String): OffSingleResponse

    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") searchTerms: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("lc") lc: String = "de"
    ): OffSearchResponse
}

class OpenFoodFactsClient {
    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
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
            val resp = api.getProductByBarcode(barcode.trim())
            if (resp.status == 1 && resp.product != null) {
                resp.product.toFoodProduct(fallbackBarcode = barcode.trim())
            } else {
                null
            }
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
            defaultServingG = servingQuantity?.toInt()?.takeIf { it in 5..1000 } ?: 100,
            servingUnitLabel = "Portion",
            isCustom = true,
            isFavorite = false,
            createdAt = System.currentTimeMillis()
        )
    }
}
