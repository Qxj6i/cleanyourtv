"""Keep release signing secrets scoped to the trusted development push workflow."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GRADLE = (ROOT / "launcher/app/build.gradle").read_text(encoding="utf-8")
WORKFLOW = (ROOT / ".github/workflows/ci.yml").read_text(encoding="utf-8")
GUIDE = (ROOT / "docs/haier-one-signing.md").read_text(encoding="utf-8")

SECRETS = (
    "HAIER_ONE_KEYSTORE_BASE64",
    "HAIER_ONE_STORE_PASSWORD",
    "HAIER_ONE_KEY_ALIAS",
    "HAIER_ONE_KEY_PASSWORD",
)
TRUSTED_PUSH = "github.event_name == 'push' && github.ref == 'refs/heads/haier-one/development'"


class HaierSigningContractTest(unittest.TestCase):
    def test_gradle_requires_all_four_values_or_uses_debug_fallback(self):
        for secret in SECRETS:
            with self.subTest(secret=secret):
                self.assertIn(secret, GRADLE)
        self.assertIn("haierOneHasAnySigningValue && !haierOneUsePersistentSigning", GRADLE)
        self.assertIn("signingConfigs.debug", GRADLE)
        self.assertIn("signingConfigs.haierOneRelease", GRADLE)

    def test_signing_secrets_are_scoped_to_trusted_development_pushes(self):
        self.assertGreaterEqual(WORKFLOW.count(TRUSTED_PUSH), 5)
        for secret in SECRETS:
            with self.subTest(secret=secret):
                self.assertIn(f"secrets.{secret}", WORKFLOW)

    def test_signing_guide_documents_every_secret_and_key_loss_risk(self):
        for secret in SECRETS:
            with self.subTest(secret=secret):
                self.assertIn(secret, GUIDE)
        self.assertIn("Losing the keystore", GUIDE)
        self.assertIn("Pull-request builds never receive these secrets", GUIDE)
        self.assertIn("configuring a persistent key does not make it match", GUIDE)


if __name__ == "__main__":
    unittest.main()
