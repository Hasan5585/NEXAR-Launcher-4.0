package ir.goldiran.nexar.launcher

import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Date

/** Current UI language ("fa" or "en"); reading it in Compose triggers recomposition. */
object Lang { var code by mutableStateOf("fa") }

fun tr(fa: String, en: String) = if (Lang.code == "fa") fa else en
val isFa get() = Lang.code == "fa"

fun digits(s: String): String =
    if (!isFa) s else s.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

private fun loc() = if (isFa) ULocale("fa_IR@calendar=persian") else ULocale("en_US")
fun fmtTime(d: Date): String = SimpleDateFormat("HH:mm", loc()).format(d)
fun fmtDate(d: Date): String = SimpleDateFormat("EEEE d MMMM", loc()).format(d)

// ---- Calendar events (Persian calendar fixed dates; lunar dates may differ by ±1 day) ----
private val solar = mapOf(
    (1 to 1) to "نوروز", (1 to 2) to "نوروز", (1 to 3) to "نوروز", (1 to 4) to "نوروز",
    (1 to 12) to "روز جمهوری اسلامی", (1 to 13) to "سیزده‌به‌در",
    (3 to 14) to "رحلت امام خمینی", (3 to 15) to "قیام ۱۵ خرداد",
    (9 to 30) to "شب یلدا", (11 to 22) to "پیروزی انقلاب اسلامی", (12 to 29) to "ملی شدن صنعت نفت"
)
// key = (Hijri month 0-based, day)
private val lunar = mapOf(
    (0 to 9) to "تاسوعا", (0 to 10) to "عاشورا", (1 to 20) to "اربعین",
    (1 to 28) to "رحلت پیامبر و شهادت امام حسن", (2 to 17) to "ولادت پیامبر",
    (8 to 21) to "شهادت امام علی", (9 to 1) to "عید فطر", (11 to 10) to "عید قربان", (11 to 18) to "عید غدیر"
)

fun eventsOn(ms: Long): List<String> {
    if (!isFa) return emptyList()
    val p = Calendar.getInstance(ULocale("fa_IR@calendar=persian")).apply { timeInMillis = ms }
    val h = Calendar.getInstance(ULocale("ar_SA@calendar=islamic-umalqura")).apply { timeInMillis = ms }
    return listOfNotNull(
        solar[(p.get(Calendar.MONTH) + 1) to p.get(Calendar.DAY_OF_MONTH)],
        lunar[h.get(Calendar.MONTH) to h.get(Calendar.DAY_OF_MONTH)]
    )
}

/** Returns "امروز: X" or "N روز تا X" for the nearest event within 40 days. */
fun eventLabel(ms: Long): String? {
    for (i in 0..40) {
        val e = eventsOn(ms + i * 86_400_000L)
        if (e.isNotEmpty()) return if (i == 0) "امروز: ${e.first()}" else "${digits(i.toString())} روز تا ${e.first()}"
    }
    return null
}
