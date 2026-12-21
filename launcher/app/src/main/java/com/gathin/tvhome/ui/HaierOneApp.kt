package com.gathin.tvhome.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.Brush
import android.content.Intent
import android.provider.Settings
import android.net.wifi.WifiManager
import android.bluetooth.BluetoothManager
import android.os.StatFs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gathin.tvhome.R
import com.gathin.tvhome.TvApp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Page { HOME, LIBRARY, SEARCH, INPUTS, SETTINGS }

@Composable
fun HaierOneApp(
    apps: List<TvApp>,
    inputNames: List<String>,
    onLaunch: (TvApp) -> Unit,
    onOpenTvInputs: () -> Unit,
    volumeLevel: Int,
    volumeMax: Int,
    volumeVisible: Boolean,
    volumeEventId: Int
) {
    var page by remember { mutableStateOf(Page.HOME) }
    var selectedSize by remember { mutableFloatStateOf(55f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var oled by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(true) }
    var clock by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var selectedAccent by remember { mutableStateOf(Color(0xFF7898C8)) }
    val auraTransition = rememberInfiniteTransition(label = "ambientAura")
    val auraPhase by auraTransition.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "auraPhase")
    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            clock = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
            date = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
            delay(30_000)
        }
    }
    LaunchedEffect(volumeVisible, volumeLevel) {
        if (volumeVisible) {
            delay(2_000)
            // Visibility is owned by the activity; the HUD exits through its timed alpha/slide.
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(if (oled) Color.Black else Color(0xFF090B10))
    ) {
        val scale = selectedSize / 55f
        val containerWidth = maxWidth.value
        val containerHeight = maxHeight.value
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX
                translationY = offsetY
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 18 * density
            }
        ) {
            Box(Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(selectedAccent.copy(alpha = 0.15f), selectedAccent.copy(alpha = 0.055f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(containerWidth * 3f * (0.34f + 0.28f * auraPhase), containerHeight * 3f * (0.28f + 0.16f * (1f - auraPhase))),
                    radius = 760f
                )
            ))
            Column(Modifier.fillMaxSize().padding(horizontal = 68.dp, vertical = 38.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    TopCapsule(page = page, onPage = { page = it; TactileAudio.click(soundEnabled) }, modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 150.dp)) {
                        Text(clock, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
                        Text(date, color = Color(0xFFB8C2D2), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(54.dp))
                when (page) {
                    Page.HOME -> HomeContent(apps, onLaunch) { selectedAccent = it }
                    Page.LIBRARY -> LibraryContent(apps, onLaunch) { selectedAccent = it }
                    Page.SEARCH -> SearchContent(apps, onLaunch) { selectedAccent = it }
                    Page.INPUTS -> InputPage(inputNames, onOpenTvInputs)
                    Page.SETTINGS -> SettingsSplit(
                        selectedSize, { selectedSize = it },
                        offsetX, { offsetX = it },
                        offsetY, { offsetY = it },
                        tiltX, { tiltX = it },
                        tiltY, { tiltY = it },
                        oled, { oled = it },
                        soundEnabled, { soundEnabled = it }
                    )
                }
            }
        }
        VolumeHud(
            level = volumeLevel,
            max = volumeMax,
            visible = volumeVisible,
            eventId = volumeEventId,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 30.dp)
        )
    }
}

@Composable
private fun VolumeHud(level: Int, max: Int, visible: Boolean, eventId: Int, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(eventId) {
        if (visible && eventId > 0) {
            shown = true
            delay(2_000)
            shown = false
        }
    }
    val fraction = (level.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)
    AnimatedVisibility(
        visible = shown,
        modifier = modifier,
        enter = androidx.compose.animation.slideInHorizontally(initialOffsetX = { it / 2 }) +
            androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it / 2 }) +
            androidx.compose.animation.fadeOut()
    ) {
        Column(
            Modifier.width(62.dp).height(220.dp).glassSurface(30).padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("＋", color = Color.White, fontSize = 18.sp)
            Box(
                Modifier.weight(1f).width(10.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = .12f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    Modifier.fillMaxWidth().fillMaxHeight(fraction)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFE8EDF7))
                )
            }
            Text("−", color = Color.White, fontSize = 18.sp)
        }
    }
}

