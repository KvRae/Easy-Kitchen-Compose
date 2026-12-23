package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class AiChatRequest(val message: String)

@Serializable
data class AiChatResponse(val reply: String, val remaining: Int, val limit: Int)

@Serializable
data class AiScanResponse(val items: List<AiScanItem> = emptyList())

@Serializable
data class AiScanItem(val name: String, val confidence: String? = null)

@Serializable
data class AiMealResponse(val dish: String = "", val items: List<AiMealItem> = emptyList())

@Serializable
data class AiMealItem(
    val name: String,
    val confidence: String? = null,
    val grams: Double = 0.0,
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fibre: Double = 0.0,
    val sugar: Double = 0.0,
)

@Serializable
data class AiLimitsResponse(val chat: AiQuotaDto)

@Serializable
data class AiQuotaDto(val remaining: Int, val limit: Int)

@Serializable
data class AiErrorResponse(val code: String? = null, val remaining: Int? = null, val limit: Int? = null)
