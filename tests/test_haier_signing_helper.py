"""Keep the phone-friendly signing helper safe and non-destructive."""
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / "tools/haier-one-create-signing-key.sh"


class HaierSigningHelperTest(unittest.TestCase):
    def test_helper_uses_private_home_and_restrictive_permissions(self):
        source = SCRIPT.read_text(encoding="utf-8")
        self.assertIn('KEY_DIR="${HOME}/.haier-one-keys"', source)
        self.assertIn("umask 077", source)
        self.assertIn('chmod 700 "$KEY_DIR"', source)
        self.assertIn('chmod 600 "$KEYSTORE"', source)
        self.assertIn('chmod 600 "$BASE64_FILE"', source)

    def test_helper_refuses_to_overwrite_an_existing_key(self):
        source = SCRIPT.read_text(encoding="utf-8")
        self.assertIn('[[ -e "$KEYSTORE" || -e "$BASE64_FILE" ]]', source)
        self.assertIn("refusing to overwrite it", source)

    def test_helper_never_prints_the_private_key_or_password(self):
        source = SCRIPT.read_text(encoding="utf-8")
        self.assertIn('base64 < "$KEYSTORE" | tr -d', source)
        self.assertNotIn('cat "$BASE64_FILE"', source)
        self.assertNotIn("echo \"$BASE64", source)
        self.assertNotIn("STORE_PASSWORD=", source)

    def test_helper_has_valid_bash_syntax(self):
        result = subprocess.run(["bash", "-n", str(SCRIPT)], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)

    def test_helper_creates_a_pkcs12_key_with_the_documented_alias(self):
        source = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("-storetype PKCS12", source)
        self.assertIn('-alias "$ALIAS"', source)
        self.assertIn('ALIAS="haier-one"', source)


if __name__ == "__main__":
    unittest.main()
