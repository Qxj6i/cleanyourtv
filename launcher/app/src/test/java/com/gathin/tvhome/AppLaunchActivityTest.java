package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AppLaunchActivityTest {
    @Test
    public void acceptsNormalAndroidPackageIdentifiers() {
        assertTrue(AppLaunchActivity.isValidPackageName("com.android.tv"));
        assertTrue(AppLaunchActivity.isValidPackageName("org.example.player_2"));
        assertTrue(AppLaunchActivity.isValidPackageName("com.vendor._tv"));
    }

    @Test
    public void rejectsMalformedPackageIdentifiers() {
        assertFalse(AppLaunchActivity.isValidPackageName(null));
        assertFalse(AppLaunchActivity.isValidPackageName(""));
        assertFalse(AppLaunchActivity.isValidPackageName("android"));
        assertFalse(AppLaunchActivity.isValidPackageName("com..tv"));
        assertFalse(AppLaunchActivity.isValidPackageName("com.example/player"));
        assertFalse(AppLaunchActivity.isValidPackageName("com.example.bad-name"));
        assertFalse(AppLaunchActivity.isValidPackageName("com.example."));
    }

    @Test
    public void rejectsOverlongPackageIdentifiers() {
        StringBuilder pkg = new StringBuilder("com.");
        while (pkg.length() <= 255) pkg.append('a');
        assertFalse(AppLaunchActivity.isValidPackageName(pkg.toString()));
    }
}
