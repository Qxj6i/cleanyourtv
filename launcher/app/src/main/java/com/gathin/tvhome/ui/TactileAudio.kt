package com.gathin.tvhome.ui

import android.media.AudioManager
import android.media.ToneGenerator

object TactileAudio {
    @Volatile private var generator: ToneGenerator? = null

    @Synchronized private fun generator(): ToneGenerator? {
        if (generator == null) generator = runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, 10) }.getOrNull()
        return generator
    }

    fun click(enabled: Boolean) {
        if (enabled) runCatching { generator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 32) }
    }

    @Synchronized fun release() {
        runCatching { generator?.release() }
        generator = null
    }
}
