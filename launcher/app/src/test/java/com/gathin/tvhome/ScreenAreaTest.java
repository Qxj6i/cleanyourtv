package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ScreenAreaTest {
    @Test
    public void sizeIsClampedToSafeRange() {
        assertEquals(49, ScreenArea.clampSizePercent(0));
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

    @Test
    public void verticalOffsetUsesOnlyTheAvailableBlackMargin() {
        assertEquals(-216f, ScreenArea.verticalOffsetPx(1080, 60, -100), 0.001f);
        assertEquals(108f, ScreenArea.verticalOffsetPx(1080, 60, 50), 0.001f);
    }

    @Test
    public void horizontalExtremePlacesEdgeAtZeroMarginWithoutCrossing() {
        float halfFreeMargin = (1920f - 1920f * ScreenArea.scaleForPercent(60)) / 2f;
        float leftMarginAtLeftEdge = halfFreeMargin
                + ScreenArea.horizontalOffsetPx(1920, 60, -100);
        float rightMarginAtLeftEdge = halfFreeMargin
                - ScreenArea.horizontalOffsetPx(1920, 60, -100);
        assertEquals(0f, leftMarginAtLeftEdge, 0.001f);
        org.junit.Assert.assertTrue(rightMarginAtLeftEdge >= 0f);
        float leftMarginAtRightEdge = halfFreeMargin
                + ScreenArea.horizontalOffsetPx(1920, 60, 100);
        float rightMarginAtRightEdge = halfFreeMargin
                - ScreenArea.horizontalOffsetPx(1920, 60, 100);
        assertEquals(0f, rightMarginAtRightEdge, 0.001f);
        org.junit.Assert.assertTrue(leftMarginAtRightEdge >= 0f);
    }

    @Test
    public void fullSizeHasNoRoomForVerticalOffset() {
        assertEquals(0f, ScreenArea.verticalOffsetPx(1080, 100, 100), 0.001f);
    }

    @Test
    public void verticalOffsetIsClamped() {
        assertEquals(216f, ScreenArea.verticalOffsetPx(1080, 60, 150), 0.001f);
    }

    @Test
    public void realWorldDiagonalPresetsMapToExpectedPercentages() {
        assertEquals(49, ScreenArea.percentForInches(27));
        assertEquals(58, ScreenArea.percentForInches(32));
        assertEquals(73, ScreenArea.percentForInches(40));
        assertEquals(78, ScreenArea.percentForInches(43));
        assertEquals(100, ScreenArea.percentForInches(55));
    }

    @Test
    public void diagonalScalesProportionallyToTheFiftyFiveInchPanel() {
        assertEquals(31.9f, ScreenArea.diagonalInches(58), 0.01f);
        assertEquals(55f, ScreenArea.diagonalInches(100), 0.01f);
    }

    @Test
    public void legacyRoundedPresetPercentagesMigrateBackToExactDiagonals() {
        assertEquals(27.0f, ScreenArea.inchesForLegacyPercent(49), 0.0001f);
        assertEquals(32.0f, ScreenArea.inchesForLegacyPercent(58), 0.0001f);
        assertEquals(40.0f, ScreenArea.inchesForLegacyPercent(73), 0.0001f);
        assertEquals(43.0f, ScreenArea.inchesForLegacyPercent(78), 0.0001f);
        assertEquals(55.0f, ScreenArea.inchesForLegacyPercent(100), 0.0001f);
    }

    @Test
    public void decimalInchPresetsKeepTheirExactRequestedDiagonal() {
        assertEquals(27.0f, ScreenArea.clampInches(27.0f), 0.0001f);
        assertEquals(32.0f, ScreenArea.clampInches(32.0f), 0.0001f);
        assertEquals(40.0f, ScreenArea.clampInches(40.0f), 0.0001f);
        assertEquals(43.0f, ScreenArea.clampInches(43.0f), 0.0001f);
        assertEquals(55.0f, ScreenArea.clampInches(55.0f), 0.0001f);
        assertEquals(32.0f / 55.0f, ScreenArea.scaleForInches(32.0f), 0.0001f);
    }

    @Test
    public void tiltIsClampedToThePerspectiveSafetyRange() {
        assertEquals(-25.0f, ScreenArea.clampTilt(-40.0f), 0.0001f);
        assertEquals(25.0f, ScreenArea.clampTilt(40.0f), 0.0001f);
        assertEquals(12.5f, ScreenArea.clampTilt(12.5f), 0.0001f);
        assertEquals(0.0f, ScreenArea.clampTilt(Float.NaN), 0.0001f);
    }

    @Test
    public void confirmationWindowStartsAtTwentySeconds() {
        assertEquals(20_000L, ScreenArea.remainingConfirmationMs(1_000L, 1_000L));
    }

    @Test
    public void confirmationWindowCountsDownFromTheStagedTime() {
        assertEquals(5_000L, ScreenArea.remainingConfirmationMs(1_000L, 16_000L));
    }

    @Test
    public void expiredOrResetElapsedClockTriggersImmediateRevert() {
        assertEquals(0L, ScreenArea.remainingConfirmationMs(1_000L, 21_000L));
        assertEquals(0L, ScreenArea.remainingConfirmationMs(10_000L, 9_000L));
    }
}
