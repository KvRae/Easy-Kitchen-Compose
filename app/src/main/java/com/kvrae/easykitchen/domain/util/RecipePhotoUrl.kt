package com.kvrae.easykitchen.domain.util

private const val MEALDB_PHOTOS = "themealdb.com/images/media/meals/"
private const val WIKIMEDIA_WIDTH = "/960px-"
private const val WIKIMEDIA_CARD_WIDTH = "/500px-"

/**
 * The smaller version of a recipe's photo that its website offers, for cards: 350 pixels wide on
 * TheMealDB and 500 on Wikimedia, a third of the download. Other photos have only one size.
 */
fun cardPhotoUrl(url: String?): String? = when {
    url == null -> null
    MEALDB_PHOTOS in url && url.endsWith(".jpg") -> "$url/medium"
    "wikimedia.org/" in url && "/thumb/" in url -> url.replace(WIKIMEDIA_WIDTH, WIKIMEDIA_CARD_WIDTH)
    else -> url
}
