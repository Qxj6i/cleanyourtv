# HAIER ONE release signing

The release APK is signed so Android can verify updates. Every update must be signed by the same certificate as the installed app; a different certificate cannot update-install over it.

## Supported modes

- **No signing secrets configured:** local and pull-request builds use Gradle's debug key. GitHub-hosted runners generate that key independently, so fingerprints can change between runs. Treat these APKs as test builds, not guaranteed in-place updates.
- **Owner-managed key configured:** pushes to `haier-one/development` use the persistent keystore supplied through GitHub Actions secrets. Pull-request builds never receive these secrets.

## Configure a persistent key

Generate one private keystore and keep a secure backup. Do not commit it, upload it as a workflow artifact, or paste its passwords into chat.

A helper script is provided at `tools/haier-one-create-signing-key.sh`. It is designed for a phone running Termux or a computer with Java `keytool`; it creates the key in the user's private home directory, refuses to overwrite an existing key, applies restrictive file permissions, and writes a separate Base64 file without printing the secret.

Run it from a trusted checkout:

```sh
bash tools/haier-one-create-signing-key.sh
```

Then inspect the generated Base64 file locally and paste its contents directly into the GitHub secret field. Do not paste it into ChatGPT, a GitHub issue, a commit, or a chat.

Example using a local Java `keytool` installation:

```sh
keytool -genkeypair -v \
  -keystore haier-one-release.jks \
  -alias haier-one \
  -keyalg RSA -keysize 2048 -validity 10000

base64 < haier-one-release.jks | tr -d '\r\n'
```

In the repository's **Settings → Secrets and variables → Actions**, add these repository secrets:

| Secret | Value |
|---|---|
| `HAIER_ONE_KEYSTORE_BASE64` | The one-line Base64 output of the keystore |
| `HAIER_ONE_STORE_PASSWORD` | Keystore password |
| `HAIER_ONE_KEY_ALIAS` | `keytool` alias, e.g. `haier-one` |
| `HAIER_ONE_KEY_PASSWORD` | Password for that key |

All four values are required. A partial configuration fails the build instead of silently signing with another key.

After configuration, the release metadata file in each push artifact reports the APK SHA-256 and signing-certificate SHA-256. Confirm the certificate fingerprint remains identical between builds before installing an update.

**Migration from an already-installed debug build:** configuring a persistent key does not make it match an APK previously signed by a runner-generated debug key. Compare the installed app's signing certificate with the new artifact first. If the fingerprints differ, Android will reject an in-place update. Do not uninstall the installed app or clear its data as a workaround; plan that migration separately and only with the owner's explicit approval.

## Recovery warning

Losing the keystore or either password can permanently prevent updates over the installed HAIER ONE package. Keep an offline backup in a place controlled by the device owner. Do not rotate the key for an installed package; a deliberate package replacement would require a separately planned migration and backup.


## Phone-only key creation (Termux)

The owner can create the persistent key from an Android phone; a PC is not inherently required if Termux and its Java package are available. Keep the keystore in Termux's private home, not shared storage.

```sh
pkg update
pkg install openjdk-21
mkdir -p "$HOME/.haier-one-keys"
chmod 700 "$HOME/.haier-one-keys"
keytool -genkeypair -v \
  -keystore "$HOME/.haier-one-keys/haier-one-release.jks" \
  -alias haier-one -keyalg RSA -keysize 2048 -validity 10000
chmod 600 "$HOME/.haier-one-keys/haier-one-release.jks"
base64 -w 0 "$HOME/.haier-one-keys/haier-one-release.jks" > "$HOME/.haier-one-keys/keystore.base64"
```

Use the password prompts interactively; do not put passwords in shell command history. Keep two secure backups of the original `.jks` file. Never send the keystore, Base64 value, or passwords in a ChatGPT message, issue, commit, or PR.

Open the repository in a trusted browser session on the phone. In **Settings → Secrets and variables → Actions**, create the four repository secrets listed above. Paste the Base64 file contents only into `HAIER_ONE_KEYSTORE_BASE64`; enter the two passwords and alias in their matching fields. GitHub does not show secret values again after saving. Do not put any of these values in Variables, workflow YAML, or repository files.

After saving, push a normal commit to `haier-one/development` (or use a trusted workflow run) and inspect `HAIER-ONE-RELEASE.txt`. The line must say `owner-managed persistent keystore`. Record the certificate SHA-256 fingerprint in a private place and confirm it remains identical on every subsequent release.

**Important migration gate:** this repository's current CI artifacts are signed with the runner's temporary debug key because `HAIER_ONE_KEYSTORE_BASE64` was empty in the latest trusted push. Do not install a persistent-key APK over an already-installed HAIER ONE until its installed signing certificate has been compared and a migration path is agreed. Do not uninstall or clear app data merely to get past a signature mismatch.
