# HAIER ONE release signing

The release APK is signed so Android can verify updates. Every update must be signed by the same certificate as the installed app; a different certificate cannot update-install over it.

## Supported modes

- **No signing secrets configured:** local and pull-request builds use Gradle's debug key. GitHub-hosted runners generate that key independently, so fingerprints can change between runs. Treat these APKs as test builds, not guaranteed in-place updates.
- **Owner-managed key configured:** trusted pushes to this repository use the persistent keystore supplied through GitHub Actions secrets. Pull-request builds never receive these secrets.

## Configure a persistent key

Generate one private keystore and keep a secure backup. Do not commit it, upload it as a workflow artifact, or paste its passwords into chat.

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

## Recovery warning

Losing the keystore or either password can permanently prevent updates over the installed HAIER ONE package. Keep an offline backup in a place controlled by the device owner. Do not rotate the key for an installed package; a deliberate package replacement would require a separately planned migration and backup.
