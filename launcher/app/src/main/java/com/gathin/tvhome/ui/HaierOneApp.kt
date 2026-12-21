package com.gathin.tvhome.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.net.wifi.WifiManager
import android.bluetooth.BluetoothManager
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.tvhome.R
import com.gathin.tvhome.TvApp
import com.gathin.tvhome.LauncherUiAction
import android.media.tv.TvInputInfo
import com.gathin.tvhome.OnePrayer
import com.gathin.tvhome.PrayerLocation
import com.gathin.tvhome.PrayerDay
import com.gathin.tvhome.OneRemoteServer
import com.gathin.tvhome.PrayerAlarmReceiver
import java.time.LocalDate
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Page { HOME, LIBRARY, SEARCH, INPUTS, SETTINGS }
private enum class SettingsSection { DISPLAY, APPEARANCE, SOUND, PRAYER, REMOTE, SYSTEM }

@Composable
fun HaierOneApp(
    apps: List<TvApp>,
    inputInfos: List<TvInputInfo>,
    onSelectInput: (TvInputInfo) -> Unit = {},
    uiAction: LauncherUiAction? = null,
    onUiActionConsumed: () -> Unit = {},
    onLaunch: (TvApp) -> Unit,
    onOpenTvInputs: () -> Unit,
    volumeLevel: Int,
    volumeMax: Int,
    volumeVisible: Boolean,
    volumeEventId: Int,
    onHardwareAction: (Int) -> Unit = {},
    remoteServerRunning: Boolean = false,
    remoteIp: String = "غير متصل",
    remotePin: String = "------",
    onRemoteToggle: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("oneos_preferences", Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf(Page.HOME) }
    val homeFocusRequester = remember { FocusRequester() }
    var selectedSection by remember { mutableStateOf(SettingsSection.DISPLAY) }
    var selectedSize by remember { mutableFloatStateOf(prefs.getFloat("screen_size", 55f).coerceIn(27f, 55f)) }
    var offsetX by remember { mutableFloatStateOf(prefs.getFloat("offset_x", 0f)) }
    var offsetY by remember { mutableFloatStateOf(prefs.getFloat("offset_y", 0f)) }
    var tiltX by remember { mutableFloatStateOf(prefs.getFloat("tilt_x", 0f)) }
    var tiltY by remember { mutableFloatStateOf(prefs.getFloat("tilt_y", 0f)) }
    var oled by remember { mutableStateOf(prefs.getBoolean("oled_mode", false)) }
    var soundEnabled by remember { mutableStateOf(prefs.getBoolean("click_sound", true)) }
    var clock by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var selectedAccent by remember { mutableStateOf(Color(0xFF7898C8)) }
    val animatedAccent by androidx.compose.animation.animateColorAsState(selectedAccent, animationSpec = tween(420), label = "ambientAccent")
    var prayerEnabled by remember { mutableStateOf(prefs.getBoolean("prayer_enabled", true)) }
    var prayerCity by remember { mutableStateOf(prefs.getString("prayer_city", "أحد المسارحة") ?: "أحد المسارحة") }
    var prayerLatitude by remember { mutableStateOf(prefs.getString("prayer_latitude", "") ?: "") }
    var prayerLongitude by remember { mutableStateOf(prefs.getString("prayer_longitude", "") ?: "") }
    var prayerMethod by remember { mutableStateOf(prefs.getBoolean("prayer_ummalqura", true)) }
    val prayerLocation = remember(prayerCity, prayerLatitude, prayerLongitude) {
        val city = OnePrayer.cities.firstOrNull { it.name == prayerCity } ?: OnePrayer.cities.first()
        val lat = prayerLatitude.toDoubleOrNull()
        val lon = prayerLongitude.toDoubleOrNull()
        if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0)
            PrayerLocation("موقع مخصص", lat, lon, city.zone) else city
    }
    var prayerTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val prayerDay = remember(prayerLocation, prayerTick, prayerMethod) { OnePrayer.calculate(prayerLocation, ummAlQura = prayerMethod) }

    BackHandler(enabled = true) { if (page != Page.HOME) page = Page.HOME }
    LaunchedEffect(uiAction?.eventId) {
        val action = uiAction ?: return@LaunchedEffect
        when (action.action) {
            "home", "back" -> page = Page.HOME
            "settings" -> page = Page.SETTINGS
            "control_center" -> { page = Page.SETTINGS; selectedSection = SettingsSection.SOUND }
            "inputs" -> page = Page.INPUTS
            "display" -> {
                selectedSize = when (action.value) { "32" -> 32f; "55" -> 55f; else -> if (selectedSize < 40f) 55f else 32f }
                action.extras["tilt_x"]?.let { tiltX = it.coerceIn(-25f, 25f) }
                action.extras["tilt_y"]?.let { tiltY = it.coerceIn(-25f, 25f) }
                action.extras["offset_x"]?.let { offsetX = it.coerceIn(-240f, 240f) }
                action.extras["offset_y"]?.let { offsetY = it.coerceIn(-140f, 140f) }
                page = Page.SETTINGS; selectedSection = SettingsSection.DISPLAY
            }
            "custom_key" -> {
                val color = when (action.key) {
                    android.view.KeyEvent.KEYCODE_PROG_RED -> "red"
                    android.view.KeyEvent.KEYCODE_PROG_GREEN -> "green"
                    android.view.KeyEvent.KEYCODE_PROG_YELLOW -> "yellow"
                    android.view.KeyEvent.KEYCODE_PROG_BLUE -> "blue"
                    else -> "info"
                }
                when (prefs.getString("remote_action_$color", "settings") ?: "settings") {
                    "home" -> page = Page.HOME
                    "library" -> page = Page.LIBRARY
                    "inputs" -> page = Page.INPUTS
                    "display" -> { page = Page.SETTINGS; selectedSection = SettingsSection.DISPLAY; selectedSize = if (selectedSize < 40f) 55f else 32f }
                    else -> { page = Page.SETTINGS; selectedSection = SettingsSection.REMOTE }
                }
            }
        }
        onUiActionConsumed()
    }
    LaunchedEffect(page) { if (page == Page.HOME) { delay(80); runCatching { homeFocusRequester.requestFocus() } } }
    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            clock = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
            date = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
            prayerTick = System.currentTimeMillis()
            delay(30_000)
        }
    }
    LaunchedEffect(prayerEnabled, prayerCity, prayerLatitude, prayerLongitude, prayerMethod,
        selectedSize, offsetX, offsetY, tiltX, tiltY, oled, soundEnabled) {
        delay(250)
        prefs.edit()
            .putFloat("screen_size", selectedSize).putFloat("offset_x", offsetX).putFloat("offset_y", offsetY)
            .putFloat("tilt_x", tiltX).putFloat("tilt_y", tiltY)
            .putBoolean("oled_mode", oled).putBoolean("click_sound", soundEnabled)
            .putBoolean("prayer_enabled", prayerEnabled).putString("prayer_city", prayerCity)
            .putString("prayer_latitude", prayerLatitude).putString("prayer_longitude", prayerLongitude)
            .putBoolean("prayer_ummalqura", prayerMethod).apply()
        PrayerAlarmReceiver.scheduleNext(context)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(if (oled) Color.Black else Color(0xFF090B10))) {
        val densityScale = androidx.compose.ui.platform.LocalDensity.current
        val screenWidthPx = with(densityScale) { maxWidth.toPx() }
        val screenHeightPx = with(densityScale) { maxHeight.toPx() }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val scale = selectedSize / 55f
                scaleX = scale
                scaleY = scale
                translationX = if (rtl) -offsetX else offsetX
                translationY = offsetY
                rotationX = tiltX
                rotationY = if (rtl) -tiltY else tiltY
                cameraDistance = 18 * densityScale.density
            }
        ) {
            Box(Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(animatedAccent.copy(alpha = .13f), animatedAccent.copy(alpha = .045f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(screenWidthPx * .42f, screenHeightPx * .32f),
                    radius = screenWidthPx * .78f
                )
            ))
            Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("oneOS", color = Color.White.copy(alpha = .82f), fontSize = 17.sp, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                    Box(Modifier.weight(3f), contentAlignment = Alignment.Center) {
                        TopCapsule(page, { target -> page = target; TactileAudio.click(soundEnabled) }, homeFocusRequester, soundEnabled)
                    }
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                        Text(clock, color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Medium)
                        Text(date, color = Color(0xFFB8C2D2), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                when (page) {
                    Page.HOME -> Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { HomeContent(apps, onLaunch) { selectedAccent = it }; if (prayerEnabled) PrayerCard(prayerLocation, prayerDay, prayerTick) }
                    Page.LIBRARY -> LibraryContent(apps, onLaunch) { selectedAccent = it }
                    Page.SEARCH -> SearchContent(apps, onLaunch) { selectedAccent = it }
                    Page.INPUTS -> InputPage(inputInfos, onSelectInput, onOpenTvInputs)
                    Page.SETTINGS -> SettingsSplit(
                        section = selectedSection, onSection = { selectedSection = it },
                        size = selectedSize, setSize = { selectedSize = it },
                        x = offsetX, setX = { offsetX = it }, y = offsetY, setY = { offsetY = it },
                        tx = tiltX, setTx = { tiltX = it }, ty = tiltY, setTy = { tiltY = it },
                        oled = oled, setOled = { oled = it }, sound = soundEnabled, setSound = { soundEnabled = it },
                        prayerEnabled = prayerEnabled, setPrayerEnabled = { prayerEnabled = it }, prayerCity = prayerCity, setPrayerCity = { prayerCity = it }, prayerLatitude = prayerLatitude, setPrayerLatitude = { prayerLatitude = it }, prayerLongitude = prayerLongitude, setPrayerLongitude = { prayerLongitude = it }, prayerMethod = prayerMethod, setPrayerMethod = { prayerMethod = it },
                        remoteEnabled = remoteServerRunning, remoteIp = remoteIp, remotePin = remotePin, onRemoteToggle = onRemoteToggle, prefs = prefs,
                        onReset = {
                            selectedSize = 55f; offsetX = 0f; offsetY = 0f
                            tiltX = 0f; tiltY = 0f; oled = false; soundEnabled = true
                        }
                    )
                }
            }
        }
        VolumeHud(
            level = volumeLevel, max = volumeMax, visible = volumeVisible, eventId = volumeEventId,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 30.dp)
        )
    }
}

