
package ir.goldiran.nexar.launcher

import android.icu.util.Calendar
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale

data class Occasion(val title: String, val off: Boolean)

private data class Ev(
    val m: Int,
    val d: Int,
    val title: String,
    val off: Boolean
)

private val JALALI = listOf(
    Ev(1, 1, "نوروز", true),
    Ev(1, 2, "نوروز", true),
    Ev(1, 3, "نوروز", true),
    Ev(1, 4, "نوروز", true),
    Ev(1, 12, "روز جمهوری اسلامی", true),
    Ev(1, 13, "سیزده‌به‌در", true),
    Ev(3, 14, "رحلت امام خمینی", true),
    Ev(3, 15, "قیام ۱۵ خرداد", true),
    Ev(11, 22, "پیروزی انقلاب اسلامی", true),
    Ev(12, 29, "ملی شدن صنعت نفت", true)
)

private val HIJRI = listOf(
    Ev(1, 9, "تاسوعای حسینی", true),
    Ev(1, 10, "عاشورای حسینی", true),
    Ev(2, 20, "اربعین حسینی", true),
    Ev(2, 28, "رحلت پیامبر و شهادت امام حسن (ع)", true),
    Ev(2, 29, "شهادت امام رضا (ع)", true),
    Ev(3, 17, "میلاد پیامبر و امام صادق (ع)", true),
    Ev(6, 3, "شهادت حضرت فاطمه (س)", true),
    Ev(7, 13, "ولادت امام علی (ع)", true),
    Ev(7, 27, "مبعث پیامبر", true),
    Ev(8, 3, "ولادت امام حسین (ع)", false),
    Ev(8, 15, "نیمه شعبان", true),
    Ev(9, 15, "ولادت امام حسن (ع)", false),
    Ev(9, 21, "شهادت امام علی (ع)", true),
    Ev(10, 1, "عید سعید فطر", true),
    Ev(10, 2, "تعطیل عید فطر", true),
    Ev(10, 25, "شهادت امام صادق (ع)", true),
    Ev(12, 10, "عید سعید قربان", true),
    Ev(12, 18, "عید غدیر خم", true)
)

private fun createPersianCalendar(ms: Long): Calendar {
    return Calendar.getInstance(
        ULocale("fa_IR@calendar=persian")
    ).apply {
        timeInMillis = ms
    }
}

fun occasionsOn(ms: Long): List<Occasion> {
    val p = createPersianCalendar(ms)

    val h = IslamicCalendar().apply {
        timeInMillis = ms
    }

    val pm = p.get(Calendar.MONTH) + 1
    val pd = p.get(Calendar.DAY_OF_MONTH)

    val hm = h.get(Calendar.MONTH) + 1
    val hd = h.get(Calendar.DAY_OF_MONTH)

    val out = mutableListOf<Occasion>()

    JALALI.filter { it.m == pm && it.d == pd }
        .forEach {
            out.add(Occasion(it.title, it.off))
        }

    HIJRI.filter { it.m == hm && it.d == hd }
        .forEach {
            out.add(Occasion(it.title, it.off))
        }

    if (p.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
        out.add(Occasion("جمعه", true))
    }

    return out
}

fun nextOccasion(
    ms: Long,
    days: Int = 60
): Pair<Int, Occasion>? {
    for (i in 1..days) {
        val futureTime = ms + i * 86_400_000L

        val list = occasionsOn(futureTime)
            .filter { it.title != "جمعه" }

        val pick = list.firstOrNull { it.off }
            ?: list.firstOrNull()

        if (pick != null) {
            return Pair(i, pick)
        }
    }

    return null
}
