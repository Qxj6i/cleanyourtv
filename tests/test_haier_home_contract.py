"""Keep HAIER ONE eligible as a reversible Android TV Home, not merely a launchable app."""
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "launcher/app/src/main/AndroidManifest.xml"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class HaierHomeContractTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.manifest = ET.parse(MANIFEST).getroot()
        cls.application = cls.manifest.find("application")
        cls.main = cls.application.find(f"./activity[@{ANDROID}name='.MainActivity']")

    def test_main_activity_is_exported_for_home_resolution(self):
        self.assertIsNotNone(self.main, "MainActivity must remain in the manifest")
        self.assertEqual(self.main.get(ANDROID + "exported"), "true")

    def test_main_activity_declares_a_complete_home_intent_filter(self):
        for intent_filter in self.main.findall("intent-filter"):
            actions = {
                node.get(ANDROID + "name")
                for node in intent_filter.findall("action")
            }
            categories = {
                node.get(ANDROID + "name")
                for node in intent_filter.findall("category")
            }
            if (
                "android.intent.action.MAIN" in actions
                and "android.intent.category.HOME" in categories
                and "android.intent.category.DEFAULT" in categories
            ):
                return
        self.fail("MainActivity needs MAIN + HOME + DEFAULT in the same intent filter")

    def test_main_activity_remains_visible_in_android_tv_app_lists(self):
        for intent_filter in self.main.findall("intent-filter"):
            actions = {
                node.get(ANDROID + "name")
                for node in intent_filter.findall("action")
            }
            categories = {
                node.get(ANDROID + "name")
                for node in intent_filter.findall("category")
            }
            if (
                "android.intent.action.MAIN" in actions
                and "android.intent.category.LEANBACK_LAUNCHER" in categories
            ):
                return
        self.fail("MainActivity needs MAIN + LEANBACK_LAUNCHER for TV app discovery")


if __name__ == "__main__":
    unittest.main()
