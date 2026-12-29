package com.chiki

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object LiveInfo {

    private val weatherWords = listOf("mausam", "मौसम", "weather", "temperature", "तापमान", "barish", "बारिश")
    private val newsWords = listOf("khabar", "खबर", "खबरें", "news", "समाचार")

    // इन शब्दों को शहर के नाम से अलग करने के लिए हटाया जाता है
    private val fillers = setOf(
        "ka", "ki", "ke", "mausam", "मौसम", "का", "की", "के", "aaj", "आज",
        "kaisa", "kaisa", "hai", "है", "kya", "क्या", "batao", "बताओ", "bata",
        "bataiye", "बताइए", "kaise", "weather", "temperature", "तापमान", "barish", "बारिश"
    )

    fun contextFor(question: String): String? {
        val q = question.lowercase()
        return try {
            when {
                weatherWords.any { q.contains(it) } -> "मौसम की ताज़ा जानकारी: " + weather(cityFrom(question))
                newsWords.any { q.contains(it) } -> "ताज़ा खबरें (Google News):\n" + news()
                else -> null
            }
        } catch (e: Exception) {
            "लाइव जानकारी इस समय नहीं मिल पाई (${e.message})"
        }
    }

    private fun cityFrom(question: String): String {
        val cleaned = question.lowercase().replace(Regex("[?.,!]"), " ")
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() && it !in fillers }
        return words.take(2).joinToString(" ")
    }

    private fun weather(city: String): String {
        if (city.isBlank()) return "शहर का नाम साफ़ नहीं मिला। जैसे लिखें: Pilibhit ka mausam"

        val geo = getJson(
            "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(city, "UTF-8")}&count=1&language=hi&format=json"
        )
        val results = geo.optJSONArray("results")
            ?: return "\"$city\" नाम का शहर नहीं मिला।"

        val place = results.getJSONObject(0)
        val name = place.optString("name", city)
        val lat = place.getDouble("latitude")
        val lon = place.getDouble("longitude")

        val forecast = getJson(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m&timezone=auto"
        )
        val c = forecast.getJSONObject("current")

        return "$name में अभी तापमान ${c.getDouble("temperature_2m")}°C, नमी " +
            "${c.getInt("relative_humidity_2m")}%, हवा ${c.getDouble("wind_speed_10m")} km/h, " +
            "बारिश ${c.getDouble("precipitation")} mm (समय: ${c.getString("time")})"
    }

    private fun news(): String {
        val xml = getText("https://news.google.com/rss?hl=hi&gl=IN&ceid=IN:hi")
        val titles = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .map { it.groupValues[1].replace("<![CDATA[", "").replace("]]>", "").trim() }
            .drop(1) // पहला title पूरे feed का है
            .take(8)
            .toList()

        return titles.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("\n")
    }

    private fun getJson(url: String): JSONObject = JSONObject(getText(url))

    private fun getText(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
