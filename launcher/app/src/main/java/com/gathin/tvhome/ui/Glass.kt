package com.gathin.tvhome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

fun Modifier.glassSurface(radius: Int = 24): Modifier = this
    .background(Color(0xCC171B24), RoundedCornerShape(radius.dp))
    .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(radius.dp))
