package com.kvrae.easykitchen.utils

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUserAgentTest {
    @Test
    fun `image requests name the app`() {
        val sent = slot<Request>()
        val chain = mockk<Interceptor.Chain> {
            every { request() } returns Request.Builder().url("https://upload.wikimedia.org/a.jpg").build()
            every { proceed(capture(sent)) } returns mockk()
        }
        ImageUserAgent().intercept(chain)
        assertTrue(sent.captured.header("User-Agent")!!.startsWith("EasyKitchen/"))
        assertEquals("https://upload.wikimedia.org/a.jpg", sent.captured.url.toString())
    }
}
