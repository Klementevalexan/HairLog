package ru.klementev.hairlog.weather

import org.json.JSONObject
import ru.klementev.hairlog.data.HourWeather
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Клиент Open-Meteo: бесплатный прогноз без API-ключа, почасовые данные на 16 дней. */
object WeatherApi {

    private const val BASE_URL = "https://api.open-meteo.com/v1/forecast"

    fun fetch(lat: Double, lon: Double): List<HourWeather> {
        val url = URL(
            String.format(
                Locale.US,
                "%s?latitude=%.4f&longitude=%.4f" +
                    "&hourly=temperature_2m,precipitation_probability,precipitation,weather_code" +
                    "&forecast_days=16&timezone=auto",
                BASE_URL,
                lat,
                lon
            )
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HairLog")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Open-Meteo HTTP $code")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return parse(body, System.currentTimeMillis())
        } finally {
            connection.disconnect()
        }
    }

    fun parse(json: String, now: Long): List<HourWeather> {
        val hourly = JSONObject(json).optJSONObject("hourly") ?: return emptyList()
        val times = hourly.optJSONArray("time") ?: return emptyList()
        val temps = hourly.optJSONArray("temperature_2m")
        val probs = hourly.optJSONArray("precipitation_probability")
        val precs = hourly.optJSONArray("precipitation")
        val codes = hourly.optJSONArray("weather_code")

        val result = ArrayList<HourWeather>(times.length())
        for (i in 0 until times.length()) {
            val time = times.optString(i)
            if (time.length < 13) continue
            val date = time.substring(0, 10)
            val hour = time.substring(11, 13).toIntOrNull() ?: continue
            if (temps == null || temps.isNull(i)) continue
            val temp = temps.optDouble(i)
            if (temp.isNaN()) continue
            val prob = if (probs != null && !probs.isNull(i)) probs.optInt(i, 0) else 0
            val mm = if (precs != null && !precs.isNull(i)) precs.optDouble(i, 0.0) else 0.0
            val code = if (codes != null && !codes.isNull(i)) codes.optInt(i, 0) else 0
            result.add(
                HourWeather(
                    date = date,
                    hour = hour,
                    tempC = temp,
                    precipProb = prob.coerceIn(0, 100),
                    precipMm = if (mm.isNaN()) 0.0 else mm,
                    code = code,
                    updatedAt = now
                )
            )
        }
        return result
    }
}
