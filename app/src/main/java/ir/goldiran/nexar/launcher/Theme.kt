package ir.goldiran.nexar.launcher

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Uses assets/fonts/Vazirmatn-*.ttf when present (CI downloads them), otherwise the system font. */
fun loadFontFamily(ctx: Context): FontFamily {
    val files = runCatching { ctx.assets.list("fonts")?.toList() }.getOrNull() ?: emptyList()
    val fonts = buildList {
        if ("Vazirmatn-Regular.ttf" in files) add(Font(ctx.assets, "fonts/Vazirmatn-Regular.ttf", FontWeight.Normal))
        if ("Vazirmatn-Bold.ttf" in files) add(Font(ctx.assets, "fonts/Vazirmatn-Bold.ttf", FontWeight.Bold))
    }
    return if (fonts.isEmpty()) FontFamily.Default else FontFamily(fonts)
}
