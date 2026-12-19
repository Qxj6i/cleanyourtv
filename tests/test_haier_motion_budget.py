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
        cls.motion = MOTION.read_text(encoding="utf-8")

    def motion_budget(self, name):
        match = re.search(r"\b" + name + r"\s*=\s*(\d+)", self.motion)
        self.assertIsNotNone(match, f"Missing motion budget {name}")
        return int(match.group(1))

    def test_main_activity_ui_animations_stay_below_300ms(self):
        durations = [int(value) for value in re.findall(r"\.setDuration\((\d+)\)", self.source)]
        self.assertTrue(durations, "Expected explicit motion durations in MainActivity")
        too_slow = sorted(set(value for value in durations if value >= 300))
        self.assertEqual([], too_slow, f"UI motion exceeds the 300 ms craft budget: {too_slow}")

    def test_hero_art_crossfades_use_a_short_shared_budget(self):
        self.assertIn("fadeHeroArt(Motion.HERO_ART_FADE_MS)", self.source)
        self.assertLessEqual(self.motion_budget("HERO_ART_FADE_MS"), 180)

    def test_repeated_focus_color_changes_are_short_and_interruptible(self):
        self.assertIn("stopAmbientAnimation();", self.source)
        self.assertIn("ambientAnimator.setDuration(Motion.AMBIENT_COLOR_MS)", self.source)
        for name in (
            "FOCUS_ENTER_MS", "FOCUS_EXIT_MS", "FOCUS_LABEL_MS", "ADVANCED_BANNER_MS",
            "HERO_ENTER_MS", "HERO_SWAP_OUT_MS", "HERO_SWAP_IN_MS",
            "AMBIENT_FADE_MS", "AMBIENT_DIP_MS", "AMBIENT_SETTLE_MS", "AMBIENT_COLOR_MS",
        ):
            with self.subTest(name=name):
                self.assertLess(self.motion_budget(name), 300)


if __name__ == "__main__":
    unittest.main()
