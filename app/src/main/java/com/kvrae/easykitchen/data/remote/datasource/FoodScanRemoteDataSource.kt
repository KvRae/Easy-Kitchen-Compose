package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import com.kvrae.easykitchen.domain.model.DetectedFood
import com.kvrae.easykitchen.domain.model.ScanConfidence
import com.kvrae.easykitchen.domain.model.ScanSource
import com.kvrae.easykitchen.utils.CHAT_API_KEY
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

interface FoodScanRemoteDataSource {
    /** Sends one JPEG to Gemini and returns the foods it reports. */
    suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood>
}

@Serializable
internal data class ScanResponseDto(val items: List<ScanItemDto> = emptyList())

@Serializable
internal data class ScanItemDto(val name: String = "", val confidence: String? = null)

class FoodScanRemoteDataSourceImpl : FoodScanRemoteDataSource {
    private val tag = "FoodScanRemote"

    private val model by lazy {
        if (CHAT_API_KEY.isBlank() || CHAT_API_KEY == "null" || CHAT_API_KEY == "YOUR_API_KEY_HERE") {
            throw IllegalStateException("Photo scanning is not available right now.")
        }
        GenerativeModel(
            modelName = RecipeInfoRemoteDataSourceImpl.MODEL_NAME,
            apiKey = CHAT_API_KEY,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                temperature = 0.1f
                maxOutputTokens = 800
            },
        )
    }

    override suspend fun scan(jpeg: ByteArray, source: ScanSource): List<DetectedFood> {
        val text = try {
            model.generateContent(
                content {
                    blob("image/jpeg", jpeg)
                    text(promptFor(source))
                }
            ).text
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "Scan request failed", e)
            throw Exception(
                when {
                    e.message?.contains("quota", true) == true || e.message?.contains("rate", true) == true ->
                        "Too many scans right now. Try again in a minute."
                    e.message?.contains("safety", true) == true || e.message?.contains("blocked", true) == true ->
                        "That photo couldn't be processed. Try another one."
                    else -> "Couldn't scan the photo. Check your connection and try again."
                }
            )
        }
        if (text.isNullOrBlank()) throw Exception("Couldn't read anything from the photo.")
        return parse(text)
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }
        private const val MAX_ITEMS = 40

        internal fun parse(text: String): List<DetectedFood> {
            val body = text.substringAfter('{', missingDelimiterValue = text).substringBeforeLast('}')
            return json.decodeFromString(ScanResponseDto.serializer(), "{$body}").items
                .filter { it.name.isNotBlank() }
                .take(MAX_ITEMS)
                .map { item ->
                    DetectedFood(
                        name = item.name.trim(),
                        confidence = when (item.confidence?.trim()?.lowercase()) {
                            "high" -> ScanConfidence.HIGH
                            "low" -> ScanConfidence.LOW
                            else -> ScanConfidence.MEDIUM
                        }
                    )
                }
        }

        private const val FORMAT =
            "Reply ONLY with JSON: {\"items\":[{\"name\":\"...\",\"confidence\":\"high|medium|low\"}]}. " +
                "Use short generic English grocery names as they appear in recipe ingredient lists " +
                "(e.g. \"Eggs\", \"Milk\", \"Cheddar Cheese\", \"Red Pepper\", \"Chicken Breast\"), no brand names, " +
                "no quantities, each food once, at most $MAX_ITEMS items. If you see no food, return {\"items\":[]}."

        internal fun promptFor(source: ScanSource): String = when (source) {
            ScanSource.FRIDGE ->
                "This is a photo of a fridge, cupboard or kitchen counter. List the distinct food ingredients " +
                    "you can see. Skip containers whose contents you can't identify, and non-food items. " +
                    "Use confidence \"low\" when you are guessing. " + FORMAT
            ScanSource.RECEIPT ->
                "This is a photo of a grocery receipt, possibly in a language other than English. List the " +
                    "food and drink items that were bought, turning abbreviated or foreign receipt lines into " +
                    "generic English grocery names (e.g. \"ORG BNLS CHKN BRST\" -> \"Chicken Breast\", " +
                    "\"LAIT DEMI-ECR\" -> \"Milk\"). Skip non-food lines (bags, cleaning products, toiletries), " +
                    "prices, discounts, totals and taxes. Use confidence \"low\" when an abbreviation is unclear. " +
                    FORMAT
        }
    }
}
