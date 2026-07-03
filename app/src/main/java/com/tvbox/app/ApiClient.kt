package com.tvbox.app

import okhttp3.OkHttpClient
import okhttp3.Request

class ApiClient {

    private val client = OkHttpClient()

    fun get(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .build()

            client.newCall(request).execute().use {
                it.body?.string()
            }

        } catch (e: Exception) {
            null
        }
    }
}