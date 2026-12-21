package com.gathin.tvhome.ui

import android.text.format.DateFormat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
    onOpenTvInputs: () -> Unit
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
    LaunchedEffect(Unit) {
        while (true) {
            clock = SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())
            delay(30_000)
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(if (oled) Color.Black else Color(0xFF090B10))
    ) {
        val scale = selectedSize / 55f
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
                androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(Color(0x267A9DFF), Color.Transparent),
                    radius = 820f
                )
            ))
            Column(Modifier.fillMaxSize().padding(horizontal = 68.dp, vertical = 38.dp)) {
                TopCapsule(
                    clock = clock,
                    page = page,
                    onPage = { page = it; TactileAudio.click(soundEnabled) }
                )
                Spacer(Modifier.height(54.dp))
                when (page) {
                    Page.HOME -> HomeContent(apps, onLaunch)
                    Page.LIBRARY -> LibraryContent(apps, onLaunch)
                    Page.SEARCH -> SimplePage(stringResource(R.string.search))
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
    }
}

@Composable
private fun TopCapsule(clock: String, page: Page, onPage: (Page) -> Unit) {
    Row(
        Modifier.fillMaxWidth().glassSurface(30).padding(horizontal = 22.dp, vertical = 13.dp),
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
        Text(clock, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HomeContent(apps: List<TvApp>, onLaunch: (TvApp) -> Unit) {
    Text("HAIER ONE", color = Color.White.copy(alpha = .68f), fontSize = 14.sp, letterSpacing = 3.sp)
    Spacer(Modifier.height(16.dp))
    Text("One experience. One interface.", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(38.dp))
    AppRail(apps.take(10), onLaunch)
}

@Composable
private fun LibraryContent(apps: List<TvApp>, onLaunch: (TvApp) -> Unit) {
    Text(stringResource(R.string.library), color = Color.White, fontSize = 30.sp)
    Spacer(Modifier.height(30.dp))
    AppRail(apps, onLaunch)
}

@Composable
private fun AppRail(apps: List<TvApp>, onLaunch: (TvApp) -> Unit) {
    if (apps.isEmpty()) {
        Text(stringResource(R.string.no_apps), color = Color.LightGray)
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(24.dp), contentPadding = PaddingValues(10.dp)) {
        items(apps, key = { it.packageName + it.title }) { app ->
            var focused by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                targetValue = if (focused) 1.07f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.8f),
                label = "tvFocus"
            )
            Column(
                Modifier.width(240.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                    .onFocusChanged { focused = it.isFocused }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1C2029))
                    .border(BorderStroke(if (focused) 2.dp else 1.dp,
                        if (focused) Color.White.copy(.85f) else Color.White.copy(.08f)), RoundedCornerShape(20.dp))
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
        else names.forEach { Text(it, color = Color.White, fontSize = 20.sp) }
        androidx.compose.material3.TextButton(onClick = onOpen) {
            Text(stringResource(R.string.open_tv_inputs), color = Color.White)
        }
    }
}

@Composable
private fun SimplePage(title: String) {
    Text(title, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Medium)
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
                    Text("${size.toInt()}″", color = Color.White, fontSize = 26.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.screen_size) + "  ·  ${size.toInt()}″", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(27f, 32f, 40f, 43f, 55f).forEach { preset ->
                    Text("${preset.toInt()}″", color = if (size == preset) Color.White else Color.LightGray,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (size == preset) Color(0xFF465064) else Color(0xFF222833))
                            .clickable { setSize(preset) }.padding(horizontal = 12.dp, vertical = 8.dp))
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
        }
    }
}