@Composable
private fun VolumeHud(level: Int, max: Int, visible: Boolean, eventId: Int, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(false) }
    val direction = LocalLayoutDirection.current
    LaunchedEffect(eventId) {
        if (visible && eventId > 0) {
            shown = true
            delay(2_000)
            shown = false
        }
    }
    val fraction = (level.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)
    AnimatedVisibility(
        visible = shown, modifier = modifier,
        enter = androidx.compose.animation.slideInHorizontally(initialOffsetX = { if (direction == LayoutDirection.Rtl) -it / 2 else it / 2 }) + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutHorizontally(targetOffsetX = { if (direction == LayoutDirection.Rtl) -it / 2 else it / 2 }) + androidx.compose.animation.fadeOut()
    ) {
        Column(Modifier.width(62.dp).height(220.dp).glassSurface(30).padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Text("＋", color = Color.White, fontSize = 18.sp)
            Box(Modifier.weight(1f).width(10.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = .12f)),
                contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(fraction).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE8EDF7)))
            }
            Text("−", color = Color.White, fontSize = 18.sp)
        }
    }
}

@Composable
private fun TopCapsule(page: Page, onPage: (Page) -> Unit, homeFocus: FocusRequester, soundEnabled: Boolean) {
    Row(Modifier.wrapContentWidth().glassSurface(30).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CapsuleItem(stringResource(R.string.home), page == Page.HOME, Modifier.focusRequester(homeFocus)) { onPage(Page.HOME) }
        CapsuleItem(stringResource(R.string.search), page == Page.SEARCH) { onPage(Page.SEARCH) }
        CapsuleItem(stringResource(R.string.library), page == Page.LIBRARY) { onPage(Page.LIBRARY) }
        CapsuleItem(stringResource(R.string.inputs), page == Page.INPUTS) { onPage(Page.INPUTS) }
        CapsuleItem(stringResource(R.string.settings), page == Page.SETTINGS) { onPage(Page.SETTINGS) }
    }
}

