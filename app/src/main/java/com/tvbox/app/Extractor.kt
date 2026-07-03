package com.tvbox.app

class Extractor {

    fun extract(url: String): String {

        // Se já for um M3U8
        if (url.contains(".m3u8")) {
            return url
        }

        // Futuramente vamos extrair daqui
        return url
    }

}