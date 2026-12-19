package com.gathin.tvhome;

import java.util.ArrayList;
import java.util.List;

/** Small, deterministic on-device recommendations; no cloud model, telemetry or automatic changes. */
final class HaierIntelligence {
    private HaierIntelligence() { }

    static List<Integer> recommendations(long totalRamMb, long freeStorageMb, int cpuPercent,
            int screenSizePercent, boolean animations, boolean advancedEffects) {
        List<Integer> advice = new ArrayList<>();
        if (totalRamMb < 0 && freeStorageMb < 0 && cpuPercent < 0) {
            advice.add(R.string.intelligence_unavailable);
            return advice;
        }
        if (totalRamMb > 0 && totalRamMb <= 2048) {
            advice.add(advancedEffects ? R.string.intelligence_disable_effects
                    : R.string.intelligence_light_profile);
        }
        if (freeStorageMb >= 0 && freeStorageMb < 1024) {
            advice.add(R.string.intelligence_low_storage);
        }
        if (cpuPercent >= 85) advice.add(R.string.intelligence_high_cpu);
        if (screenSizePercent < ScreenArea.MAX_SIZE_PERCENT) {
            advice.add(R.string.intelligence_screen_scaling);
        }
        if (advice.isEmpty()) {
            advice.add(animations ? R.string.intelligence_balanced_motion
                    : R.string.intelligence_balanced_static);
        }
        return advice;
    }
}
