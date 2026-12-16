package ir.goldiran.nexar.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Preset 0 is the dynamic one: its glow color follows the focused app. */
data class Preset(val name: String, val colors: List<Color>)

val Presets = listOf(
    Preset("رنگ پویا", listOf(Color(0xFF080A12), Color(0xFF080A12))),
    Preset("شب طلایی", listOf(Color(0xFF2B1055), Color(0xFF8A5A1E), Color(0xFF080A12))),
    Preset("اقیانوس", listOf(Color(0xFF021B33), Color(0xFF0E6E8C), Color(0xFF05101E))),
    Preset("جنگل", listOf(Color(0xFF06241A), Color(0xFF2E7D54), Color(0xFF050F0B))),
    Preset("آتشفشان", listOf(Color(0xFF2A0A0A), Color(0xFFB4421A), Color(0xFF0D0505))),
    Preset("بنفش", listOf(Color(0xFF1A1038), Color(0xFF6A4FE0), Color(0xFF080A12))),
    Preset("خاکستری", listOf(Color(0xFF14161C), Color(0xFF3A3F4D), Color(0xFF0A0B0F)))
)

/** Decodes a user-picked image downscaled to ~1920px wide to keep TV memory low. */
suspend fun loadWallpaper(ctx: Context, uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val u = Uri.parse(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 1920) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
    }.getOrNull()
}

/** Image URIs inside a user-picked folder (shuffled) for the slideshow wallpaper. */
suspend fun listImages(ctx: Context, tree: String): List<String> = withContext(Dispatchers.IO) {
    runCatching {
        DocumentFile.fromTreeUri(ctx, Uri.parse(tree))?.listFiles()
            ?.filter { it.type?.startsWith("image/") == true }
            ?.map { it.uri.toString() }
            ?.shuffled() ?: emptyList()
    }.getOrDefault(emptyList())
}
