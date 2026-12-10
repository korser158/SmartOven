package com.smartoven.app.data.network

import retrofit2.http.*

interface OvenApi {
    @GET("/api/v1/led")
    suspend fun getLedState(): LedStateResponse
    @POST("/api/v1/led")
    suspend fun setLedState(@Body request: LedCommandRequest): StatusResponse

    @GET("/api/v1/config")
    suspend fun getConfig(): ConfigResponse
    @POST("/api/v1/config")
    suspend fun setConfig(@Body request: ConfigRequest): StatusResponse

    // --- Программы ---
    @POST("/api/v1/programs/stop")
    suspend fun stopProgram(): StatusResponse

    @POST("/api/v1/programs/skip")
    suspend fun skipProgram(): StatusResponse

    @POST("/api/v1/programs/resume")
    suspend fun resumeProgram(): StatusResponse

    @GET("/api/v1/programs")
    suspend fun getPrograms(): List<ProgramDto>

    @GET("/api/v1/programs/{id}")
    suspend fun getProgram(@Path("id") id: Int): ProgramDto

    @POST("/api/v1/programs")
    suspend fun saveProgram(@Body program: ProgramDto): StatusResponse

    @DELETE("/api/v1/programs/{id}")
    suspend fun deleteProgram(@Path("id") id: Int): StatusResponse

    @POST("/api/v1/programs/start")
    suspend fun startProgram(@Body request: StartProgramRequest): StatusResponse

    // --- Статус ---
    @GET("/api/v1/status")
    suspend fun getStatus(): OvenStatus
}

data class LedStateResponse(val state: String)
data class LedCommandRequest(val state: String)
data class StatusResponse(val status: String)

data class ConfigResponse(
    val ap_ssid: String,
    val ap_password: String,
    val sta_ssid: String,
    val sta_password: String,
    val pwm_period: Float,
    val temp_band: Float
)

data class ConfigRequest(
    val ap_ssid: String,
    val ap_password: String,
    val sta_ssid: String,
    val sta_password: String,
    val pwm_period: Float,
    val temp_band: Float
)

data class OvenStatus(
    val state: String, // "idle", "running", "paused"
    val program_id: Int,
    val block_index: Int,
    val current_temp: Float,
    val target_temp: Float,
    val time_left: Int,
    val block_duration: Int
)

data class ProgramDto(
    val id: Int,
    val name: String,
    val blocks: List<BlockDto> = emptyList()
)

data class BlockDto(
    val type: Int = 0,
    val temp: Float = 0f,
    val duration: Int = 0,
    val r1: Float = 0.5f,
    val fan: Boolean = false,
    val wait_for_temp: Boolean = false,
    val pause_at_end: Boolean = false,
    val keep_temp_on_pause: Boolean = false,
    val notification_text: String = ""
)

data class StartProgramRequest(val id: Int)