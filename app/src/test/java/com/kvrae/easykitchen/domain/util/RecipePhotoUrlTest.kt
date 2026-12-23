package com.kvrae.easykitchen.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipePhotoUrlTest {

    @Test
    fun `TheMealDB photos have a medium size`() {
        val url = "https://www.themealdb.com/images/media/meals/8x09hy1560460923.jpg"
        assertEquals("$url/medium", cardPhotoUrl(url))
        assertEquals("a photo that is already smaller stays", "$url/medium", cardPhotoUrl("$url/medium"))
    }

    @Test
    fun `Wikimedia photos are asked for in a smaller width`() = assertEquals(
        "https://thumb.wikimedia.org/wikipedia/commons/thumb/8/8d/Potato.jpg/500px-Potato.jpg",
        cardPhotoUrl("https://thumb.wikimedia.org/wikipedia/commons/thumb/8/8d/Potato.jpg/960px-Potato.jpg")
    )

    @Test
    fun `photos with one size stay as they are`() {
        for (url in listOf(
            "https://upload.wikimedia.org/wikipedia/commons/7/79/Cookies.jpg",
            "https://publicdomainrecipes.com/pix/teriyaki-beef.webp",
            "",
        )) assertEquals(url, cardPhotoUrl(url))
        assertNull(cardPhotoUrl(null))
    }
}
