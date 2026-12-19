package com.gathin.tvhome;

import android.view.KeyEvent;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class VolumeOverlayTest {
    @Test
    public void onlyVolumeUpAndDownAreConsumedByTheHomeHud() {
        assertTrue(VolumeOverlay.isVolumeKey(KeyEvent.KEYCODE_VOLUME_UP));
        assertTrue(VolumeOverlay.isVolumeKey(KeyEvent.KEYCODE_VOLUME_DOWN));
        assertFalse(VolumeOverlay.isVolumeKey(KeyEvent.KEYCODE_VOLUME_MUTE));
        assertFalse(VolumeOverlay.isVolumeKey(KeyEvent.KEYCODE_HOME));
        assertFalse(VolumeOverlay.isVolumeKey(KeyEvent.KEYCODE_DPAD_CENTER));
    }

    @Test
    public void percentageIsClampedAndHandlesSilentStreams() {
        assertEquals(0, VolumeOverlay.percent(0, 15));
        assertEquals(50, VolumeOverlay.percent(5, 10));
        assertEquals(100, VolumeOverlay.percent(10, 10));
        assertEquals(100, VolumeOverlay.percent(99, 10));
        assertEquals(0, VolumeOverlay.percent(-1, 10));
        assertEquals(0, VolumeOverlay.percent(5, 0));
    }
}
