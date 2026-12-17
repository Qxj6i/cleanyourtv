"""Keep focus-driven motion responsive on a 60 Hz, low-memory Android TV."""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/MainActivity.java"
MOTION = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/Motion.java"


class HaierMotionBudgetTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = MAIN.read_text(encoding="utf-8")

    def test_main_activity_ui_animations_stay_below_300ms(self):
        durations = [int(value) for value in re.findall(r"\.setDuration\((\d+)\)", self.source)]
        self.assertTrue(durations, "Expected explicit motion durations in MainActivity")
        too_slow = sorted(set(value for value in durations if value >= 300))
        self.assertEqual([], too_slow, f"UI motion exceeds the 300 ms craft budget: {too_slow}")

    def test_hero_art_crossfades_do_not_linger_on_dpad_navigation(self):
        durations = [int(value) for value in re.findall(r"fadeHeroArt\((\d+)\)", self.source)]
        self.assertTrue(durations, "Expected explicit hero-art fade durations")
        self.assertLessEqual(max(durations), 180)

    def test_repeated_focus_color_changes_are_short_and_interruptible(self):
        self.assertIn("stopAmbientAnimation();", self.source)
        self.assertRegex(self.source, r"ambientAnimator\.setDuration\(1[0-9]{2}\);")


if __name__ == "__main__":
    unittest.main()
