package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ScreenAreaTest {
    @Test
    public void sizeIsClampedToSafeRange() {
        assertEquals(50, ScreenArea.clampSizePercent(0));
        assertEquals(100, ScreenArea.clampSizePercent(140));
        assertEquals(72, ScreenArea.clampSizePercent(72));
    }

    @Test
    public void scalePreservesAspectRatioAndUsesPercent() {
        assertEquals(0.58f, ScreenArea.scaleForPercent(58), 0.0001f);
    }

    @Test
    public void horizontalOffsetUsesOnlyTheAvailableBlackMargin() {
        assertEquals(-384f, ScreenArea.horizontalOffsetPx(1920, 60, -100), 0.001f);
        assertEquals(192f, ScreenArea.horizontalOffsetPx(1920, 60, 50), 0.001f);
    }

    @Test
    public void fullSizeHasNoRoomForHorizontalOffset() {
        assertEquals(0f, ScreenArea.horizontalOffsetPx(1920, 100, 100), 0.001f);
    }

    @Test
    public void horizontalOffsetIsClamped() {
        assertEquals(384f, ScreenArea.horizontalOffsetPx(1920, 60, 150), 0.001f);
    }
}
