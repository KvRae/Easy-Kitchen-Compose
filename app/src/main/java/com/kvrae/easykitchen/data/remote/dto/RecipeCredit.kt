package com.kvrae.easykitchen.data.remote.dto

import kotlinx.serialization.Serializable

/** Who made a recipe and its photo, and under which licences. Their licences require showing this. */
@Serializable
data class RecipeCredit(
    /** The user who shared the recipe. Null for all the others. */
    val author: String? = null,
    val source: String? = null,
    val license: String? = null,
    val licenseUrl: String? = null,
    val changes: String? = null,
    val photoAuthor: String? = null,
    val photoLicense: String? = null,
    val photoLicenseUrl: String? = null,
    val photoPage: String? = null,
) {
    /** "Wikibooks Cookbook, CC BY-SA 4.0", or null when the source is unknown. */
    val recipeLine: String? get() = line(source, license)

    /** "Jane Doe, CC BY 2.0". A photo without a named author is credited to the recipe's source. */
    val photoLine: String? get() = line(photoAuthor?.takeIf { it.isNotBlank() } ?: source, photoLicense)

    private fun line(who: String?, license: String?): String? =
        who?.takeIf { it.isNotBlank() }?.let { listOfNotNull(it, license?.takeIf(String::isNotBlank)).joinToString(", ") }
}
