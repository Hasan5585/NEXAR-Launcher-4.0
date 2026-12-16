@file:OptIn(ExperimentalTvMaterial3Api::class)

package ir.goldiran.nexar.launcher

import android.media.tv.TvView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

internal val Gold = Color(0xFFE6B45E)
internal val Night = Color(0xFF080A12)
internal val Muted = Color(0xFFB4B0C0)
internal val GlassFill = Color(0x1FFFFFFF)
internal val GlassBorder = Color(0x33FFFFFF)

@Composable
internal fun SectionTitle(text: String) =
    Text(text, color = Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

/** Frosted-glass pill used for buttons and options. */
@Composable
internal fun Chip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onFocus: () -> Unit = {},
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocus() },
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        border = ClickableSurfaceDefaults.border(border = Border(BorderStroke(1.dp, GlassBorder), shape = shape)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Gold.copy(alpha = 0.35f) else GlassFill,
            contentColor = Color.White,
            focusedContainerColor = Color.White, focusedContentColor = Night
        )
    ) {
        Text(
            (if (selected) "✓ " else "") + label, fontSize = 15.sp, maxLines = 1,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
        )
    }
}

/** Small read-only info capsule (date, occasion, prayer time, weather). */
@Composable
internal fun InfoPill(text: String) {
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.background(GlassFill, shape).border(1.dp, GlassBorder, shape).padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(text, color = Color.White, fontSize = 14.sp)
    }
}

/** 16:9 app tile: the app's own banner when available, otherwise a tinted tile with its icon. */
@Composable
internal fun AppTile(
    app: AppItem,
    locked: Boolean,
    modifier: Modifier,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier.size(width = 160.dp, height = 90.dp)
                .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocus() },
            shape = ClickableSurfaceDefaults.shape(shape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(1.dp, GlassBorder), shape = shape),
                focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = shape)
            ),
            colors = ClickableSurfaceDefaults.colors(containerColor = GlassFill)
        ) {
            Box(Modifier.fillMaxSize()) {
                val banner = app.banner
                if (banner != null) {
                    Image(banner, app.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    val hue = Math.floorMod(app.pkg.hashCode(), 360).toFloat()
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(Color.hsv(hue, 0.45f, 0.45f), Color.hsv((hue + 40f) % 360f, 0.5f, 0.22f)))
                        ),
                        contentAlignment = Alignment.Center
                    ) { Image(app.icon, app.label, Modifier.size(52.dp)) }
                }
                if (locked) Text("🔒", fontSize = 14.sp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(160.dp).alpha(if (focused) 1f else 0.55f), textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun WallpaperSwatch(preset: Preset, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            modifier = modifier.size(width = 128.dp, height = 72.dp),
            shape = ClickableSurfaceDefaults.shape(shape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
            border = ClickableSurfaceDefaults.border(
                border = if (selected) Border(BorderStroke(2.dp, Gold), shape = shape) else Border.None,
                focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = shape)
            )
        ) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(preset.colors)))
        }
        Spacer(Modifier.height(4.dp))
        Text((if (selected) "✓ " else "") + preset.name, color = Muted, fontSize = 12.sp)
    }
}

/** Small live-TV window. Muted; OK opens full live TV. */
@Composable
internal fun LivePreview(target: TvTarget?, onFocus: () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        modifier = Modifier.size(width = 300.dp, height = 169.dp).onFocusChanged { if (it.isFocused) onFocus() },
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, GlassBorder), shape = shape),
            focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = shape)
        ),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color(0xFF0E1120))
    ) {
        Box(Modifier.fillMaxSize()) {
            if (target != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { c -> TvView(c).apply { isFocusable = false; setStreamVolume(0f) } },
                    update = { tv -> if (tv.tag != target) { tv.tag = target; tv.tune(target.inputId, target.uri) } },
                    onRelease = { it.reset() }
                )
            } else {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📺", fontSize = 34.sp)
                    Text("پیش‌نمایش زنده در دسترس نیست", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
            Row(
                Modifier.align(Alignment.TopEnd).padding(10.dp)
                    .background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).background(Color(0xFFEF4444), CircleShape))
                Spacer(Modifier.width(6.dp))
                Text("تلویزیون زنده", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
