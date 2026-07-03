package com.tvbox.app

import org.json.JSONArray

class JsonParser {

    fun parse(json: String): List<Channel> {

        val lista = mutableListOf<Channel>()

        try {

            val array = JSONArray(json)

            for (i in 0 until array.length()) {

                val obj = array.getJSONObject(i)

                lista.add(

                    Channel(
                        name = obj.getString("name"),
                        abrir = obj.getString("abrir"),
                        tipo = obj.getString("tipo"),
                        url = obj.getString("url")
                    )

                )

            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return lista
    }
}