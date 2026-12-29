package com.chiki

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {

    private const val MODEL = "models/gemini-3.5-flash-lite"
    private const val SEND_TURNS = 20

    private var appContext: Context? = null
    private var history = mutableListOf<Pair<String, String>>()

    @Synchronized
    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            history = MemoryStore.load(context.applicationContext)
        }
    }

    @Synchronized
    fun clear() {
        history.clear()
        appContext?.let { MemoryStore.save(it, history) }
    }

    @Synchronized
    fun ask(apiKey: String, question: String): String {
        history.add("user" to question)

        val url = URL("https://generativelanguage.googleapis.com/v1beta/$MODEL:generateContent?key=$apiKey")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true

        // आखिरी कुछ बातें भेजें, और पहला संदेश हमेशा user का हो
        val recent = history.takeLast(SEND_TURNS).dropWhile { it.first != "user" }

        val contents = JSONArray()
        for ((role, text) in recent) {
            val item = JSONObject()
                .put("role", role)
                .put("parts", JSONArray().put(JSONObject().put("text", text)))
            contents.put(item)
        }
        val body = JSONObject().put("contents", contents)

        conn.outputStream.use { it.write(body.toString().toByteArray()) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val response = stream.bufferedReader().use { it.readText() }

        if (code !in 200..299) {
            history.removeAt(history.size - 1)
            return "Error ($code): $response"
        }

        val json = JSONObject(response)
        val answer = json.getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")

        history.add("model" to answer)
        appContext?.let { MemoryStore.save(it, history) }
        return answer
    }
}
