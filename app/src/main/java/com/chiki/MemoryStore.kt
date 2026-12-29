package com.chiki

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object MemoryStore {
    private const val FILE_NAME = "chiki_memory.json"

    fun load(context: Context): MutableList<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return list
        val arr = JSONArray(file.readText())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(o.getString("role") to o.getString("text"))
        }
        return list
    }

    fun save(context: Context, items: List<Pair<String, String>>) {
        val arr = JSONArray()
        for ((role, text) in items) {
            arr.put(JSONObject().put("role", role).put("text", text))
        }
        File(context.filesDir, FILE_NAME).writeText(arr.toString())
    }
}
