package com.chiki

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object LiveInfo {

    private val weatherWords = listOf(
        "mausam", "musam", "mosam", "मौसम", "weather", "temperature", "tapman", "तापमान", "barish", "बारिश"
    )
    private val newsWords = listOf(
        "khabar", "khabre", "khabrein", "news", "samachar", "खबर", "खबरें", "समाचार"
    )
    private val hospitalWords = listOf(
        "hospital", "aspatal", "अस्पताल", "clinic", "क्लिनिक", "dispensary", "डिस्पेंसरी"
    )

    private val stopWords = setOf(
        "ka", "ki", "ke", "ko", "ne", "mein", "me", "se", "hai", "hain", "kya", "kaisa", "kaisi", "kaise",
        "batao", "bataiye", "bata", "btao", "btana", "batana", "bataye", "dijiye", "do", "de", "mujhe",
        "muje", "aap", "tum", "aaj", "abhi", "kal", "jankari", "janakari", "jaankari", "mausam", "musam",
        "mosam", "weather", "temperature", "tapman", "barish", "khabar", "khabre", "khabrein", "news",
        "kahan", "kahaan", "kaha", "kidhar", "location", "address", "jagah", "kaun", "kaunsa", "kaunsi",
        "konsa", "konse", "kon", "konsi", "main", "par", "per", "pe", "where", "is", "in", "the", "of",
        "nearby", "paas", "pass", "mere", "mera", "meri", "dikhao", "dikhaiye", "hota", "hoti", "hote",
        "kaise", "kyun", "kyon", "kab", "kitna", "kitni", "kitne", "batayein", "samjhao", "samjhaiye",
        "का", "की", "के", "को", "मौसम", "बताओ", "बताइए", "क्या", "है", "दो", "मुझे", "आज", "खबर", "खबरें",
        "में", "मे", "कहाँ", "कहां", "कहा", "जगह", "पर", "कौन", "कौनसा", "कौनसी", "पास", "मेरे", "मेरा"
    )

    private val stateCapitals = mapOf(
        "uttar pradesh" to "Lucknow", "उत्तर प्रदेश" to "Lucknow", "up" to "Lucknow",
        "bihar" to "Patna", "बिहार" to "Patna",
        "rajasthan" to "Jaipur", "राजस्थान" to "Jaipur",
        "madhya pradesh" to "Bhopal", "मध्य प्रदेश" to "Bhopal", "mp" to "Bhopal",
        "maharashtra" to "Mumbai", "महाराष्ट्र" to "Mumbai",
        "gujarat" to "Gandhinagar", "punjab" to "Chandigarh", "पंजाब" to "Chandigarh",
        "haryana" to "Chandigarh", "uttarakhand" to "Dehradun", "jharkhand" to "Ranchi",
        "west bengal" to "Kolkata", "tamil nadu" to "Chennai", "karnataka" to "Bengaluru",
        "kerala" to "Thiruvananthapuram", "telangana" to "Hyderabad", "odisha" to "Bhubaneswar",
        "assam" to "Guwahati", "delhi" to "New Delhi"
    )

    fun contextFor(question: String): String? {
        val q = question.lowercase()
        return try {
            when {
                weatherWords.any { q.contains(it) } -> "मौसम की ताज़ा जानकारी: " + weather(question)
                newsWords.any { q.contains(it) } -> "ताज़ा खबरें (Google News):\n" + news()
                hospitalWords.any { q.contains(it) } -> "अस्पताल की जानकारी:\n" + hospitals(question)
                else -> {
                    // कोई भी और सवाल: नक्शे में जगह खोजें। कुछ मिले तो ही जोड़ें।
                    val loc = locateOrNull(question) ?: return null
                    "सवाल से जुड़ी जगह की जानकारी (अगर सवाल जगह से जुड़ा न हो तो इसे नज़रअंदाज़ करो):\n$loc"
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun tokens(question: String): List<String> {
        val cleaned = question.lowercase().replace(Regex("[?.,!।]"), " ")
        return cleaned.split(Regex("\\s+")).filter { it.isNotBlank() && it !in stopWords }
    }

    private fun cityCandidates(question: String): List<String> {
        val cleaned = question.lowercase().replace(Regex("[?.,!।]"), " ").trim()
        val padded = " $cleaned "
        val result = mutableListOf<String>()

        for ((state, capital) in stateCapitals) {
            if (padded.contains(" $state ")) result.add(capital)
        }

        val words = tokens(question)
        if (words.isNotEmpty()) {
            result.add(words.joinToString(" "))
            result.addAll(words.reversed())
        }
        return result.distinct()
    }

    private fun weather(question: String): String {
        val candidates = cityCandidates(question).take(4)
        if (candidates.isEmpty()) return "शहर का नाम साफ़ नहीं मिला। जैसे लिखें: Lucknow ka mausam"

        for (city in candidates) {
            val geo = getJson(
                "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(city, "UTF-8")}&count=1&language=en&format=json"
            )
            val results = geo.optJSONArray("results") ?: continue
            if (results.length() == 0) continue

            val place = results.getJSONObject(0)
            val name = place.optString("name", city)
            val country = place.optString("country", "")
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")

            val forecast = getJson(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m&timezone=auto"
            )
            val c = forecast.getJSONObject("current")

            return "$name, $country में अभी तापमान ${c.getDouble("temperature_2m")}°C, नमी " +
                "${c.optInt("relative_humidity_2m")}%, हवा ${c.getDouble("wind_speed_10m")} km/h, " +
                "बारिश ${c.getDouble("precipitation")} mm (समय: ${c.getString("time")})"
        }

        return "ताज़ा जानकारी में इन नामों से कोई जगह नहीं मिली: ${candidates.joinToString(", ")}। शहर का नाम अंग्रेज़ी में लिखकर देखें।"
    }

    private fun hospitals(question: String): String {
        val place = tokens(question).joinToString(" ")
        val query = if (place.isBlank()) "hospital" else "hospital $place"

        val results = getJsonArray(
            "https://nominatim.openstreetmap.org/search?q=${URLEncoder.encode(query, "UTF-8")}" +
                "&format=json&limit=5&countrycodes=in&accept-language=hi"
        )
        if (results.length() == 0) {
            return "\"$place\" में अस्पताल की सूची नहीं मिली। शहर का नाम साथ लिखें, जैसे \"Pilibhit hospital\"। " +
                "आपातकाल में 112 या 108 (एम्बुलेंस) पर कॉल करें।"
        }

        val lines = StringBuilder()
        for (i in 0 until results.length()) {
            val p = results.getJSONObject(i)
            val name = p.optString("display_name", "").split(",").firstOrNull()?.trim() ?: ""
            lines.append("${i + 1}. $name\n   Map: https://maps.google.com/?q=${p.getString("lat")},${p.getString("lon")}\n")
        }
        return lines.toString() +
            "\nआपातकाल में 112 या 108 (एम्बुलेंस) पर कॉल करें। यह सूची OpenStreetMap से है, इसलिए कुछ जगहें छूट सकती हैं।"
    }

    // जगह खोजें; कुछ न मिले तो null लौटाएँ
    private fun locateOrNull(question: String): String? {
        val query = tokens(question).joinToString(" ")
        if (query.isBlank()) return null

        val results = getJsonArray(
            "https://nominatim.openstreetmap.org/search?q=${URLEncoder.encode(query, "UTF-8")}" +
                "&format=json&limit=3&countrycodes=in&accept-language=hi"
        )
        if (results.length() == 0) return null

        val lines = StringBuilder()
        for (i in 0 until results.length()) {
            val p = results.getJSONObject(i)
            val name = p.optString("display_name", query)
            lines.append("${i + 1}. $name\n   Map: https://maps.google.com/?q=${p.getString("lat")},${p.getString("lon")}\n")
        }
        return "\"$query\" के नतीजे:\n" + lines.toString() +
            "ध्यान दें: छोटी जगहों की जानकारी पूरी तरह सही न हो, तो यह बात साफ़ बताएँ।"
    }

    private fun news(): String {
        val xml = getText("https://news.google.com/rss?hl=hi&gl=IN&ceid=IN:hi")
        val titles = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .map { it.groupValues[1].replace("<![CDATA[", "").replace("]]>", "").trim() }
            .drop(1)
            .take(8)
            .toList()

        return titles.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("\n")
    }

    private fun getJson(url: String): JSONObject = JSONObject(getText(url))

    private fun getJsonArray(url: String): JSONArray = JSONArray(getText(url))

    private fun getText(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "ChikiApp/1.0 (personal learning app)")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
