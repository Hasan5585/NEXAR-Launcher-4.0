package ir.goldiran.nexar.launcher

import java.util.Calendar
import java.util.TimeZone

private fun sinD(x: Double) = Math.sin(Math.toRadians(x))
private fun cosD(x: Double) = Math.cos(Math.toRadians(x))
private fun acosD(x: Double) = Math.toDegrees(Math.acos(x.coerceIn(-1.0, 1.0)))
private fun fixAngle(a: Double) = a - 360 * Math.floor(a / 360)
private fun fixHour(h: Double) = h - 24 * Math.floor(h / 24)

private fun julian(y0: Int, m0: Int, d: Int): Double {
    var y = y0; var m = m0
    if (m <= 2) { y -= 1; m += 12 }
    val a = Math.floor(y / 100.0)
    val b = 2 - a + Math.floor(a / 4.0)
    return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5
}

/** Returns (declination, equation of time) for a Julian date. */
private fun sun(jd: Double): Pair<Double, Double> {
    val dd = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * dd)
    val q = fixAngle(280.459 + 0.98564736 * dd)
    val l = fixAngle(q + 1.915 * sinD(g) + 0.020 * sinD(2 * g))
    val e = 23.439 - 0.00000036 * dd
    val ra = Math.toDegrees(Math.atan2(cosD(e) * sinD(l), cosD(l))) / 15
    val eqt = q / 15 - fixHour(ra)
    val decl = Math.toDegrees(Math.asin(sinD(e) * sinD(l)))
    return decl to eqt
}

/** Local hours of: fajr(17.7°), sunrise, dhuhr, maghrib(4.5° after sunset) — Tehran / Jafari method. */
fun prayerHours(year: Int, month: Int, day: Int, lat: Double, lng: Double, tz: Double): DoubleArray {
    val jd = julian(year, month, day) - lng / (15.0 * 24.0)
    val adj = tz - lng / 15.0
    fun angleTime(angle: Double, portion: Double, ccw: Boolean): Double {
        val (decl, eqt) = sun(jd + portion)
        val noon = fixHour(12 - eqt)
        val t = acosD((-sinD(angle) - sinD(decl) * sinD(lat)) / (cosD(decl) * cosD(lat))) / 15
        return noon + if (ccw) -t else t
    }
    val dhuhr = fixHour(12 - sun(jd + 0.5).second)
    return doubleArrayOf(
        angleTime(17.7, 5 / 24.0, true) + adj,
        angleTime(0.833, 6 / 24.0, true) + adj,
        dhuhr + adj,
        angleTime(4.5, 18 / 24.0, false) + adj
    )
}

/** Next prayer after [nowMs] as name to epoch millis. */
fun nextPrayer(nowMs: Long, city: City): Pair<String, Long> {
    val tz = TimeZone.getDefault().getOffset(nowMs) / 3_600_000.0
    val names = listOf("اذان صبح", "طلوع آفتاب", "اذان ظهر", "اذان مغرب")
    for (offset in 0..1) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, offset)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val h = prayerHours(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
            city.lat, city.lng, tz)
        for (i in 0..3) {
            val t = cal.timeInMillis + (h[i] * 3_600_000).toLong()
            if (t > nowMs) return names[i] to t
        }
    }
    return "" to nowMs
}

fun fmtHM(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)).fa()
}

fun fmtRemaining(ms: Long): String {
    val mins = (ms / 60_000).toInt().coerceAtLeast(0)
    val h = mins / 60; val m = mins % 60
    return if (h > 0) "${h.fa()} ساعت و ${m.fa()} دقیقه" else "${m.fa()} دقیقه"
}
