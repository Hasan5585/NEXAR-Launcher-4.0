package ir.goldiran.nexar.launcher

import android.content.Context
import org.json.JSONObject

/** Persistent user choices (survive reboot). Lists are stored joined by '|'. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("nexar", Context.MODE_PRIVATE)

    private fun list(k: String): List<String> =
        (sp.getString(k, "") ?: "").split("|").filter { it.isNotEmpty() }
    private fun put(k: String, l: List<String>) = sp.edit().putString(k, l.joinToString("|")).apply()

    /** "preset:N", "uri:content://..." or "folder:content://..." (slideshow) */
    var wallpaper: String
        get() = sp.getString("wallpaper", "preset:0") ?: "preset:0"
        set(v) = sp.edit().putString("wallpaper", v).apply()

    /** "tuner", "off", or a pass-through input id */
    var previewSrc: String
        get() = sp.getString("previewSrc", "tuner") ?: "tuner"
        set(v) = sp.edit().putString("previewSrc", v).apply()

    var tvPkg: String
        get() = sp.getString("tvPkg", "") ?: ""
        set(v) = sp.edit().putString("tvPkg", v).apply()

    var city: Int
        get() = sp.getInt("city", 0).coerceIn(0, Cities.lastIndex)
        set(v) = sp.edit().putInt("city", v).apply()

    var pin: String
        get() = sp.getString("pin", "") ?: ""
        set(v) = sp.edit().putString("pin", v).apply()

    var favorites: List<String> get() = list("fav"); set(v) = put("fav", v)
    var hidden: List<String> get() = list("hidden"); set(v) = put("hidden", v)
    var locked: List<String> get() = list("locked"); set(v) = put("locked", v)
    var recents: List<String> get() = list("recents"); set(v) = put("recents", v)

    var folders: Map<String, String>
        get() = list("folders").mapNotNull {
            val i = it.indexOf('=')
            if (i > 0) it.substring(0, i) to it.substring(i + 1) else null
        }.toMap()
        set(v) = put("folders", v.map { "${it.key}=${it.value}" })

    /** "temp|weatherCode" cache of the last successful weather fetch */
    var weather: String
        get() = sp.getString("weather", "") ?: ""
        set(v) = sp.edit().putString("weather", v).apply()

    fun pushRecent(pkg: String) { recents = (listOf(pkg) + recents.filter { it != pkg }).take(10) }

    fun exportJson(): String {
        val o = JSONObject()
        for ((k, v) in sp.all) if (k != "weather") o.put(k, v)
        return o.toString(2)
    }

    fun importJson(text: String): Boolean = runCatching {
        val o = JSONObject(text)
        val e = sp.edit()
        for (k in o.keys()) {
            when (val v = o.get(k)) {
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Boolean -> e.putBoolean(k, v)
                is String -> e.putString(k, v)
                else -> Unit
            }
        }
        e.apply()
        true
    }.getOrDefault(false)
}
