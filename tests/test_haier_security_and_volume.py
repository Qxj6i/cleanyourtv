"""Guardrails for HAIER ONE's exported app-launch endpoint and local volume HUD."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP_LAUNCH = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/AppLaunchActivity.java"
VOLUME = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/VolumeOverlay.java"
MAIN = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/MainActivity.java"
MANIFEST = ROOT / "launcher/app/src/main/AndroidManifest.xml"
RELEASE = ROOT / "launcher/app/src/release/AndroidManifest.xml"


class HaierSecurityAndVolumeTest(unittest.TestCase):
    def test_exported_launch_activity_validates_the_entire_uri(self):
        source = APP_LAUNCH.read_text(encoding="utf-8")
        for required in (
            "Intent.ACTION_VIEW.equals(intent.getAction())",
            '"market".equals(data.getScheme())',
            '"launch".equals(data.getHost())',
            "data.getFragment() != null",
            "data.getQueryParameterNames().equals(java.util.Collections.singleton(\"id\"))",
            "data.getQueryParameters(\"id\").size() != 1",
            "if (!isValidPackageName(pkg)) return;",
        ):
            with self.subTest(required=required):
                self.assertIn(required, source)

    def test_release_removes_optional_accessibility_and_notification_services(self):
        source = RELEASE.read_text(encoding="utf-8")
        for service in ("GuardRevival", "HomeKeyService", "InputKeyService"):
            with self.subTest(service=service):
                self.assertIn(f'android:name="com.gathin.tvhome.{service}"', source)
                self.assertIn('tools:node="remove"', source)

    def test_launcher_does_not_request_internet_or_location_for_home_ui(self):
        source = MANIFEST.read_text(encoding="utf-8")
        self.assertNotIn('android.permission.INTERNET', source)
        self.assertNotIn('android.permission.ACCESS_FINE_LOCATION', source)
        self.assertIn('android:allowBackup="false"', source)

    def test_custom_volume_ui_is_local_to_the_home_activity(self):
        source = VOLUME.read_text(encoding="utf-8")
        activity = MAIN.read_text(encoding="utf-8")
        self.assertIn("root.addView(panel, panelParams)", source)
        self.assertIn("audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)", source)
        self.assertIn('android.permission.MODIFY_AUDIO_SETTINGS', MANIFEST.read_text(encoding="utf-8"))
        self.assertIn("catch (SecurityException unavailable)", source)
        self.assertIn("volumeOverlay.handle(event)", activity)
        self.assertIn("volumeOverlay.dismiss()", activity)
        self.assertIn("void dismiss()", source)
        self.assertNotIn("WindowManager", source)
        self.assertNotIn("SYSTEM_ALERT_WINDOW", source)

    def test_diagnostics_screen_is_private_and_read_only(self):
        manifest = MANIFEST.read_text(encoding="utf-8")
        source = (ROOT / "launcher/app/src/main/java/com/gathin/tvhome/DiagnosticsActivity.java").read_text(encoding="utf-8")
        self.assertIn('android:name=".DiagnosticsActivity"', manifest)
        self.assertIn('android:exported="false"', manifest[manifest.find('android:name=".DiagnosticsActivity"'):])
        self.assertIn('Read-only, offline diagnostics', source)
        self.assertIn('new FileReader("/proc/stat")', source)
        self.assertIn('new FileReader("/proc/meminfo")', source)
        self.assertNotIn("startActivity", source)
        self.assertNotIn("Settings.Global.put", source)

    def test_settings_backup_uses_scoped_storage_picker_and_strict_allowlist(self):
        manifest = MANIFEST.read_text(encoding="utf-8")
        source = (ROOT / "launcher/app/src/main/java/com/gathin/tvhome/SettingsBackup.java").read_text(encoding="utf-8")
        activity = (ROOT / "launcher/app/src/main/java/com/gathin/tvhome/SettingsBackupActivity.java").read_text(encoding="utf-8")
        self.assertIn('android:name=".SettingsBackupActivity"', manifest)
        self.assertIn("static final int MAX_BYTES = 32 * 1024", source)
        self.assertIn("if (!KEYS.contains(key))", source)
        self.assertIn("integerIn(value, ScreenArea.MIN_SIZE_PERCENT", source)
        self.assertIn("new Intent(Intent.ACTION_CREATE_DOCUMENT)", activity)
        self.assertIn("new Intent(Intent.ACTION_OPEN_DOCUMENT)", activity)
        self.assertIn("SettingsBackup.parse(json)", activity)
        self.assertIn("SettingsBackup.exportJson(preferences, Config.load(this))", activity)
        self.assertIn("OpenOnStart.skipThisBoot(this)", activity)
        self.assertIn('for (String required : new String[]', source)
        self.assertNotIn("MANAGE_EXTERNAL_STORAGE", manifest)
        self.assertNotIn("WRITE_EXTERNAL_STORAGE", manifest)


if __name__ == "__main__":
    unittest.main()
