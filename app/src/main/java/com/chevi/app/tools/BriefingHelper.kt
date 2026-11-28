package com.chevi.app.tools

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Live weather (Open-Meteo, zero API key) and Google News RSS fetcher for 2-minute spoken briefings.
 */
object BriefingHelper {
    private val http = OkHttpClient.Builder()
        .connectTimeout(4000, TimeUnit.MILLISECONDS)
        .readTimeout(5000, TimeUnit.MILLISECONDS)
        .build()

    fun fetchWeather(city: String): String {
        val cleanCity = city.trim().ifBlank { "Hyderabad" }
        return try {
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(cleanCity, "UTF-8")}&count=1&format=json"
            val geoJson = httpGet(geoUrl) ?: return "Could not reach weather service right now."
            val first = JSONObject(geoJson).optJSONArray("results")?.optJSONObject(0)
                ?: return "Could not find location '$cleanCity'."
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val resolvedName = first.optString("name", cleanCity)

            val wxUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1"
            val wxJson = httpGet(wxUrl) ?: return "Weather service timed out for $resolvedName."
            parseOpenMeteoForecast(resolvedName, wxJson)
        } catch (e: Exception) {
            "Weather unavailable for $cleanCity (${e.message ?: "network error"})."
        }
    }

    fun fetchNewsHeadlines(topic: String, maxItems: Int = 5): String {
        val url = newsFeedUrlForTopic(topic)
        val xml = httpGet(url) ?: return "Could not load news headlines right now."
        val items = parseRssHeadlinesXml(xml, maxItems)
        return if (items.isEmpty()) {
            "No fresh headlines found for ${topic.ifBlank { "India" }}."
        } else {
            items.joinToString(" | ")
        }
    }

    fun newsFeedUrlForTopic(topic: String): String {
        val norm = topic.trim().lowercase()
        return when {
            norm.isBlank() || norm == "india" || norm == "top" || norm == "general" ->
                "https://news.google.com/rss?hl=en-IN&gl=IN&ceid=IN:en"
            norm == "cricket" || norm == "sports" ->
                "https://news.google.com/rss/search?q=India+cricket+OR+sports&hl=en-IN&gl=IN&ceid=IN:en"
            norm == "tech" || norm == "ai" || norm == "technology" ->
                "https://news.google.com/rss/search?q=technology+AI+India&hl=en-IN&gl=IN&ceid=IN:en"
            else ->
                "https://news.google.com/rss/search?q=${URLEncoder.encode(topic.trim(), "UTF-8")}&hl=en-IN&gl=IN&ceid=IN:en"
        }
    }

    fun parseOpenMeteoForecast(cityName: String, jsonText: String): String {
        return try {
            val root = JSONObject(jsonText)
            val cur = root.getJSONObject("current")
            val temp = Math.round(cur.getDouble("temperature_2m"))
            val feels = Math.round(cur.optDouble("apparent_temperature", temp.toDouble()))
            val humidity = cur.optInt("relative_humidity_2m", -1)
            val code = cur.optInt("weather_code", 0)
            val desc = weatherCodeText(code)

            val daily = root.optJSONObject("daily")
            val maxT = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)?.let { Math.round(it) }
            val minT = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)?.let { Math.round(it) }
            val rainPct = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, -1) ?: -1

            buildString {
                append("$cityName weather: $desc, ${temp}°C (feels like ${feels}°C)")
                if (humidity >= 0) append(", humidity $humidity%")
                if (maxT != null && minT != null) append(", today's high ${maxT}°C / low ${minT}°C")
                if (rainPct >= 20) append(", rain chance $rainPct%")
                append(".")
            }
        } catch (_: Exception) {
            "Could not parse weather for $cityName."
        }
    }

    fun parseRssHeadlinesXml(xmlText: String, maxItems: Int = 5): List<String> {
        return try {
            val factory = DocumentBuilderFactory.newInstance()
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(xmlText)))
            val items = doc.getElementsByTagName("item")
            val out = mutableListOf<String>()
            for (i in 0 until items.length) {
                if (out.size >= maxItems) break
                val node = items.item(i)
                val children = node.childNodes
                var title = ""
                for (j in 0 until children.length) {
                    val ch = children.item(j)
                    if (ch.nodeName == "title") {
                        title = ch.textContent.orEmpty().trim()
                        break
                    }
                }
                if (title.isNotBlank()) {
                    out.add(title.replace(Regex("\\s+"), " "))
                }
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun weatherCodeText(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light drizzle"
        61, 63, 65 -> "Rainy"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorms"
        else -> "Mild weather"
    }

    private fun httpGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CheviAssistant/1.0")
            .get()
            .build()
        return http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }
}
