@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalLayoutApi::class)

package ir.goldiran.nexar.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

private val Accents = listOf(0xFF7A5AF8, 0xFF3CC4B0, 0xFFE6B45E, 0xFFEC4899, 0xFF3B82F6, 0xFFF0A35E).map { Color(it) }
private const val IDLE_MS = 3 * 60_000L

// Persian (Jalali) calendar and digits via ICU
private val timeFmt = SimpleDateFormat("HH:mm", ULocale("fa_IR@calendar=persian"))
private val dateFmt = SimpleDateFormat("EEEE d MMMM", ULocale("fa_IR@calendar=persian"))

private class PinAction(val title: String, val onPin: (String) -> Unit)

@Composable
fun LauncherScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs(ctx) }

    // ---- state ----
    var rev by remember { mutableIntStateOf(0) }            // bumped whenever prefs lists change
    var reload by remember { mutableIntStateOf(0) }         // bumped when apps are installed/removed
    var apps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    val inputs = remember { loadInputs(ctx) }
    var focusedApp by remember { mutableStateOf<AppItem?>(null) }
    var accentIdx by remember { mutableIntStateOf(0) }
    val firstTile = remember { FocusRequester() }

    var wallpaper by remember { mutableStateOf(prefs.wallpaper) }
    var previewSrc by remember { mutableStateOf(prefs.previewSrc) }
    var tvPkg by remember { mutableStateOf(prefs.tvPkg) }
    var cityIdx by remember { mutableIntStateOf(prefs.city) }
    var wallImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var target by remember { mutableStateOf<TvTarget?>(null) }
    var weather by remember { mutableStateOf(prefs.weather) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }

    var showCustomize by remember { mutableStateOf(false) }
    var showQuick by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppItem?>(null) }
    var pinAction by remember { mutableStateOf<PinAction?>(null) }
    var saver by remember { mutableStateOf(false) }
    var lastKey by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_LONG).show()
    fun setWallpaper(v: String) { wallpaper = v; prefs.wallpaper = v }
    fun noFilePicker() = toast("فایل‌منیجر روی این تلویزیون پیدا نشد")

    // ---- system pickers ----
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            setWallpaper("uri:$uri")
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            setWallpaper("folder:$uri")
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(prefs.exportJson().toByteArray()) } }.isSuccess
            toast(if (ok) "پشتیبان ذخیره شد" else "ذخیره نشد")
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { prefs.importJson(it.readText()) } ?: false
            }.getOrDefault(false)
            toast(if (ok) "تنظیمات بازیابی شد" else "فایل پشتیبان معتبر نیست")
            if (ok) (ctx as? Activity)?.recreate()
        }
    }

    // ---- derived lists ----
    val favorites = remember(rev) { prefs.favorites }
    val hidden = remember(rev) { prefs.hidden }
    val locked = remember(rev) { prefs.locked }
    val recents = remember(rev) { prefs.recents }
    val folders = remember(rev) { prefs.folders }
    val visible = remember(apps, hidden) { apps.filter { it.pkg !in hidden } }
    val byPkg = remember(visible) { visible.associateBy { it.pkg } }
    val favApps = remember(favorites, byPkg) { favorites.mapNotNull { byPkg[it] } }
    val recentApps = remember(recents, byPkg) { recents.mapNotNull { byPkg[it] } }
    val folderRows = remember(visible, folders) {
        Folders.map { f -> f to visible.filter { folders[it.pkg] == f.id } }.filter { it.second.isNotEmpty() }
    }
    // which row receives the initial focus
    val firstRow = when {
        favApps.isNotEmpty() -> "fav"
        recentApps.isNotEmpty() -> "rec"
        folderRows.isNotEmpty() -> "folder:${folderRows.first().first.id}"
        else -> "all"
    }

    // ---- actions ----
    fun doLaunch(app: AppItem) {
        launchIntent(ctx, app.intent)
        prefs.pushRecent(app.pkg); rev++
    }
    fun open(app: AppItem) {
        if (app.pkg in prefs.locked) {
            pinAction = PinAction("رمز را وارد کنید") { if (it == prefs.pin) doLaunch(app) else toast("رمز اشتباه است") }
        } else doLaunch(app)
    }
    fun toggleLock(app: AppItem) {
        val isLocked = app.pkg in prefs.locked
        fun apply() { prefs.locked = if (isLocked) prefs.locked - app.pkg else prefs.locked + app.pkg; rev++ }
        when {
            prefs.pin.isEmpty() -> pinAction = PinAction("یک رمز ۴ رقمی تعیین کنید") { prefs.pin = it; apply() }
            isLocked -> pinAction = PinAction("رمز را وارد کنید") { if (it == prefs.pin) apply() else toast("رمز اشتباه است") }
            else -> apply()
        }
    }

    // ---- effects ----
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { reload++ }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addDataScheme("package")
        }
        ContextCompat.registerReceiver(ctx, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    LaunchedEffect(reload) { apps = withContext(Dispatchers.IO) { loadApps(ctx) } }
    LaunchedEffect(apps.isNotEmpty(), firstRow) { if (apps.isNotEmpty()) { delay(200); runCatching { firstTile.requestFocus() } } }
    LaunchedEffect(wallpaper) {
        wallImage = null
        when {
            wallpaper.startsWith("uri:") -> wallImage = loadWallpaper(ctx, wallpaper.removePrefix("uri:"))
            wallpaper.startsWith("folder:") -> {
                val list = listImages(ctx, wallpaper.removePrefix("folder:"))
                var i = 0
                while (list.isNotEmpty()) {
                    wallImage = loadWallpaper(ctx, list[i % list.size]); i++
                    delay(30_000)
                }
            }
        }
    }
    LaunchedEffect(previewSrc) { target = withContext(Dispatchers.IO) { resolvePreview(ctx, previewSrc) } }
    LaunchedEffect(cityIdx) {
        while (true) {
            fetchWeather(Cities[cityIdx])?.let { weather = "${it.temp}|${it.code}"; prefs.weather = weather }
            delay(30 * 60_000L)
        }
    }
    LaunchedEffect(Unit) { update = checkUpdate(ctx) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            val dialogOpen = showCustomize || showQuick || menuApp != null || pinAction != null
            if (!saver && !dialogOpen && System.currentTimeMillis() - lastKey > IDLE_MS) saver = true
        }
    }

    val accent by animateColorAsState(Accents[accentIdx % Accents.size], tween(600), label = "accent")
    val now by produceState(Date()) { while (true) { value = Date(); delay(15_000) } }
    val presetIdx = wallpaper.removePrefix("preset:").toIntOrNull()?.coerceIn(0, Presets.lastIndex) ?: 0
    val dialogOpen = showCustomize || showQuick || menuApp != null || pinAction != null

    // ---- info strip (date events, prayer, weather) ----
    val dayKey = dateFmt.format(now)
    val occasionText = remember(dayKey) {
        val today = occasionsOn(now.time)
        if (today.isNotEmpty()) "امروز: " + today.joinToString(" · ") { it.title } + if (today.any { it.off }) " · تعطیل" else ""
        else nextOccasion(now.time)?.let { (n, o) -> "${n.fa()} روز تا ${o.title}" } ?: ""
    }
    val prayer = remember(now.time / 60_000, cityIdx) { nextPrayer(now.time, Cities[cityIdx]) }
    val prayerText = if (prayer.first.isEmpty()) "" else
        "${prayer.first} ${fmtHM(prayer.second)} · ${fmtRemaining(prayer.second - now.time)} دیگر"
    val weatherLine = weather.split("|").let { p ->
        val t = p.getOrNull(0)?.toIntOrNull(); val c = p.getOrNull(1)?.toIntOrNull()
        if (p.size == 2 && t != null && c != null) "${weatherEmoji(c)} ${t.fa()}° ${weatherText(c)} · ${Cities[cityIdx].name}" else ""
    }

    BackHandler { /* a home screen never exits */ }
    BackHandler(enabled = saver) { saver = false }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            Modifier.fillMaxSize().background(Night).onPreviewKeyEvent { ev ->
                lastKey = System.currentTimeMillis()
                when {
                    saver -> { saver = false; true }
                    ev.key == Key.Menu && ev.type == KeyEventType.KeyDown && focusedApp != null -> { menuApp = focusedApp; true }
                    else -> false
                }
            }
        ) {
            // ---- wallpaper (blurred behind dialogs on Android 12+) ----
            Box(Modifier.fillMaxSize().then(if (dialogOpen) Modifier.blur(18.dp) else Modifier)) {
                if (presetIdx > 0) Box(Modifier.fillMaxSize().background(Brush.linearGradient(Presets[presetIdx].colors)))
                if (wallImage == null) Aurora(accent, if (presetIdx == 0) 1f else 0.45f)
                Crossfade(targetState = wallImage, animationSpec = tween(900), label = "wall") { img ->
                    if (img != null) {
                        Box(Modifier.fillMaxSize()) {
                            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66080A12), Color(0xE6080A12)))))
                        }
                    }
                }
            }

            Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 24.dp)) {
                TopBar(
                    time = timeFmt.format(now), date = dateFmt.format(now),
                    updateLabel = update?.let { "به‌روزرسانی ${it.version.fa()}" },
                    onUpdate = { update?.let { downloadAndInstall(ctx, it); toast("دانلود شروع شد") } },
                    onCustomize = { showCustomize = true },
                    onQuick = { showQuick = true }
                )

                // ---- hero: title + info pills, live TV window ----
                Row(Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (focusedApp == null) "گلدیران نکسار" else "برنامه", color = Gold,
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Crossfade(targetState = focusedApp?.label ?: "خوش آمدید", animationSpec = tween(300), label = "title") { t ->
                            Text(t, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            InfoPill(dayKey)
                            if (occasionText.isNotEmpty()) InfoPill(occasionText)
                            if (prayerText.isNotEmpty()) InfoPill(prayerText)
                            if (weatherLine.isNotEmpty()) InfoPill(weatherLine)
                        }
                    }
                    if (previewSrc != "off") {
                        LivePreview(
                            target = target,
                            onFocus = { focusedApp = null },
                            onClick = {
                                if (!openLiveTv(ctx, tvPkg, previewSrc)) toast("برنامه‌ی تلویزیون پیدا نشد؛ از «شخصی‌سازی» انتخابش کنید")
                            }
                        )
                    }
                }

                // ---- rows ----
                LazyColumn(Modifier.fillMaxWidth().height(250.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    fun row(key: String, title: String, list: List<AppItem>) = item(key = key) {
                        AppRow(
                            title, list, locked, if (key == firstRow) firstTile else null,
                            onFocus = { a, _ -> focusedApp = a; accentIdx = apps.indexOf(a).coerceAtLeast(0) },
                            onOpen = { open(it) }, onMenu = { menuApp = it }
                        )
                    }
                    if (favApps.isNotEmpty()) row("fav", "علاقه‌مندی‌ها", favApps)
                    if (recentApps.isNotEmpty()) row("rec", "اخیراً استفاده شده", recentApps)
                    folderRows.forEach { (f, list) -> row("folder:${f.id}", "پوشه‌ی ${f.fa}", list) }
                    row("all", "همه‌ی برنامه‌ها", visible)
                    if (inputs.isNotEmpty()) item(key = "inputs") {
                        Column {
                            SectionTitle("ورودی‌ها")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                                itemsIndexed(inputs) { _, input ->
                                    Chip(input.label, onFocus = { focusedApp = null }) { openInput(ctx, input.id) }
                                }
                            }
                        }
                    }
                }
            }

            if (saver) ScreenSaver(timeFmt.format(now), dateFmt.format(now), prayerText)
        }

        // ---- dialogs ----
        if (showCustomize) {
            CustomizeDialog(
                apps = apps, inputs = inputs, wallpaper = wallpaper, previewSrc = previewSrc, tvPkg = tvPkg,
                cityIdx = cityIdx, hasHidden = hidden.isNotEmpty(),
                updateText = update?.let { "نسخه‌ی ${it.version.fa()} موجود است" } ?: "بررسی به‌روزرسانی",
                onWallpaper = ::setWallpaper,
                onPickImage = { try { imagePicker.launch(arrayOf("image/*")) } catch (e: Exception) { noFilePicker() } },
                onPickFolder = { try { folderPicker.launch(null) } catch (e: Exception) { noFilePicker() } },
                onPreview = { previewSrc = it; prefs.previewSrc = it },
                onTvPkg = { tvPkg = it; prefs.tvPkg = it },
                onCity = { cityIdx = it; prefs.city = it },
                onUnhideAll = { prefs.hidden = emptyList(); rev++ },
                onCheckUpdate = {
                    val u = update
                    if (u != null) { downloadAndInstall(ctx, u); toast("دانلود شروع شد") }
                    else scope.launch {
                        val found = checkUpdate(ctx)
                        if (found != null) { update = found; toast("نسخه‌ی ${found.version.fa()} موجود است") }
                        else toast(if (GITHUB_REPO.startsWith("YOUR_USER")) "ابتدا GITHUB_REPO را در Config.kt تنظیم کنید" else "نسخه‌ی شما به‌روز است")
                    }
                },
                onExport = { try { exporter.launch("NexarLauncher-backup.json") } catch (e: Exception) { noFilePicker() } },
                onImport = { try { importer.launch(arrayOf("application/json", "text/plain", "*/*")) } catch (e: Exception) { noFilePicker() } },
                onDismiss = { showCustomize = false }
            )
        }
        if (showQuick) QuickPanel(ctx) { showQuick = false }
        menuApp?.let { app ->
            AppMenuDialog(
                app = app, isFav = app.pkg in favorites, isLocked = app.pkg in locked, folder = folders[app.pkg],
                onFav = { prefs.favorites = if (app.pkg in favorites) favorites - app.pkg else favorites + app.pkg; rev++; menuApp = null },
                onFolder = { f ->
                    prefs.folders = folders.toMutableMap().apply { if (f == null) remove(app.pkg) else put(app.pkg, f) }
                    rev++; menuApp = null
                },
                onLock = { menuApp = null; toggleLock(app) },
                onHide = { prefs.hidden = hidden + app.pkg; prefs.favorites = favorites - app.pkg; rev++; menuApp = null; focusedApp = null },
                onDismiss = { menuApp = null }
            )
        }
        pinAction?.let { a -> PinDialog(a.title, onDone = { pinAction = null; a.onPin(it) }, onDismiss = { pinAction = null }) }
    }
}

