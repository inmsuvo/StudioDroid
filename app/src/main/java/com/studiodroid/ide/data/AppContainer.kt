package com.studiodroid.ide.data

import android.content.Context
import com.studiodroid.ide.data.local.StudioDatabase
import com.studiodroid.ide.data.preferences.AppPreferences
import com.studiodroid.ide.util.DefaultDispatcherProvider
import com.studiodroid.ide.util.DispatcherProvider
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Manual DI container owned by StudioDroidApp.
 * Keeps startup fast and avoids annotation-processor overhead while wiring all layers cleanly.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val dispatchers: DispatcherProvider = DefaultDispatcherProvider

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val preferences: AppPreferences by lazy {
        AppPreferences(appContext)
    }

    val database: StudioDatabase by lazy {
        StudioDatabase.create(appContext)
    }
}
