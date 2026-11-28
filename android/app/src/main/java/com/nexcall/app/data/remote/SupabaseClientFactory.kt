package com.nexcall.app.data.remote

import com.nexcall.app.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea el cliente Supabase únicamente si SUPABASE_URL y SUPABASE_ANON_KEY están configuradas.
 * Nunca incrusta claves administrativas (service_role) en la app Android.
 * Si no está configurado, devuelve null y NEXCALL opera limpiamente en modo local.
 */
object SupabaseClientFactory {

    fun isConfigured(): Boolean {
        val url = BuildConfig.SUPABASE_URL.trim()
        val key = BuildConfig.SUPABASE_ANON_KEY.trim()
        return url.startsWith("https://") && key.isNotBlank()
    }

    fun createOrNull(): SupabaseApi? {
        if (!isConfigured()) return null

        val baseUrl = BuildConfig.SUPABASE_URL.trim().let {
            if (it.endsWith("/")) it else "$it/"
        }
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                    .header("apikey", anonKey)
                    .header("Content-Type", "application/json")
                if (original.header("Authorization") == null) {
                    builder.header("Authorization", "Bearer $anonKey")
                }
                chain.proceed(builder.build())
            }
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApi::class.java)
    }
}
