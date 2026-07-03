package com.tvbox.app

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.regex.Pattern

class Extractor {

    private val client = OkHttpClient()

    fun extract(url: String): String {

        // Já é um M3U8
        if (url.contains(".m3u8")) {
            return url
        }

        return try {

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", Constants.USER_AGENT)
                .build()

            val html = client.newCall(request)
                .execute()
                .body
                ?.string()
                ?: return url

            findM3u8(html) ?: url

        } catch (e: Exception) {
            url
        }

    }

    private fun findM3u8(html: String): String? {

        val regex = Pattern.compile(
            "https?:[^\"'\\s>]+\\.m3u8[^\"'\\s<]*"
        )

        val matcher = regex.matcher(html)

        return if (matcher.find()) {
            matcher.group()
        } else {
            null
        }
    }

}