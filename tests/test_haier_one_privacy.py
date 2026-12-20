"""HAIER ONE requests only the network metadata its home screen actually displays.

The Wi-Fi pill needs connectivity type and signal, not the SSID. Network names can reveal
a household or workplace, and reading them on Android 10+ requires location access.
"""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "launcher/app/src/main/AndroidManifest.xml"
MAIN = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/MainActivity.java"


class HaierOnePrivacyTest(unittest.TestCase):
    def test_launcher_does_not_request_location_to_read_wifi_name(self):
        manifest = MANIFEST.read_text(encoding="utf-8")
        self.assertNotIn("android.permission.ACCESS_FINE_LOCATION", manifest)
        self.assertNotIn("android.permission.ACCESS_COARSE_LOCATION", manifest)

    def test_network_pill_does_not_read_or_display_ssid(self):
        source = MAIN.read_text(encoding="utf-8")
        self.assertNotIn(".getSSID()", source)
        self.assertIn("getConnectionInfo()", source)
        self.assertIn("WifiManager.calculateSignalLevel", source)

    def test_core_launcher_does_not_need_internet_permission(self):
        manifest = MANIFEST.read_text(encoding="utf-8")
        self.assertNotIn('android.permission.INTERNET', manifest)


if __name__ == "__main__":
    unittest.main()
