package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import java.util.regex.Pattern;

/**
 * Handles market://launch?id=<package> (Android TV Remote "launch app" by package name), which the
 * stock launcher normally serves: opens the app's TV launch intent, then the phone launch intent.
 *
 * This activity is exported for that deep link, so it validates the action, URI shape, and package
 * identifier before asking PackageManager to resolve anything.
 */
public class AppLaunchActivity extends Activity {
    private static final Pattern PACKAGE_NAME = Pattern.compile(
            "(?:[A-Za-z_][A-Za-z0-9_]*\\.)+[A-Za-z_][A-Za-z0-9_]*");

    static boolean isValidPackageName(String pkg) {
        return pkg != null && pkg.length() <= 255 && PACKAGE_NAME.matcher(pkg).matches();
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Intent intent = getIntent();
            Uri data = intent == null ? null : intent.getData();
            if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())
                    || data == null || !"market".equals(data.getScheme())
                    || !"launch".equals(data.getHost()) || data.getPort() != -1
                    || data.getUserInfo() != null || data.getFragment() != null
                    || (data.getPath() != null && !data.getPath().isEmpty())
                    || !data.getQueryParameterNames().equals(java.util.Collections.singleton("id"))
                    || data.getQueryParameters("id").size() != 1) {
                return;
            }

            String pkg = data.getQueryParameter("id");
            if (!isValidPackageName(pkg)) return;

            Intent launch = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            if (launch == null) launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException ignored) {
        } finally {
            finish();
        }
    }
}
