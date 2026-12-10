package com.smartoven.app.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.smartoven.app.SmartOvenApp
import com.google.gson.Gson
import kotlinx.coroutines.*

class OvenService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var repository: com.smartoven.app.data.repository.OvenRepository
    private var wsJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        repository = (application as SmartOvenApp).repository
        NotificationHelper.createChannels(this)

        startForeground(1, NotificationHelper.getServiceNotification(this))

        connectWs()
        observeEvents()
    }

    private fun connectWs() {
        wsJob?.cancel()
        wsJob = serviceScope.launch {
            while (isActive) {
                repository.connectWebSocket()
                delay(10000)
            }
        }
    }

    private fun observeEvents() {
        serviceScope.launch {
            repository.wsEvents.collect { message ->
                try {
                    val json = Gson().fromJson(message, WebSocketEvent::class.java)
                    if (json.event == "notification" && !json.text.isNullOrEmpty()) {
                        withContext(Dispatchers.Main) {
                            NotificationHelper.showAlarmNotification(applicationContext, json.text)
                        }
                    }
                } catch (_: Exception) {}
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as SmartOvenApp
        if (!app.shouldServiceRun) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        repository.disconnectWebSocket()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

data class WebSocketEvent(
    val event: String? = null,
    val text: String? = null,
    val program_id: Int? = null,
    val block_index: Int? = null
)