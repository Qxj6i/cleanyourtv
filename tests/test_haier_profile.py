"""The HAIER ONE fork ships its own owner-facing defaults, not the generic upstream demo profile."""
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / "launcher/app/src/main/res/values/config.xml"


def resource(tag, name):
    root = ET.parse(CONFIG).getroot()
    node = root.find(f"./{tag}[@name='{name}']")
    if node is None:
        raise AssertionError(f"Missing {tag} {name}")
    return (node.text or "").strip()


def test_haier_one_opens_with_a_coherent_home_experience():
    for key in ("launcher_settings_button", "icon_only_buttons", "icon_only_inputs",
                "library_button", "app_library", "cinematic_home", "cinematic_white_focus",
                "dock_glass", "dock_even_padding"):
        assert resource("bool", key) == "true", key
    for key in ("show_library_pill", "cinematic_dots", "ambient_glow", "advanced_effects"):
        assert resource("bool", key) == "false", key
    assert resource("integer", "cinematic_scrim") == "92"
    assert resource("integer", "cinematic_art") == "38"
    assert resource("integer", "home_idle_clock_minutes") == "10"
    assert resource("bool", "reduced_motion") == "false"
