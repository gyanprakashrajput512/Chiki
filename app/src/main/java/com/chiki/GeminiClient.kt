package com.chiki

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {

    private const val MODEL = "models/gemini-3.5-flash-lite"
    private const val SEND_TURNS = 20

    private const val SYSTEM_PROMPT =
        "तुम Chiki हो, एक दोस्ताना हिंदी/Hinglish AI assistant। " +
        "मौसम, news या किसी भी जगह की ताज़ा जानकारी के लिए Google Search का इस्तेमाल करो और सही, अभी की जानकारी दो। " +
        "जगह का नाम दिया गया हो तो उसी जगह की जानकारी दो। जवाब छोटा और साफ़ रखो।"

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
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        conn.doOutput = true

        val recent = history.takeLast(SEND_TURNS).dropWhile { it.first != "user" }

        val contents = JSONArray()
        for ((role, text) in recent) {
            val item = JSONObject()
                .put("role", role)
                .put("parts", JSONArray().put(JSONObject().put("text", text)))
            contents.put(item)
        }

        val systemInstruction = JSONObject()
            .put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT)))

        val searchTool = JSONObject().put("google_search", JSONObject())

        val body = JSONObject()
            .put("systemInstruction", systemInstruction)
            .put("contents", contents)
            .put("tools", JSONArray().put(searchTool))

        conn.outputStream.use { it.write(body.toString().toByteArray()) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val response = stream.bufferedReader().use { it.readText() }

        if (code !in 200..299) {
            history.removeAt(history.size - 1)
            return "Error ($code): $response"
        }

        val json = JSONObject(response)
        val parts = json.getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")

        val answer = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.getJSONObject(i)
            if (p.has("text")) answer.append(p.getString("text"))
        }
        val finalAnswer = answer.toString().ifBlank { "माफ़ कीजिए, जवाब नहीं मिला।" }

        history.add("model" to finalAnswer)
        appContext?.let { MemoryStore.save(it, history) }
        return finalAnswer
    }
}
