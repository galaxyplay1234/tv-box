package com.tvbox.app

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(Constants.TIMEOUT, TimeUnit.MILLISECONDS)
        .readTimeout(Constants.TIMEOUT, TimeUnit.MILLISECONDS)
        .build()

    fun get(url: String): String? {
        return try {

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", Constants.USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string()
                } else {
                    null
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}