@Composable
private fun CapsuleItem(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Text(label, color = if (selected || focused) Color.White else Color(0xFFB9C0CC),
        fontSize = 15.sp, fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
        modifier = modifier.clip(RoundedCornerShape(12.dp))
            .background(if (focused) Color.White.copy(alpha = .13f) else Color.Transparent)
            .border(if (focused) 1.dp else 0.dp, if (focused) Color.White.copy(alpha = .55f) else Color.Transparent, RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp)
    )
}

@Composable
private fun HomeContent(apps: List<TvApp>, onLaunch: (TvApp) -> Unit, onAccent: (Color) -> Unit) {
    Text(stringResource(R.string.oneos_tagline), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(38.dp))
    AppRail(apps.take(10), onLaunch, onAccent)
}

@Composable
private fun LibraryContent(apps: List<TvApp>, onLaunch: (TvApp) -> Unit, onAccent: (Color) -> Unit) {
    Text(stringResource(R.string.library), color = Color.White, fontSize = 30.sp)
    Spacer(Modifier.height(30.dp))
    AppRail(apps, onLaunch, onAccent)
}

@Composable
private fun SearchContent(apps: List<TvApp>, onLaunch: (TvApp) -> Unit, onAccent: (Color) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) { if (query.isBlank()) emptyList() else apps.filter { it.title.contains(query.trim(), ignoreCase = true) } }
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Text(stringResource(R.string.search), color = Color.White, fontSize = 30.sp)
        Row(Modifier.fillMaxWidth(.72f).glassSurface(18).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontFamily = androidx.compose.material3.MaterialTheme.typography.bodyLarge.fontFamily),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White), modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text(stringResource(R.string.search_hint), color = Color(0xFF8792A4), fontSize = 20.sp)
                    inner()
                }
            )
        }
        if (query.isNotBlank()) {
            if (filtered.isEmpty()) Text(stringResource(R.string.no_search_results), color = Color.LightGray)
            else AppRail(filtered, onLaunch, onAccent)
        } else Text(stringResource(R.string.search_prompt), color = Color(0xFF9FA8B7), fontSize = 17.sp)
    }
}

