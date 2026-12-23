package com.kvrae.easykitchen.utils

import com.kvrae.easykitchen.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response

/** Names the app in image requests. Wikimedia, which hosts many recipe photos, refuses OkHttp's default name. */
class ImageUserAgent(private val userAgent: String = "EasyKitchen/${BuildConfig.VERSION_NAME} (Android)") : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build())
}
