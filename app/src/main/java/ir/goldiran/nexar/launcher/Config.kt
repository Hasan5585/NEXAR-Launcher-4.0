package ir.goldiran.nexar.launcher

/** Set to "owner/repo" of your GitHub repository to enable in-app updates from Releases. */
const val GITHUB_REPO = "YOUR_USER/NexarLauncher"

/** Fixed app folders shown as their own rows. */
internal val Folders = listOf("رسانه", "بازی", "ابزار")

data class City(val name: String, val lat: Double, val lng: Double)

val Cities = listOf(
    City("تهران", 35.6892, 51.3890), City("مشهد", 36.2605, 59.6168), City("اصفهان", 32.6546, 51.6680),
    City("شیراز", 29.5918, 52.5837), City("تبریز", 38.0962, 46.2738), City("اهواز", 31.3183, 48.6706),
    City("قم", 34.6401, 50.8764), City("کرج", 35.8400, 50.9391), City("رشت", 37.2808, 49.5832),
    City("کرمان", 30.2839, 57.0834), City("یزد", 31.8974, 54.3569), City("ارومیه", 37.5527, 45.0761)
)

fun String.fa(): String = map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
fun Int.fa(): String = toString().fa()
