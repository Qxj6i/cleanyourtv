package com.gathin.tvhome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

fun Modifier.glassSurface(radius: Int = 24): Modifier = this
    .background(
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = 0.24f),
                0.18f to Color(0xD51D2532),
                1f to Color(0xB8171B24)
            )
        ),
        RoundedCornerShape(radius.dp)
    )
    .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(radius.dp))

fun Modifier.ambientBlur(radiusPx: Float = 92f): Modifier = this.background(
    Brush.radialGradient(
        colors = listOf(Color(0x267A9DFF), Color.Transparent),
        radius = radiusPx.coerceAtLeast(1f) * 8f
    )
)
