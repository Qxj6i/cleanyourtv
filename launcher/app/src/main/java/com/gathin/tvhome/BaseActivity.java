package com.gathin.tvhome;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

/** Common window host: ONE Display is applied once to the DecorView for every launcher-owned screen. */
abstract class BaseActivity extends Activity {
    private View decor;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        decor = getWindow().getDecorView();
        decor.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> applyWindowFraming());
    }

    @Override protected void onResume() {
        super.onResume();
        applyWindowFraming();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyWindowFraming();
    }

    protected final void applyWindowFraming() {
        if (decor == null) decor = getWindow().getDecorView();
        android.content.SharedPreferences prefs = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        ScreenArea.recoverIfExpired(prefs);
        ScreenArea.apply(decor, prefs);
    }
}
