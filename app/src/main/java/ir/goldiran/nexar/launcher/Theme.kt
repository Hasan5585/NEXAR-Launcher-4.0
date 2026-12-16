
package ir.goldiran.nexar.launcher

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

fun loadFontFamily(ctx: Context): FontFamily {
    val files = runCatching {
        ctx.assets.list("fonts")?.toList()
    }.getOrNull() ?: emptyList()

    val fonts = buildList {
        if ("Vazirmatn-Regular.ttf" in files) {
            add(
                Font(
                    "fonts/Vazirmatn-Regular.ttf",
                    ctx.assets,
                    FontWeight.Normal
                )
            )
        }

        if ("Vazirmatn-Bold.ttf" in files) {
            add(
                Font(
                    "fonts/Vazirmatn-Bold.ttf",
                    ctx.assets,
                    FontWeight.Bold
                )
            )
        }
    }

    return if (fonts.isEmpty()) {
        FontFamily.Default
    } else {
        FontFamily(fonts)
    }
}
