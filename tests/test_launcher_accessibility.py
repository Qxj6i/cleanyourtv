"""The app tile's clickable surface is the single accessible node for its visual label."""

import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/AppAdapter.java"


class TileAccessibilityTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = SOURCE.read_text(encoding="utf-8")

    def test_clickable_tile_announces_its_complete_name(self):
        self.assertIn("h.card.setContentDescription(e.name);", self.source)
        self.assertIn('this.name = caption == null ? label : label + " \\u00B7 " + caption;', self.source)

    def test_empty_dock_slot_clears_a_recycled_accessibility_label(self):
        empty = self.source.split("if (e.kind == Entry.EMPTY)", 1)[1].split("return;", 1)[0]
        self.assertIn("h.card.setContentDescription(null);", empty)

    def test_visual_text_children_do_not_duplicate_the_card_announcement(self):
        self.assertIn("label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);", self.source)
        self.assertIn("name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);", self.source)


if __name__ == "__main__":
    unittest.main()
