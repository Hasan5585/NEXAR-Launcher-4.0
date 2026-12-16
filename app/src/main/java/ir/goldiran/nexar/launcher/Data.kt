package ir.goldiran.nexar.launcher

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** [banner] is the app's 16:9 Leanback banner when it ships one, otherwise null (icon tile is drawn). */
data class AppItem(
    val label: String, val pkg: String, val icon: ImageBitmap, val banner: ImageBitmap?, val intent: Intent
)
data class InputItem(val label: String, val id: String)

fun loadApps(ctx: Context): List<AppItem> {
    val pm = ctx.packageManager
    fun main(cat: String) = Intent(Intent.ACTION_MAIN).addCategory(cat)
    val found = pm.queryIntentActivities(main(Intent.CATEGORY_LEANBACK_LAUNCHER), 0) +
        pm.queryIntentActivities(main(Intent.CATEGORY_LAUNCHER), 0)
    return found
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != ctx.packageName }
        .mapNotNull { ri ->
            val pkg = ri.activityInfo.packageName
            val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: pm.getLaunchIntentForPackage(pkg)
                ?: return@mapNotNull null
            val banner = runCatching {
                (ri.activityInfo.loadBanner(pm) ?: ri.activityInfo.applicationInfo.loadBanner(pm))
                    ?.toBitmap(320, 180)?.asImageBitmap()
            }.getOrNull()
            AppItem(
                label = ri.loadLabel(pm).toString(), pkg = pkg,
                icon = ri.loadIcon(pm).toBitmap(160, 160).asImageBitmap(),
                banner = banner, intent = intent
            )
        }
        .sortedBy { it.label }
}

fun loadInputs(ctx: Context): List<InputItem> = try {
    val tm = ctx.getSystemService(Context.TV_INPUT_SERVICE) as TvInputManager
    tm.tvInputList
        .filter { it.isPassthroughInput }
        .map { InputItem(it.loadLabel(ctx)?.toString() ?: it.id, it.id) }
} catch (e: Exception) {
    emptyList()
}

fun launchIntent(ctx: Context, intent: Intent): Boolean = try {
    ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: Exception) {
    false // app missing or blocked: never crash the home screen
}

fun openInput(ctx: Context, id: String) =
    launchIntent(ctx, Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(id)))
