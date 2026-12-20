package com.gathin.tvhome.ui

import android.media.AudioManager
import android.media.ToneGenerator

object TactileAudio {
    private val generator = runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, 10) }.getOrNull()
    fun click(enabled: Boolean) {
        if (enabled) runCatching { generator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 32) }
    }
    fun release() { runCatching { generator?.release() } }
}