@Composable
private fun AppRail(apps: List<TvApp>, onLaunch: (TvApp) -> Unit, onAccent: (Color) -> Unit) {
    if (apps.isEmpty()) { Text(stringResource(R.string.no_apps), color = Color.LightGray); return }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(24.dp), contentPadding = PaddingValues(10.dp)) {
        items(apps, key = { it.launch.component!!.flattenToString() }) { app ->
            var focused by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                targetValue = if (focused) 1.055f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = .82f), label = "appFocus"
            )
            Column(
                Modifier.width(240.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .onFocusChanged { focused = it.isFocused; if (it.isFocused) onAccent(app.accent) }
                    .clip(RoundedCornerShape(22.dp)).background(app.accent.copy(alpha = .12f))
                    .graphicsLayer { shadowElevation = if (focused) 24.dp.toPx() else 4.dp.toPx(); shape = RoundedCornerShape(22.dp); clip = false }
                    .border(BorderStroke(if (focused) 1.6.dp else 1.dp, if (focused) Color.White.copy(alpha = .82f) else Color.White.copy(alpha = .10f)), RoundedCornerShape(22.dp))
                    .clickable { onLaunch(app) }.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF11151D)),
                    contentAlignment = Alignment.Center) {
                    val banner = app.banner
                    if (banner != null) Image(banner, contentDescription = app.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else app.icon?.let { Image(it, contentDescription = app.title, modifier = Modifier.size(84.dp).glassSurface(18).padding(10.dp), contentScale = ContentScale.Fit) }
                }
                Spacer(Modifier.height(10.dp))
                Text(app.title, color = Color.White, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun InputPage(inputs: List<TvInputInfo>, onSelect: (TvInputInfo) -> Unit, onOpen: () -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(stringResource(R.string.inputs), color = Color.White, fontSize = 32.sp)
        val passthrough = inputs.filter { it.isPassthroughInput }
        if (passthrough.isEmpty()) Text(stringResource(R.string.inputs_unavailable), color = Color.LightGray)
        else passthrough.forEach { info ->
            val label = runCatching { info.loadLabel(context).toString() }.getOrDefault(info.id)
            FocusGlassButton(label, Modifier.fillMaxWidth(.65f)) { onSelect(info) }
        }
        androidx.compose.material3.TextButton(onClick = onOpen) { Text(stringResource(R.string.open_tv_inputs), color = Color.White) }
    }
}

@Composable
private fun FocusGlassButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Text(label, color = Color.White, fontSize = 19.sp,
        modifier = modifier.glassSurface(14).border(if (focused) 1.5.dp else 0.dp, if (focused) Color.White.copy(.72f) else Color.Transparent, RoundedCornerShape(14.dp))
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp))
}