/** Slowly drifting colored glows behind everything. */
@Composable
private fun Aurora(color: Color, strength: Float) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(23_000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
        listOf(color.copy(alpha = 0.55f * strength), Color.Transparent),
        center = Offset(300f + 900f * a, 350f + 250f * a), radius = 1400f)))
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(
        listOf(Gold.copy(alpha = 0.18f * strength), Color.Transparent),
        center = Offset(1500f - 800f * b, 800f - 300f * b), radius = 1100f)))
}

@Composable
private fun AppRow(
    title: String,
    list: List<AppItem>,
    locked: List<String>,
    requester: FocusRequester?,
    onFocus: (AppItem, Int) -> Unit,
    onOpen: (AppItem) -> Unit,
    onMenu: (AppItem) -> Unit
) {
    Column {
        SectionTitle(title)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        ) {
            itemsIndexed(list, key = { _, a -> a.pkg }) { i, app ->
                AppTile(
                    app = app, locked = app.pkg in locked,
                    modifier = if (i == 0 && requester != null) Modifier.focusRequester(requester) else Modifier,
                    onFocus = { onFocus(app, i) }, onClick = { onOpen(app) }, onLongClick = { onMenu(app) }
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    time: String, date: String, updateLabel: String?,
    onUpdate: () -> Unit, onCustomize: () -> Unit, onQuick: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).background(Gold.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
            Text("G", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        Spacer(Modifier.width(12.dp))
        Text("نکسار", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
        Spacer(Modifier.width(6.dp))
        Text("گلدیران", color = Muted, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        if (updateLabel != null) { Chip(updateLabel, selected = true, onClick = onUpdate); Spacer(Modifier.width(10.dp)) }
        Chip("شخصی‌سازی", onClick = onCustomize)
        Spacer(Modifier.width(10.dp))
        Chip("تنظیمات سریع", onClick = onQuick)
        Spacer(Modifier.width(24.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(time, color = Color.White, fontSize = 26.sp)
            Text(date, color = Muted, fontSize = 13.sp, textAlign = TextAlign.End)
        }
    }
}
