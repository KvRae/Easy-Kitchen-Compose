package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.kvrae.easykitchen.domain.util.ingredientImageUrl

@Serializable
data class IngredientResponse(
    @SerialName("_id")
    val idResponse: String?,
    @SerialName("strDescription")
    val strDescription: String?,
    @SerialName("strIngredient")
    val strIngredient: String?,
)

@Serializable
data class IngredientApiResponse(
    val message: String? = null,
    val count: Int? = null,
    val data: List<IngredientResponse>? = null,
    val error: String? = null
)

@Serializable
data class IngredientErrorResponse(
    val message: String? = null,
    val error: String? = null
)

data class Ingredient(
    val id: String? = null,
    val name: String? = null,
    val description: String? = null,
    val image: String? = ingredientImageUrl(name)
)

fun IngredientResponse.asDto() =
    Ingredient(
        id = idResponse,
        name = strIngredient,
        description = strDescription
    )