@Composable
private fun SettingsSplit(
    section: SettingsSection, onSection: (SettingsSection) -> Unit,
    size: Float, setSize: (Float) -> Unit, x: Float, setX: (Float) -> Unit,
    y: Float, setY: (Float) -> Unit, tx: Float, setTx: (Float) -> Unit,
    ty: Float, setTy: (Float) -> Unit, oled: Boolean, setOled: (Boolean) -> Unit,
    sound: Boolean, setSound: (Boolean) -> Unit,
    prayerEnabled: Boolean, setPrayerEnabled: (Boolean) -> Unit, prayerCity: String, setPrayerCity: (String) -> Unit, prayerLatitude: String, setPrayerLatitude: (String) -> Unit, prayerLongitude: String, setPrayerLongitude: (String) -> Unit, prayerMethod: Boolean, setPrayerMethod: (Boolean) -> Unit,
    remoteEnabled: Boolean, remoteIp: String, remotePin: String, onRemoteToggle: (Boolean) -> Unit, prefs: android.content.SharedPreferences, onReset: () -> Unit
) {
    val context = LocalContext.current
    val firstSectionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstSectionFocus.requestFocus() } }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(.28f).fillMaxHeight().glassSurface(26).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSection.entries.forEach { item ->
                val label = when (item) {
                    SettingsSection.DISPLAY -> stringResource(R.string.display)
                    SettingsSection.APPEARANCE -> stringResource(R.string.appearance)
                    SettingsSection.SOUND -> stringResource(R.string.sound)
                    SettingsSection.PRAYER -> "ONE Prayer"
                    SettingsSection.REMOTE -> "ONE Remote"
                    SettingsSection.SYSTEM -> stringResource(R.string.system)
                }
                var focused by remember { mutableStateOf(false) }
                Text(label, color = if (section == item || focused) Color.White else Color(0xFF9FA8B7), fontSize = 18.sp,
                    modifier = (if (item == SettingsSection.DISPLAY) Modifier.focusRequester(firstSectionFocus) else Modifier).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(if (section == item || focused) Color.White.copy(.12f) else Color.Transparent)
                        .border(if (focused) 1.dp else 0.dp, if (focused) Color.White.copy(.65f) else Color.Transparent, RoundedCornerShape(12.dp))
                        .onFocusChanged { focused = it.isFocused }.clickable { onSection(item) }.padding(horizontal = 14.dp, vertical = 14.dp))
            }
        }
        Column(Modifier.weight(.72f).fillMaxHeight().glassSurface(26).verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val heading = when (section) {
                SettingsSection.DISPLAY -> stringResource(R.string.display)
                SettingsSection.APPEARANCE -> stringResource(R.string.appearance)
                SettingsSection.SOUND -> stringResource(R.string.sound)
                SettingsSection.PRAYER -> "ONE Prayer"
                SettingsSection.REMOTE -> "ONE Remote"
                SettingsSection.SYSTEM -> stringResource(R.string.system)
            }
            Text(heading, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            when (section) {
                SettingsSection.DISPLAY -> {
                    val previewScale by animateFloatAsState((size / 55f).coerceIn(27f / 55f, 1f), animationSpec = tween(220), label = "displaySize")
                    Box(Modifier.fillMaxWidth().height(176.dp).aspectRatio(16f / 9f).background(Color(0xFF080A0F), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth(.58f).aspectRatio(16f / 9f).graphicsLayer { scaleX = previewScale; scaleY = previewScale; rotationX = tx; rotationY = ty }
                            .background(Color(0xFF303744), RoundedCornerShape(10.dp)).border(1.dp, Color.White.copy(.28f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center) { Text(String.format(Locale.US, "%.1f″", size), color = Color.White, fontSize = 24.sp) }
                    }
                    Text(stringResource(R.string.screen_size) + " · " + String.format(Locale.US, "%.1f″", size), color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(27f, 32f, 40f, 43f, 55f).forEach { preset ->
                            FocusGlassButton("${preset.toInt()}″", Modifier.weight(1f)) { setSize(preset) }
                        }
                    }
                    Slider(value = size.coerceIn(27f, 55f), onValueChange = { setSize(it.coerceIn(27f, 55f)) }, valueRange = 27f..55f)
                    Text(stringResource(R.string.horizontal), color = Color.White)
                    Slider(value = x, onValueChange = setX, valueRange = -240f..240f)
                    Text(stringResource(R.string.vertical), color = Color.White)
                    Slider(value = y, onValueChange = setY, valueRange = -140f..140f)
                    Text(stringResource(R.string.tilt), color = Color.White)
                    Slider(value = tx, onValueChange = setTx, valueRange = -25f..25f)
                    Slider(value = ty, onValueChange = setTy, valueRange = -25f..25f)
                }
                SettingsSection.APPEARANCE -> {
                    SettingToggle(stringResource(R.string.oled_mode), oled, setOled)
                    Text(stringResource(R.string.appearance_description), color = Color(0xFFADB6C5), fontSize = 14.sp)
                }
                SettingsSection.SOUND -> {
                    SettingToggle(stringResource(R.string.click_sound), sound, setSound)
                    Text(stringResource(R.string.sound_description), color = Color(0xFFADB6C5), fontSize = 14.sp)
                }
                SettingsSection.PRAYER -> {
                    SettingToggle("إظهار بطاقة الصلاة", prayerEnabled, setPrayerEnabled)
                    Text("المدينة", color = Color.White)
                    OnePrayer.cities.forEach { city -> FocusGlassButton(city.name, Modifier.fillMaxWidth(), { setPrayerCity(city.name) }) }
                    SettingToggle("طريقة الحساب: أم القرى", prayerMethod, setPrayerMethod)
                    Text("إيقاف الخيار يختار رابطة العالم الإسلامي (MWL).", color = Color(0xFFADB6C5), fontSize = 13.sp)
                    Text("خط العرض (اختياري)", color = Color.White)
                    var latFocused by remember { mutableStateOf(false) }
                    BasicTextField(prayerLatitude, setPrayerLatitude, modifier = Modifier.fillMaxWidth().glassSurface(12).border(if (latFocused) 2.dp else 1.dp, if (latFocused) Color.White else Color.White.copy(.18f), RoundedCornerShape(12.dp)).onFocusChanged { latFocused = it.isFocused }.padding(12.dp), textStyle = TextStyle(color = Color.White, fontSize = 17.sp))
                    Text("خط الطول (اختياري)", color = Color.White)
                    var lonFocused by remember { mutableStateOf(false) }
                    BasicTextField(prayerLongitude, setPrayerLongitude, modifier = Modifier.fillMaxWidth().glassSurface(12).border(if (lonFocused) 2.dp else 1.dp, if (lonFocused) Color.White else Color.White.copy(.18f), RoundedCornerShape(12.dp)).onFocusChanged { lonFocused = it.isFocused }.padding(12.dp), textStyle = TextStyle(color = Color.White, fontSize = 17.sp))
                    Text("اترك الإحداثيات فارغة لاستخدام إحداثيات المدينة المحددة.", color = Color(0xFFADB6C5), fontSize = 12.sp)
                    FocusGlassButton("صلاحية الإشعار العائم", Modifier.fillMaxWidth()) { runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) } }
                }
                SettingsSection.REMOTE -> {
                    SettingToggle("تشغيل خادم الهاتف", remoteEnabled, onRemoteToggle)
                    InfoTile("عنوان الشبكة", "$remoteIp:8765", Modifier.fillMaxWidth())
                    InfoTile("رمز PIN", remotePin, Modifier.fillMaxWidth())
                    RemoteQr("http://" + remoteIp + ":8765/?pin=" + remotePin)
                    Text("تخصيص أزرار الريموت", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    listOf("red" to "الأحمر", "green" to "الأخضر", "yellow" to "الأصفر", "blue" to "الأزرق", "info" to "INFO").forEach { (key,label) ->
                        var expanded by remember(key) { mutableStateOf(false) }
                        val selected = prefs.getString("remote_action_" + key, "settings") ?: "settings"
                        val actions = listOf("settings" to "الإعدادات", "home" to "الرئيسية", "library" to "المكتبة", "inputs" to "مصادر الإدخال", "display" to "تبديل حجم الشاشة")
                        Box {
                            FocusGlassButton(label + " · " + (actions.firstOrNull { it.first == selected }?.second ?: "الإعدادات"), Modifier.fillMaxWidth()) { expanded = true }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                actions.forEach { item -> DropdownMenuItem(text = { Text(item.second) }, onClick = { prefs.edit().putString("remote_action_" + key, item.first).apply(); expanded = false }) }
                            }
                        }
                    }
                    Text("الخادم متاح داخل الشبكة المحلية عند تشغيله فقط. لا تشارك رمز PIN خارج شبكتك.", color = Color(0xFFADB6C5), fontSize = 13.sp)
                }
                SettingsSection.SYSTEM -> SystemInfoPanel()
            }
            androidx.compose.material3.TextButton(onClick = onReset) { Text(stringResource(R.string.reset_settings), color = Color.White) }
        }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().glassSurface(14).clickable { onToggle(!checked) }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White, fontSize = 17.sp)
        Text(if (checked) stringResource(R.string.state_on) else stringResource(R.string.state_off), color = Color(0xFFC5D2E5))
    }
}

