package com.smartoven.app.data.repository

import android.util.Log
import com.smartoven.app.connectivity.WifiConnector
import com.smartoven.app.data.network.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import java.util.concurrent.TimeUnit

enum class ConnectionMode { AP, STA, NONE }


class OvenRepository(
    private val wifiConnector: WifiConnector
) {
    private var currentApi: OvenApi? = null
    private var currentIp: String? = null

    var currentMode: ConnectionMode = ConnectionMode.NONE
        private set

    // WebSocket компоненты
    private val wsClient = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .build()
    private var webSocket: WebSocket? = null
    private val wsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _wsEvents = MutableSharedFlow<String>()
    val wsEvents: SharedFlow<String> = _wsEvents.asSharedFlow()
    suspend fun discoverAndConnect(): ConnectionMode {
        if (currentMode != ConnectionMode.NONE) return currentMode
        wifiConnector.unbindNetwork()

        val ipAddress = UdpDiscovery.findOvenIp(2000)
        if (ipAddress != null) {
            try {
                val api = NetworkModule.createApi(ipAddress)
                api.getLedState()
                currentApi = api
                currentIp = ipAddress
                currentMode = ConnectionMode.STA
                Log.i("OvenRepository", "Discovered via UDP at $ipAddress")
                return currentMode
            } catch (e: Exception) {
                Log.e("OvenRepository", "UDP found IP, but HTTP failed: ${e.message}")
            }
        }

        // 2. AP режим
        val connected = wifiConnector.connectToOvenNetwork("SmartOven_AP", "oven12345", 10_000)
        if (connected) {
            try {
                val api = NetworkModule.apApi
                api.getLedState()
                currentApi = api
                currentIp = "192.168.4.1"
                currentMode = ConnectionMode.AP
                Log.i("OvenRepository", "Connected to AP mode (192.168.4.1)")
                return currentMode
            } catch (e: Exception) {
                Log.e("OvenRepository", "AP connect failed: ${e.message}")
            }
        }
        throw Exception("Устройство не найдено. Проверьте, что вы в сети духовки или домашней сети.")
    }

    fun connectWebSocket() {
        val ip = currentIp ?: return
        val request = Request.Builder().url("ws://$ip/ws").build()

        webSocket?.cancel()
        webSocket = wsClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d("OvenRepository", "WS received: $text")
                wsScope.launch { _wsEvents.emit(text) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e("OvenRepository", "WS error: ${t.message}")
            }
        })
    }

    fun disconnectWebSocket() {
        webSocket?.close(1000, "Normal closure")
        webSocket = null
    }

    fun resetConnection() {
        disconnectWebSocket()
        currentApi = null
        currentIp = null
        currentMode = ConnectionMode.NONE
        wifiConnector.unbindNetwork()
    }

    private fun api(): OvenApi = currentApi ?: throw IllegalStateException("Нет соединения с устройством")

    suspend fun getLedState(): Boolean =
        withContext(Dispatchers.IO) { api().getLedState().state == "on" }

    suspend fun setLedState(isOn: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            api().setLedState(LedCommandRequest(if (isOn) "on" else "off")).status == "ok"
        }

    suspend fun getConfig(): ConfigResponse =
        withContext(Dispatchers.IO) { api().getConfig() }

    suspend fun saveConfig(config: ConfigRequest): Boolean {
        val success = withContext(Dispatchers.IO) { api().setConfig(config).status == "ok" }
        if (success) {
            resetConnection()
        }
        return success
    }

    // --- Программы ---
    suspend fun getPrograms(): List<ProgramDto> = withContext(Dispatchers.IO) {
        api().getPrograms()
    }

    suspend fun startProgram(id: Int): Boolean = withContext(Dispatchers.IO) {
        api().startProgram(StartProgramRequest(id)).status == "ok"
    }

    suspend fun stopProgram(): Boolean = withContext(Dispatchers.IO) {
        api().stopProgram().status == "ok"
    }

    suspend fun skipProgram(): Boolean = withContext(Dispatchers.IO) {
        api().skipProgram().status == "ok"
    }

    suspend fun resumeProgram(): Boolean = withContext(Dispatchers.IO) {
        api().resumeProgram().status == "ok"
    }

    // --- Статус ---
    suspend fun getStatus(): OvenStatus = withContext(Dispatchers.IO) {
        api().getStatus()
    }

    // --- Программы (CRUD) ---
    suspend fun getProgram(id: Int): ProgramDto = withContext(Dispatchers.IO) {
        api().getProgram(id)
    }

    suspend fun saveProgram(program: ProgramDto): Boolean = withContext(Dispatchers.IO) {
        api().saveProgram(program).status == "ok"
    }

    suspend fun deleteProgram(id: Int): Boolean = withContext(Dispatchers.IO) {
        api().deleteProgram(id).status == "ok"
    }
}