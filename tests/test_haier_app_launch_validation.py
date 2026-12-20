"""The exported Android TV remote deep link must validate its intent and package argument."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "launcher/app/src/main/java/com/gathin/tvhome/AppLaunchActivity.java"


class HaierAppLaunchValidationTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = SOURCE.read_text(encoding="utf-8")

    def test_exported_deep_link_checks_action_scheme_and_host(self):
        self.assertIn("Intent.ACTION_VIEW.equals(intent.getAction())", self.source)
        self.assertIn('"market".equals(data.getScheme())', self.source)
        self.assertIn('"launch".equals(data.getHost())', self.source)

    def test_package_name_is_validated_before_package_manager_lookup(self):
        guard = self.source.find("if (!isValidPackageName(pkg))")
        leanback_lookup = self.source.find("getLeanbackLaunchIntentForPackage(pkg)")
        phone_lookup = self.source.find("getLaunchIntentForPackage(pkg)")
        self.assertGreaterEqual(guard, 0, "Missing package-name validation")
        self.assertGreater(leanback_lookup, guard)
        self.assertGreater(phone_lookup, guard)

    def test_package_name_validation_is_strict_and_bounded(self):
        self.assertIn("PACKAGE_NAME", self.source)
        self.assertIn("[A-Za-z0-9_]", self.source)
        self.assertIn("Pattern.compile", self.source)


if __name__ == "__main__":
    unittest.main()
