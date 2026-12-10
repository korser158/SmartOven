package com.smartoven.app.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {
    val apApi: OvenApi by lazy { createApi("192.168.4.1") }

    fun createApi(ip: String): OvenApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl("http://$ip/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OvenApi::class.java)
    }
}