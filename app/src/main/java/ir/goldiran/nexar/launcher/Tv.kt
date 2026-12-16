package ir.goldiran.nexar.launcher

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.Uri

data class TvTarget(val inputId: String, val uri: Uri)

/**
 * Finds what the small live preview should tune to.
 * Tuner channels can only be read when the app holds READ_TV_LISTINGS
 * (system/privileged app); otherwise this returns null and the UI shows a placeholder.
 */
fun resolvePreview(ctx: Context, src: String): TvTarget? = try {
    val tm = ctx.getSystemService(Context.TV_INPUT_SERVICE) as TvInputManager
    when (src) {
        "off" -> null
        "tuner" -> {
            val tuners = tm.tvInputList.filter { it.type == TvInputInfo.TYPE_TUNER }.map { it.id }.toSet()
            ctx.contentResolver.query(
                TvContract.Channels.CONTENT_URI,
                arrayOf(TvContract.Channels._ID, TvContract.Channels.COLUMN_INPUT_ID),
                null, null, null
            )?.use { c ->
                var found: TvTarget? = null
                while (found == null && c.moveToNext()) {
                    val input = c.getString(1)
                    if (input in tuners) found = TvTarget(input, TvContract.buildChannelUri(c.getLong(0)))
                }
                found
            }
        }
        else -> TvTarget(src, TvContract.buildChannelUriForPassthroughInput(src))
    }
} catch (e: Exception) {
    null
}

/** Opens live TV: chosen TV app, then the passthrough input, then the system Live TV, then known packages. */
fun openLiveTv(ctx: Context, tvPkg: String, previewSrc: String): Boolean {
    val pm = ctx.packageManager
    if (tvPkg.isNotEmpty()) {
        val i = pm.getLeanbackLaunchIntentForPackage(tvPkg) ?: pm.getLaunchIntentForPackage(tvPkg)
        if (i != null && launchIntent(ctx, i)) return true
    }
    val src = previewSrc
    if (src != "tuner" && src != "off") {
        if (launchIntent(ctx, Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(src)))) return true
    }
    if (launchIntent(ctx, Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI))) return true
    for (pkg in listOf("com.google.android.tv", "com.android.tv")) {
        val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        if (i != null && launchIntent(ctx, i)) return true
    }
    return false
}
