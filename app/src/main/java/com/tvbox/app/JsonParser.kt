package com.tvbox.app

import org.json.JSONObject

class JsonParser {

    fun parse(json: String): Channel? {
        return try {

            val obj = JSONObject(json)

            Channel(
                name = obj.getString("name"),
                abrir = obj.getString("abrir"),
                tipo = obj.getString("tipo"),
                url = obj.getString("url")
            )

        } catch (e: Exception) {
            null
        }
    }
}