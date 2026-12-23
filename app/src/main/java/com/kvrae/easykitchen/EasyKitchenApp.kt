package com.kvrae.easykitchen

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.kvrae.easykitchen.di.dataModule
import com.kvrae.easykitchen.di.databaseModule
import com.kvrae.easykitchen.di.domainModule
import com.kvrae.easykitchen.di.networkModule
import com.kvrae.easykitchen.di.presentationModule
import com.kvrae.easykitchen.utils.ImageUserAgent
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin

class EasyKitchenApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@EasyKitchenApp)
            modules(
                networkModule,
                databaseModule,
                dataModule,
                domainModule,
                presentationModule
            )
        }
    }

    /** The loader Coil uses for every image in the app. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { OkHttpClient.Builder().addInterceptor(ImageUserAgent()).build() }
        // Pictures fade in after their shimmer; those already in memory appear at once
        .crossfade(true)
        .build()
}
