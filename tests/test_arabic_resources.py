"""Guard Arabic resource parity and formatting placeholders without pretending this is a language-quality review."""
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ENGLISH = ROOT / "launcher/app/src/main/res/values/strings.xml"
ARABIC = ROOT / "launcher/app/src/main/res/values-ar/strings.xml"
ARABIC_BOOLS = ROOT / "launcher/app/src/main/res/values-ar/bools.xml"
ARABIC_FONTS = ROOT / "launcher/app/src/main/res/values-ar/fonts.xml"
ANDROID_FORMAT = re.compile(r"%(?:\d+\$)?[-#+ 0,(<]*\d*(?:\.\d+)?(?:[tT][a-zA-Z]|[bBhHsScCdoxXeEfgGaA%n])")


def resources(path):
    root = ET.parse(path).getroot()
    return {
        (node.tag, node.get("name")): node
        for node in root
        if node.tag in ("string", "plurals")
    }


def placeholders(text):
    return sorted(ANDROID_FORMAT.findall(text or ""))


def plural_placeholders(node):
    return sorted(
        tuple(placeholders(item.text))
        for item in node.findall("item")
    )


class ArabicResourcesTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.english = resources(ENGLISH)
        cls.arabic = resources(ARABIC)

    def test_format_placeholder_parser_accepts_valid_flags_and_ignores_literal_percent_text(self):
        self.assertEqual(["% 5d"], placeholders("value: % 5d"))
        self.assertEqual(["%1$tY"], placeholders("year: %1$tY"))
        self.assertEqual(["%%"], placeholders("literal percent: %%"))
        self.assertEqual([], placeholders("100% if the setting is enabled"))

    def test_arabic_resource_names_match_english(self):
        self.assertEqual(
            set(self.english),
            set(self.arabic),
            "Arabic resources must cover the same string and plural names as English",
        )

    def test_string_format_placeholders_are_preserved(self):
        for key, english_node in self.english.items():
            if key[0] != "string":
                continue
            with self.subTest(resource=key[1]):
                self.assertEqual(
                    placeholders(english_node.text),
                    placeholders(self.arabic[key].text),
                    f"Formatting placeholders differ for {key[1]}",
                )

    def test_plural_resources_preserve_placeholders_in_every_quantity(self):
        for key, english_node in self.english.items():
            if key[0] != "plurals":
                continue
            with self.subTest(resource=key[1]):
                expected = set(tuple(placeholders(item.text)) for item in english_node.findall("item"))
                actual = plural_placeholders(self.arabic[key])
                self.assertTrue(actual, f"Arabic plural {key[1]} has no quantity items")
                for item_placeholders in actual:
                    self.assertIn(
                        tuple(item_placeholders),
                        expected,
                        f"Unexpected placeholders in Arabic plural {key[1]}",
                    )

    def test_arabic_uses_explicit_rtl_layout_paths(self):
        root = ET.parse(ARABIC_BOOLS).getroot()
        for name in ("rtl_app_grid", "rtl_menu_bar"):
            node = root.find(f"./bool[@name='{name}']")
            self.assertIsNotNone(node, f"Missing Arabic RTL flag {name}")
            self.assertEqual((node.text or "").strip(), "true")

    def test_arabic_display_fonts_avoid_thin_weights(self):
        root = ET.parse(ARABIC_FONTS).getroot()
        for name in ("font_light", "font_extralight"):
            with self.subTest(font=name):
                node = root.find(f"./string[@name='{name}']")
                self.assertIsNotNone(node, f"Missing Arabic font mapping {name}")
                self.assertEqual(
                    (node.text or "").strip(),
                    "@font/ibm_plex_sans_arabic",
                    f"Arabic {name} must use the bundled regular face, not a thin system weight at TV viewing distance",
                )


if __name__ == "__main__":
    unittest.main()
