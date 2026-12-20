"""The HAIER ONE fork ships its own owner-facing defaults, not the generic upstream demo profile."""
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / "launcher/app/src/main/res/values/config.xml"


class HaierProfileTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.root = ET.parse(CONFIG).getroot()

    def resource(self, tag, name):
        node = self.root.find(f"./{tag}[@name='{name}']")
        self.assertIsNotNone(node, f"Missing {tag} {name}")
        return (node.text or "").strip()

    def test_haier_one_opens_with_a_coherent_home_experience(self):
        for key in ("launcher_settings_button", "icon_only_buttons", "icon_only_inputs",
                    "library_button", "app_library", "cinematic_home", "cinematic_white_focus",
                    "dock_glass", "dock_even_padding"):
            with self.subTest(key=key):
                self.assertEqual(self.resource("bool", key), "true")
        for key in ("show_library_pill", "cinematic_dots", "ambient_glow", "advanced_effects"):
            with self.subTest(key=key):
                self.assertEqual(self.resource("bool", key), "false")
        self.assertEqual(self.resource("integer", "cinematic_scrim"), "92")
        self.assertEqual(self.resource("integer", "cinematic_art"), "38")
        self.assertEqual(self.resource("integer", "home_idle_clock_minutes"), "10")
        self.assertEqual(self.resource("bool", "reduced_motion"), "false")


if __name__ == "__main__":
    unittest.main()
