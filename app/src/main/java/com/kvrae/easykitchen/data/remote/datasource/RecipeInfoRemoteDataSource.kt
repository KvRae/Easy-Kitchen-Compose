package com.kvrae.easykitchen.data.remote.datasource

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import com.kvrae.easykitchen.utils.CHAT_API_KEY
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What we send Gemini about a recipe. */
data class RecipeInfoRequest(
    val name: String,
    val category: String?,
    val area: String?,
    val ingredients: List<String>,
    val measures: List<String>,
    val instructions: String?,
)

/** Gemini's JSON answer. All fields optional: anything missing or out of range is dropped. */
@Serializable
data class RecipeInfoDto(
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null,
    val totalMinutes: Int? = null,
    val difficulty: String? = null,
    val servings: Int? = null,
    val caloriesPerServing: Int? = null,
)

interface RecipeInfoRemoteDataSource {
    suspend fun estimate(request: RecipeInfoRequest): RecipeInfoDto
}

class RecipeInfoRemoteDataSourceImpl : RecipeInfoRemoteDataSource {
    private val tag = "RecipeInfoRemote"
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    private val model by lazy {
        if (CHAT_API_KEY.isBlank() || CHAT_API_KEY == "null" || CHAT_API_KEY == "YOUR_API_KEY_HERE") {
            throw IllegalStateException("Recipe info is not available right now.")
        }
        GenerativeModel(
            modelName = MODEL_NAME,
            apiKey = CHAT_API_KEY,
            // JSON mode + low temperature: short, deterministic, cheap answers.
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                temperature = 0.2f
                maxOutputTokens = 200
            },
            systemInstruction = content {
                text(
                    "You are a culinary analyst. Given a recipe, estimate realistic home-cook values. " +
                        "Reply ONLY with a JSON object with these integer fields: prepMinutes, cookMinutes, " +
                        "totalMinutes, servings, caloriesPerServing, and a string field difficulty that is " +
                        "exactly one of \"Easy\", \"Medium\" or \"Hard\". Include marinating, resting or " +
                        "rising time in totalMinutes."
                )
            }
        )
    }

    override suspend fun estimate(request: RecipeInfoRequest): RecipeInfoDto {
        val prompt = buildPrompt(request)
        val text = try {
            model.generateContent(prompt).text
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "Gemini request failed", e)
            throw Exception(
                if (e.message?.contains("quota", true) == true || e.message?.contains("rate", true) == true)
                    "Too many requests right now. Try again in a minute."
                else "Couldn't estimate recipe info. Check your connection."
            )
        }
        if (text.isNullOrBlank()) throw Exception("Couldn't estimate recipe info.")
        return parse(text)
    }

    internal fun parse(text: String): RecipeInfoDto {
        // Tolerate stray markdown fences even in JSON mode.
        val body = text.substringAfter('{', missingDelimiterValue = text).substringBeforeLast('}')
        return json.decodeFromString(RecipeInfoDto.serializer(), "{$body}")
    }

    companion object {
        const val MODEL_NAME = "gemini-2.5-flash-lite"
        /** Keeps the prompt (and token cost) small for very long recipes. */
        private const val MAX_INSTRUCTION_CHARS = 1500

        fun buildPrompt(request: RecipeInfoRequest): String = buildString {
            appendLine("Recipe: ${request.name}")
            request.category?.let { appendLine("Category: $it") }
            request.area?.let { appendLine("Cuisine: $it") }
            appendLine("Ingredients:")
            request.ingredients.forEachIndexed { i, ingredient ->
                val measure = request.measures.getOrNull(i)?.takeIf { it.isNotBlank() }
                appendLine("- ${listOfNotNull(measure, ingredient).joinToString(" ")}")
            }
            request.instructions?.takeIf { it.isNotBlank() }?.let {
                appendLine("Instructions:")
                appendLine(it.take(MAX_INSTRUCTION_CHARS))
            }
        }
    }
}