@Composable
private fun TopCapsule(page: Page, onPage: (Page) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().glassSurface(30).padding(horizontal = 22.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        listOf(
            stringResource(R.string.search) to Page.SEARCH,
            stringResource(R.string.library) to Page.LIBRARY,
            stringResource(R.string.inputs) to Page.INPUTS,
            stringResource(R.string.settings) to Page.SETTINGS
        ).forEach { (label, target) ->
            val selected = page == target
            Text(
                label,
                color = if (selected) Color.White else Color(0xFFB9C0CC),
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onPage(target) }
                    .focusable().padding(horizontal = 6.dp, vertical = 8.dp)
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun HomeContent(apps: List<TvApp>, onLaunch: (TvApp) -> Unit, onAccent: (Color) -> Unit) {
    Text("oneOS", color = Color.White.copy(alpha = .72f), fontSize = 14.sp, letterSpacing = 3.sp)
    Spacer(Modifier.height(16.dp))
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
    val filtered = remember(apps, query) {
        if (query.isBlank()) emptyList() else apps.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Text(stringResource(R.string.search), color = Color.White, fontSize = 30.sp)
        Row(
            Modifier.fillMaxWidth(.72f).glassSurface(18).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 20.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text(stringResource(R.string.search_hint), color = Color(0xFF8792A4), fontSize = 20.sp)
                    inner()
                }
            )
        }
        if (query.isNotBlank()) {
            if (filtered.isEmpty()) Text(stringResource(R.string.no_search_results), color = Color.LightGray)
            else AppRail(filtered, onLaunch, onAccent)
        } else {
            Text(stringResource(R.string.search_prompt), color = Color(0xFF9FA8B7), fontSize = 17.sp)
        }
    }
}

@Composable
private fun AppRail(apps: List<TvApp>, onLaunch: (TvApp) -> Unit, onAccent: (Color) -> Unit) {
    if (apps.isEmpty()) {
        Text(stringResource(R.string.no_apps), color = Color.LightGray)
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(24.dp), contentPadding = PaddingValues(10.dp)) {
        items(apps, key = { it.packageName + it.title }) { app ->
            var focused by remember { mutableStateOf(false) }
            val rimTransition = rememberInfiniteTransition(label = "cardRim")
            val rimPhase by rimTransition.animateFloat(0f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Restart), label = "rim")
            val scale by animateFloatAsState(
                targetValue = if (focused) 1.07f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.8f),
                label = "tvFocus"
            )
            Column(
                Modifier.width(240.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .onFocusChanged { focused = it.isFocused; if (it.isFocused) onAccent(app.accent) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1C2029))
                    .graphicsLayer { shadowElevation = if (focused) 28.dp.toPx() else 5.dp.toPx(); shape = RoundedCornerShape(20.dp); clip = false }
                    .border(BorderStroke(if (focused) 1.6.dp else 1.dp,
                        if (focused) Color.White.copy(alpha = 0.55f + 0.35f * kotlin.math.abs(0.5f - rimPhase) * 2f) else Color.White.copy(.08f)), RoundedCornerShape(20.dp))
                    .clickable { onLaunch(app) }.focusable()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
                    Image(app.icon, contentDescription = app.title, modifier = Modifier.size(74.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(app.title, color = Color.White, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun InputPage(names: List<String>, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(stringResource(R.string.inputs), color = Color.White, fontSize = 32.sp)
        if (names.isEmpty()) Text(stringResource(R.string.inputs_unavailable), color = Color.LightGray)
        else names.forEach { name ->
            Text(name, color = Color.White, fontSize = 20.sp,
                modifier = Modifier.fillMaxWidth(.65f).glassSurface(14).clickable { onOpen() }
                    .focusable().padding(horizontal = 18.dp, vertical = 14.dp))
        }
        androidx.compose.material3.TextButton(onClick = onOpen) {
            Text(stringResource(R.string.open_tv_inputs), color = Color.White)
        }
    }
}

@Composable
private fun SettingsSplit(
    size: Float, setSize: (Float) -> Unit,
    x: Float, setX: (Float) -> Unit,
    y: Float, setY: (Float) -> Unit,
    tx: Float, setTx: (Float) -> Unit,
    ty: Float, setTy: (Float) -> Unit,
    oled: Boolean, setOled: (Boolean) -> Unit,
    sound: Boolean, setSound: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
        Column(Modifier.weight(.32f).fillMaxHeight().glassSurface(28).padding(24.dp)) {
            listOf(
                stringResource(R.string.display),
                stringResource(R.string.appearance),
                stringResource(R.string.sound),
                stringResource(R.string.system)
            ).forEachIndexed { index, label ->
                Text(label, color = if (index == 0) Color.White else Color(0xFF9FA8B7),
                    fontSize = 19.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
            }
        }
        Column(Modifier.weight(.68f).fillMaxHeight().glassSurface(28).padding(24.dp)) {
            Text(stringResource(R.string.display), color = Color.White, fontSize = 26.sp)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().weight(1f).background(Color(0xFF080A0F), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.fillMaxWidth(.58f).aspectRatio(16f / 9f)
                        .graphicsLayer { rotationX = tx; rotationY = ty }
                        .background(Color(0xFF303744), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(String.format(Locale.US, "%.1f″", size), color = Color.White, fontSize = 26.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.screen_size) + "  ·  " + String.format(Locale.US, "%.1f″", size), color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(27f, 32f, 40f, 43f, 55f).forEach { preset ->
                    Text(String.format(Locale.US, "%.1f″", preset), color = if (size == preset) Color.White else Color.LightGray,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (size == preset) Color(0xFF465064) else Color(0xFF222833))
                            .clickable { setSize(preset) }.focusable().padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            Text(stringResource(R.string.horizontal), color = Color.White)
            Slider(value = x, onValueChange = setX, valueRange = -240f..240f)
            Text(stringResource(R.string.vertical), color = Color.White)
            Slider(value = y, onValueChange = setY, valueRange = -140f..140f)
            Text(stringResource(R.string.tilt), color = Color.White)
            Row {
                Slider(value = tx, onValueChange = setTx, valueRange = -25f..25f, modifier = Modifier.weight(1f))
                Slider(value = ty, onValueChange = setTy, valueRange = -25f..25f, modifier = Modifier.weight(1f))
            }
            androidx.compose.material3.TextButton(onClick = { setOled(!oled) }) {
                Text(if (oled) stringResource(R.string.oled_on) else stringResource(R.string.oled_off), color = Color.White)
            }
            androidx.compose.material3.TextButton(onClick = { setSound(!sound) }) {
                Text(if (sound) stringResource(R.string.sound_on) else stringResource(R.string.sound_off), color = Color.White)
            }
            Spacer(Modifier.height(10.dp))
            SystemInfoPanel()

        }
    }
}

@Composable
private fun SystemInfoPanel() {
    val context = LocalContext.current
    val network = remember {
        runCatching {
            val wm = context.applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as WifiManager
            val info = wm.connectionInfo
            val ssid = info.ssid?.replace("\"", "")?.takeUnless { it == "<unknown ssid>" }.orEmpty()
            val ip = android.text.format.Formatter.formatIpAddress(info.ipAddress)
            if (ssid.isBlank() || ip == "0.0.0.0") "—" else "$ssid · $ip"
        }.getOrDefault("—")
    }
    val bluetooth = remember {
        runCatching {
            val manager = context.getSystemService(android.content.Context.BLUETOOTH_SERVICE) as BluetoothManager
            if (manager.adapter?.isEnabled == true) "On" else "Off"
        }.getOrDefault("Unavailable")
    }
    val storage = remember {
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            val free = stat.availableBytes / (1024L * 1024L * 1024L)
            val total = stat.totalBytes / (1024L * 1024L * 1024L)
            "$free GB free / $total GB"
        }.getOrDefault("Unavailable")
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    Text(label, color = Color.White, fontSize = 13.sp,
        modifier = modifier.glassSurface(12).clickable {
            runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }.focusable().padding(horizontal = 8.dp, vertical = 12.dp))
}
