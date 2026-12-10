package com.smartoven.app

import android.app.Application
import com.smartoven.app.connectivity.WifiConnector
import com.smartoven.app.data.repository.OvenRepository
import android.content.Intent
import androidx.core.content.ContextCompat
import com.smartoven.app.service.OvenService

class SmartOvenApp : Application() {
    val repository: OvenRepository by lazy {
        OvenRepository(wifiConnector = WifiConnector(this))
    }

    var shouldServiceRun: Boolean = false

    fun reconcileService() {
        val intent = Intent(this, OvenService::class.java)
        if (shouldServiceRun) {
            ContextCompat.startForegroundService(this, intent)
        } else {
            stopService(intent)
        }
    }
}