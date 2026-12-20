"""The launcher settings screen keeps its controls in a small, consistent TV-first layout."""
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LAYOUT = ROOT / "launcher/app/src/main/res/layout/activity_launcher_settings.xml"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class HaierSettingsLayoutTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.root = ET.parse(LAYOUT).getroot()

    def test_settings_are_grouped_into_three_glass_panels(self):
        panels = self.root.findall(f".//LinearLayout[@{ANDROID}background='@drawable/glass_panel']")
        self.assertEqual(len(panels), 3)

    def test_all_existing_remote_settings_controls_remain_in_the_layout(self):
        expected = {
            "settingsScroll", "reorderChoice", "columns4", "columns5", "columns6", "columns7",
            "rows0", "rows1", "rows2", "rows3",
            "dock100", "dock70", "dock50", "dock30",
            "clockSystem", "clock12", "clock24",
            "screenAreaChoice", "screenAreaHint", "wallpaperChoice", "themeStudioChoice",
            "animationsChoice", "advancedChoice", "openOnStartChoice",
            "followThemeChoice", "defaultHomeChoice", "soundSettingsChoice",
            "tvSettingsChoice", "diagnosticsChoice", "backupChoice",
        }
        actual = {
            node.get(ANDROID + "id", "").rsplit("/", 1)[-1]
            for node in self.root.iter()
            if node.get(ANDROID + "id")
        }
        self.assertEqual(expected, actual)

    def find_id(self, name):
        for node in self.root.iter():
            if node.get(ANDROID + "id") == "@+id/" + name:
                return node
        return None

    def test_numeric_choice_rows_remain_horizontal_for_dpad_navigation(self):
        for first, last in (("columns4", "columns7"), ("rows0", "rows3"),
                            ("dock100", "dock30"), ("clockSystem", "clock24")):
            with self.subTest(first=first):
                first_node = self.find_id(first)
                last_node = self.find_id(last)
                self.assertIsNotNone(first_node)
                self.assertIsNotNone(last_node)
                self.assertIs(self._parent_of(first_node), self._parent_of(last_node))
                self.assertEqual(self._parent_of(first_node).get(ANDROID + "orientation"), "horizontal")

    def _parent_of(self, target):
        for node in self.root.iter():
            if target in list(node):
                return node
        return None

    def test_settings_typography_and_focus_targets_are_tv_readable(self):
        styles = (ROOT / "launcher/app/src/main/res/values/styles.xml").read_text(encoding="utf-8")
        self.assertIn('<item name="android:layout_height">58dp</item>', styles)
        self.assertIn('<item name="android:textSize">36sp</item>', styles)
        self.assertIn('<item name="android:textSize">21sp</item>', styles)
        self.assertIn('<item name="android:textSize">16sp</item>', styles)


if __name__ == "__main__":
    unittest.main()
