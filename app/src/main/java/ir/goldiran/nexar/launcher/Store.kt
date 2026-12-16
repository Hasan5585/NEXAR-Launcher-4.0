package ir.goldiran.nexar.launcher

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import org.json.JSONObject
import java.security.MessageDigest

data class Folder(val id: String, val fa: String, val en: String)
val Folders = listOf(Folder("games", "بازی‌ها", "Games"), Folder("media", "سرگرمی", "Entertainment"), Folder("tools", "ابزارها", "Tools"))

/** All user settings. Backed by Compose state so the UI updates instantly, and persisted to SharedPreferences. */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("nexar", Context.MODE_PRIVATE)
    private val m = mutableStateMapOf<String, String>().apply { sp.all.forEach { (k, v) -> if (v is String) put(k, v) } }

    fun get(k: String, d: String = "") = m[k] ?: d
    fun put(k: String, v: String) { m[k] = v; sp.edit().putString(k, v).apply() }
    private fun list(k: String) = get(k).split("\n").filter { it.isNotBlank() }
    private fun putList(k: String, l: List<String>) = put(k, l.joinToString("\n"))

    val wallpaper get() = get("wallpaper", "preset:0")   // "preset:N" | "uri:..." | "slides"
    val previewSrc get() = get("previewSrc", "tuner")
    val tvPkg get() = get("tvPkg")
    val city get() = get("city", "0").toIntOrNull()?.coerceIn(0, Cities.lastIndex) ?: 0
    val lang get() = get("lang", "fa")
    val slides get() = list("slides")
    val favorites get() = list("fav")
    val hidden get() = list("hidden")
    val locked get() = list("locked")
    val recents get() = list("recent")

    fun has(key: String, pkg: String) = pkg in list(key)
    fun toggle(key: String, pkg: String) { val l = list(key); putList(key, if (pkg in l) l - pkg else l + pkg) }
    fun toFront(pkg: String) = putList("fav", listOf(pkg) + list("fav").filter { it != pkg })
    fun addRecent(pkg: String) = putList("recent", (listOf(pkg) + list("recent").filter { it != pkg }).take(8))

    fun folderOf(pkg: String): String? = list("folders").firstNotNullOfOrNull {
        val i = it.indexOf('='); if (i > 0 && it.substring(0, i) == pkg) it.substring(i + 1) else null
    }
    fun setFolder(pkg: String, f: String?) {
        val l = list("folders").filter { !it.startsWith("$pkg=") }
        putList("folders", if (f == null) l else l + "$pkg=$f")
    }

    private fun hash(p: String) = MessageDigest.getInstance("SHA-256").digest("nx$p".toByteArray()).joinToString("") { "%02x".format(it) }
    fun hasPin() = get("pin").isNotEmpty()
    fun setPin(p: String?) = put("pin", if (p == null) "" else hash(p))
    fun checkPin(p: String) = hash(p) == get("pin")

    fun export(): String { val o = JSONObject(); sp.all.forEach { (k, v) -> if (v is String) o.put(k, v) }; return o.toString(2) }
    fun import(json: String) { val o = JSONObject(json); o.keys().forEach { k -> put(k, o.getString(k)) } }
}