@Composable
private fun SystemInfoPanel() {
    val context = LocalContext.current
    val network = remember {
        runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val info = wm.connectionInfo
            val ssid = info.ssid?.replace("\"", "")?.takeUnless { it == "<unknown ssid>" }.orEmpty()
            val ip = android.text.format.Formatter.formatIpAddress(info.ipAddress)
            if (ssid.isBlank() || ip == "0.0.0.0") "—" else "$ssid · $ip"
        }.getOrDefault("—")
    }
    val bluetooth = remember {
        runCatching {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            if (manager.adapter?.isEnabled == true) context.getString(R.string.state_on) else context.getString(R.string.state_off)
        }.getOrDefault(context.getString(R.string.unavailable))
    }
    val storage = remember {
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            val free = stat.availableBytes / (1024L * 1024L * 1024L)
            val total = stat.totalBytes / (1024L * 1024L * 1024L)
            context.getString(R.string.storage_value, free, total)
        }.getOrDefault(context.getString(R.string.unavailable))
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.system_status), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoTile(stringResource(R.string.network), network, Modifier.weight(1f))
            InfoTile(stringResource(R.string.bluetooth), bluetooth, Modifier.weight(1f))
            InfoTile(stringResource(R.string.storage), storage, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShortcutTile(stringResource(R.string.wifi_settings), Settings.ACTION_WIFI_SETTINGS, Modifier.weight(1f))
            ShortcutTile(stringResource(R.string.sound_settings), "android.settings.SOUND_SETTINGS", Modifier.weight(1f))
            ShortcutTile(stringResource(R.string.input_settings), "android.settings.TV_INPUT_SETTINGS", Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoTile(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.glassSurface(14).padding(10.dp)) {
        Text(title, color = Color(0xFF9FA8B7), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 13.sp, maxLines = 2)
    }
}

@Composable
private fun ShortcutTile(label: String, action: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    FocusGlassButton(label, modifier, onClick = {
        runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    })
}


@Composable
private fun RemoteQr(payload: String) {
    val bitmap = remember(payload) {
        runCatching {
            val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(payload, com.google.zxing.BarcodeFormat.QR_CODE, 220, 220)
            android.graphics.Bitmap.createBitmap(220, 220, android.graphics.Bitmap.Config.ARGB_8888).also { bmp ->
                for (y in 0 until 220) for (x in 0 until 220) bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }.getOrNull()
    }
    bitmap?.let { Image(it.asImageBitmap(), contentDescription = "ONE Remote QR", modifier = Modifier.size(150.dp).clip(RoundedCornerShape(10.dp))) }
}


@Composable
private fun PrayerCard(location: PrayerLocation, day: PrayerDay, now: Long) {
    val remaining = (day.nextAtMillis - now).coerceAtLeast(0L)
    val hours = remaining / 3_600_000L
    val minutes = (remaining % 3_600_000L) / 60_000L
    Row(
        Modifier.fillMaxWidth().glassSurface(20).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(Modifier.width(116.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("ONE Prayer", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(location.name, color = Color(0xFF9FA8B7), fontSize = 11.sp, maxLines = 1)
            Text(if (hours > 0) "$hours س $minutes د" else "$minutes دقيقة", color = Color(0xFFBFD2EF), fontSize = 12.sp)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("الفجر" to day.fajr, "الشروق" to day.sunrise, "الظهر" to day.dhuhr, "العصر" to day.asr, "المغرب" to day.maghrib, "العشاء" to day.isha).forEach { (name, time) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(name, color = Color(0xFF9FA8B7), fontSize = 10.sp)
                    Text(time, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Text(day.nextName, color = Color(0xFFDCE7F8), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
