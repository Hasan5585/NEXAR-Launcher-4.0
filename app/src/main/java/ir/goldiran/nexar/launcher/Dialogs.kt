@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalLayoutApi::class)

package ir.goldiran.nexar.launcher

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

private val PanelColor = Color(0xF2111426)

@Composable
private fun AutoFocus(requester: FocusRequester) {
    LaunchedEffect(Unit) { runCatching { requester.requestFocus() } }
}

@Composable
fun CustomizeDialog(
    apps: List<AppItem>,
    inputs: List<InputItem>,
    wallpaper: String,
    previewSrc: String,
    tvPkg: String,
    cityIdx: Int,
    hasHidden: Boolean,
    updateText: String,
    onWallpaper: (String) -> Unit,
    onPickImage: () -> Unit,
    onPickFolder: () -> Unit,
    onPreview: (String) -> Unit,
    onTvPkg: (String) -> Unit,
    onCity: (Int) -> Unit,
    onUnhideAll: () -> Unit,
    onCheckUpdate: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    AutoFocus(first)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.86f).fillMaxHeight(0.92f)
                .background(PanelColor, RoundedCornerShape(28.dp)).padding(28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("شخصی‌سازی", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)

            SectionTitle("وال‌پیپر")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(6.dp)) {
                itemsIndexed(Presets) { i, p ->
                    WallpaperSwatch(
                        p, selected = wallpaper == "preset:$i",
                        modifier = if (i == 0) Modifier.focusRequester(first) else Modifier
                    ) { onWallpaper("preset:$i") }
                }
                item { Chip("انتخاب عکس از حافظه…", selected = wallpaper.startsWith("uri:")) { onPickImage() } }
                item { Chip("اسلایدشو از یک پوشه…", selected = wallpaper.startsWith("folder:")) { onPickFolder() } }
            }

            SectionTitle("پیش‌نمایش زنده‌ی تلویزیون")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("کانال‌های دیجیتال", selected = previewSrc == "tuner") { onPreview("tuner") }
                inputs.forEach { inp -> Chip(inp.label, selected = previewSrc == inp.id) { onPreview(inp.id) } }
                Chip("خاموش", selected = previewSrc == "off") { onPreview("off") }
            }

            SectionTitle("برنامه‌ی تلویزیون (با انتخاب پنجره‌ی پخش باز می‌شود)")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(6.dp)) {
                item { Chip("خودکار", selected = tvPkg.isEmpty()) { onTvPkg("") } }
                itemsIndexed(apps) { _, a -> Chip(a.label, selected = tvPkg == a.pkg) { onTvPkg(a.pkg) } }
            }

            SectionTitle("شهر (اوقات شرعی و آب‌وهوا)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Cities.forEachIndexed { i, c -> Chip(c.name, selected = cityIdx == i) { onCity(i) } }
            }

            SectionTitle("نگهداری")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(updateText, onClick = onCheckUpdate)
                Chip("پشتیبان‌گیری از تنظیمات", onClick = onExport)
                Chip("بازیابی تنظیمات", onClick = onImport)
                if (hasHidden) Chip("نمایش برنامه‌های مخفی", onClick = onUnhideAll)
            }
            Spacer(Modifier.height(4.dp))
            Chip("بستن", onClick = onDismiss)
        }
    }
}

@Composable
fun AppMenuDialog(
    app: AppItem,
    isFav: Boolean,
    isLocked: Boolean,
    folder: String?,
    onFav: () -> Unit,
    onFolder: (String?) -> Unit,
    onLock: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    AutoFocus(first)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.background(PanelColor, RoundedCornerShape(24.dp)).padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(app.label, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Chip(if (isFav) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها", Modifier.focusRequester(first), onClick = onFav)
            SectionTitle("پوشه")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Folders.forEach { f -> Chip(f, selected = folder == f) { onFolder(f) } }
                Chip("بدون پوشه", selected = folder == null) { onFolder(null) }
            }
            Chip(if (isLocked) "برداشتن قفل رمزدار" else "قفل رمزدار", onClick = onLock)
            Chip("مخفی کردن", onClick = onHide)
            Chip("بستن", onClick = onDismiss)
        }
    }
}

/** 4-digit PIN keypad. Calls [onDone] with the entered code; the caller decides what it means. */
@Composable
fun PinDialog(title: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    val first = remember { FocusRequester() }
    AutoFocus(first)
    LaunchedEffect(pin) { if (pin.length == 4) onDone(pin) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.background(PanelColor, RoundedCornerShape(24.dp)).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("●".repeat(pin.length) + "○".repeat(4 - pin.length), color = Gold, fontSize = 28.sp)
            listOf("123", "456", "789").forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { ch ->
                        Chip(ch.toString().fa(), if (ch == '1') Modifier.focusRequester(first) else Modifier) {
                            if (pin.length < 4) pin += ch
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("حذف") { pin = pin.dropLast(1) }
                Chip("۰") { if (pin.length < 4) pin += "0" }
                Chip("لغو", onClick = onDismiss)
            }
        }
    }
}

/** Shortcuts to the system settings screens that matter on a TV. */
@Composable
fun QuickPanel(ctx: Context, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    AutoFocus(first)
    val items = listOf(
        "وای‌فای" to Settings.ACTION_WIFI_SETTINGS,
        "بلوتوث" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "صدا" to Settings.ACTION_SOUND_SETTINGS,
        "تصویر و نمایشگر" to Settings.ACTION_DISPLAY_SETTINGS,
        "تاریخ و ساعت" to Settings.ACTION_DATE_SETTINGS,
        "حافظه" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        "برنامه‌ها" to Settings.ACTION_APPLICATION_SETTINGS,
        "همه‌ی تنظیمات" to Settings.ACTION_SETTINGS
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.background(PanelColor, RoundedCornerShape(24.dp)).padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("تنظیمات سریع", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEachIndexed { i, (label, action) ->
                    Chip(label, if (i == 0) Modifier.focusRequester(first) else Modifier) {
                        launchIntent(ctx, Intent(action)); onDismiss()
                    }
                }
            }
            Chip("بستن", onClick = onDismiss)
        }
    }
}
