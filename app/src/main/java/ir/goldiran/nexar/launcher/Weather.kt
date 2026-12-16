package ir.goldiran.nexar.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Weather(val temp: Int, val code: Int)

fun weatherEmoji(code: Int) = when (code) {
    0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"
    in 51..67 -> "🌧️"; in 71..77 -> "❄️"; in 80..82 -> "🌦️"; in 95..99 -> "⛈️"
    else -> "🌡️"
}

fun weatherText(code: Int) = when (code) {
    0 -> "آسمان صاف"; 1, 2 -> "نیمه‌ابری"; 3 -> "ابری"; 45, 48 -> "مه‌آلود"
    in 51..67 -> "بارانی"; in 71..77 -> "برفی"; in 80..82 -> "بارش پراکنده"; in 95..99 -> "رعدوبرق"
    else -> ""
}

/** Returns null when offline/blocked; the UI then keeps showing the cached value or nothing. */
suspend fun fetchWeather(city: City): Weather? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lng}" +
            "&current=temperature_2m,weather_code")
        val c = url.openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        val cur = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONObject("current")
        Weather(Math.round(cur.getDouble("temperature_2m")).toInt(), cur.getInt("weather_code"))
    }.getOrNull()
}
