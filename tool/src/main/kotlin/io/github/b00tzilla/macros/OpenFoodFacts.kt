package io.github.b00tzilla.macros

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * What a barcode lookup found. [base] is the nutrition for one [unitLabel] (a serving when the
 * product lists one, otherwise 100 g). Anything missing is left for the user to fill in.
 */
data class FoodTemplate(
    val name: String = "",
    val base: Macros? = null,
    val unitLabel: String = "serving",
    val barcode: String? = null,
    val note: String? = null,
)

/**
 * Looks products up in Open Food Facts (https://world.openfoodfacts.org), a free, open
 * database. Only the scanned barcode is sent; no account or key is involved.
 */
class OpenFoodFacts {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) { requestTimeoutMillis = 10_000 }
    }

    suspend fun lookup(barcode: String): FoodTemplate {
        val response = try {
            client.get("https://world.openfoodfacts.org/api/v2/product/$barcode") {
                url.parameters.append(
                    "fields",
                    "product_name,brands,serving_size,serving_quantity,nutriments",
                )
                header(HttpHeaders.UserAgent, USER_AGENT)
            }
        } catch (e: Exception) {
            return FoodTemplate(barcode = barcode, note = "Couldn't reach Open Food Facts. Enter it by hand.")
        }
        if (!response.status.isSuccess()) {
            return FoodTemplate(barcode = barcode, note = "Not in Open Food Facts. Enter it by hand.")
        }
        val product = runCatching { response.body<ProductResponse>() }.getOrNull()?.product
            ?: return FoodTemplate(barcode = barcode, note = "Not in Open Food Facts. Enter it by hand.")
        return product.toTemplate(barcode)
    }

    fun close() = client.close()

    @Serializable
    private data class ProductResponse(val status: Int = 0, val product: Product? = null)

    @Serializable
    private data class Product(
        @SerialName("product_name") val productName: String? = null,
        val brands: String? = null,
        @SerialName("serving_size") val servingSize: String? = null,
        @SerialName("serving_quantity") val servingQuantity: JsonElement? = null,
        val nutriments: Map<String, JsonElement> = emptyMap(),
    ) {
        fun toTemplate(barcode: String): FoodTemplate {
            val name = listOfNotNull(
                brands?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() },
                productName?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" ")
            val perServing = macros("serving")
            val per100g = macros("100g")
            return when {
                perServing != null -> FoodTemplate(
                    name = name,
                    base = perServing,
                    unitLabel = servingSize?.takeIf { it.isNotBlank() }?.let { "serving ($it)" } ?: "serving",
                    barcode = barcode,
                )
                per100g != null -> FoodTemplate(name = name, base = per100g, unitLabel = "100 g", barcode = barcode)
                else -> FoodTemplate(name = name, barcode = barcode, note = "No nutrition data listed. Enter it by hand.")
            }
        }

        private fun macros(suffix: String): Macros? {
            val kcal = number("energy-kcal_$suffix") ?: number("energy_$suffix")?.let { it / KJ_PER_KCAL }
            kcal ?: return null
            return Macros(
                kcal = kcal,
                protein = number("proteins_$suffix") ?: 0.0,
                carbs = number("carbohydrates_$suffix") ?: 0.0,
                fat = number("fat_$suffix") ?: 0.0,
            )
        }

        private fun number(key: String): Double? =
            (nutriments[key] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
    }

    private companion object {
        const val KJ_PER_KCAL = 4.184
        // Open Food Facts asks clients to identify themselves.
        const val USER_AGENT = "LightMacros/0.1.0 (Light Phone III tool)"
    }
}
