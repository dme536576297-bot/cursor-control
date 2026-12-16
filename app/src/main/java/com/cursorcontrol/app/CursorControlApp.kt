package com.cursorcontrol.app

import android.app.Application
import com.cursorcontrol.app.data.ApiKeyStore
import com.cursorcontrol.app.data.CursorApiClient

class CursorControlApp : Application() {
    lateinit var apiKeyStore: ApiKeyStore
        private set

    lateinit var apiClient: CursorApiClient
        private set

    override fun onCreate() {
        super.onCreate()
        apiKeyStore = ApiKeyStore(this)
        apiClient = CursorApiClient { apiKeyStore.getApiKey() }
    }
}

val Application.cursorApp: CursorControlApp
    get() = this as CursorControlApp
