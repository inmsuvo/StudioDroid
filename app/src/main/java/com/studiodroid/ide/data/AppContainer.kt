package com.studiodroid.ide.data

import android.content.Context
import com.studiodroid.ide.data.local.StudioDatabase
import com.studiodroid.ide.data.preferences.AppPreferences
import com.studiodroid.ide.git.LocalGitManager
import com.studiodroid.ide.github.GitHubApiClient
import com.studiodroid.ide.github.GitHubAuthService
import com.studiodroid.ide.github.TokenStore
import com.studiodroid.ide.util.DefaultDispatcherProvider
import com.studiodroid.ide.util.DispatcherProvider
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val dispatchers: DispatcherProvider = DefaultDispatcherProvider

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val preferences: AppPreferences by lazy {
        AppPreferences(appContext)
    }

    val database: StudioDatabase by lazy {
        StudioDatabase.create(appContext)
    }

    val tokenStore: TokenStore by lazy {
        TokenStore(appContext)
    }

    val githubAuthService: GitHubAuthService by lazy {
        GitHubAuthService(okHttpClient, json, dispatchers)
    }

    val githubApi: GitHubApiClient by lazy {
        GitHubApiClient(okHttpClient, json, tokenStore, dispatchers)
    }

    val gitManager: LocalGitManager by lazy {
        LocalGitManager(appContext, githubApi, json, dispatchers)
    }
}
