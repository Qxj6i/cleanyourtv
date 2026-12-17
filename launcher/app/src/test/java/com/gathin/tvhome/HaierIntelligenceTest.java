package com.gathin.tvhome;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HaierIntelligenceTest {
    @Test
    public void lowMemoryDeviceGetsLightweightProfileAdvice() {
        List<Integer> advice = HaierIntelligence.recommendations(1824, 4096, 20, 100, true, false);
        assertTrue(advice.contains(R.string.intelligence_light_profile));
    }

    @Test
    public void advancedEffectsAreFlaggedOnLowMemoryDevices() {
        List<Integer> advice = HaierIntelligence.recommendations(1824, 4096, 20, 100, true, true);
        assertTrue(advice.contains(R.string.intelligence_disable_effects));
    }

    @Test
    public void lowStorageHighCpuAndScreenScalingAreReportedIndependently() {
        List<Integer> advice = HaierIntelligence.recommendations(4096, 512, 91, 75, true, false);
        assertTrue(advice.contains(R.string.intelligence_low_storage));
        assertTrue(advice.contains(R.string.intelligence_high_cpu));
        assertTrue(advice.contains(R.string.intelligence_screen_scaling));
    }

    @Test
    public void unavailableReadingsAreNotPresentedAsAHealthyResult() {
        List<Integer> advice = HaierIntelligence.recommendations(-1, -1, -1, 100, true, false);
        assertEquals(1, advice.size());
        assertEquals(Integer.valueOf(R.string.intelligence_unavailable), advice.get(0));
    }

    @Test
    public void balancedDeviceGetsOneNonIntrusiveRecommendation() {
        List<Integer> advice = HaierIntelligence.recommendations(4096, 4096, 20, 100, true, false);
        assertEquals(1, advice.size());
        assertEquals(Integer.valueOf(R.string.intelligence_balanced_motion), advice.get(0));
    }
}
