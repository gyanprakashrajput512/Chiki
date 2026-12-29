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
        "किसी भी सवाल का जवाब दो। पढ़ाई के सवाल आसान भाषा में समझाओ, और ज़रूरत हो तो उदाहरण दो। " +
        "अगर message में 'ताज़ा जानकारी' या 'ताज़ा खबरें' दी गई हो, तो उसी पर भरोसा करो और अपनी तरफ़ से मौसम या खबर मत बनाओ। " +
        "जवाब छोटा और साफ़ रखो।"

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

        // ताज़ा जानकारी (मौसम/खबर) हो तो उसे आखिरी सवाल के साथ जोड़ें
        val live = LiveInfo.contextFor(question)
        val sendQuestion = if (live != null) "$live\n\nसवाल: $question" else question

        val url = URL("https://generativelanguage.googleapis.com/v1beta/$MODEL:generateContent?key=$apiKey")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        conn.doOutput = true

        val recent = history.takeLast(SEND_TURNS).dropWhile { it.first != "user" }

        val contents = JSONArray()
        recent.forEachIndexed { idx, (role, text) ->
            val t = if (idx == recent.size - 1 && role == "user") sendQuestion else text
            val item = JSONObject()
                .put("role", role)
                .put("parts", JSONArray().put(JSONObject().put("text", t)))
            contents.put(item)
        }

        val systemInstruction = JSONObject()
            .put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT)))

        val body = JSONObject()
            .put("systemInstruction", systemInstruction)
            .put("contents", contents)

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
