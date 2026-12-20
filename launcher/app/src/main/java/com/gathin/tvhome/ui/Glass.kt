package com.gathin.tvhome.ui

import android.os.Build
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

fun Modifier.glassSurface(radius: Int = 24): Modifier = this
    .background(Color(0xB8171B24), RoundedCornerShape(radius.dp))
    .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(radius.dp))

fun Modifier.ambientBlur(radiusPx: Float = 92f): Modifier = graphicsLayer {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        renderEffect = AndroidRenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.DECAL).asComposeRenderEffect()
    }
}
