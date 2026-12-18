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


## Phone-only signing setup and recovery (Termux)

The current owner-managed key created for this project is expected at:

- PKCS12 keystore: `$HOME/.haier-one-keys/haier-one-release.p12`
- Base64 copy: `$HOME/.haier-one-keys/haier-one-release.base64`
- Alias: `haier-one`

**Do not generate a new key or overwrite either file.** First verify that the existing PKCS12 file is readable by OpenSSL:

```sh
openssl pkcs12 -info -in "$HOME/.haier-one-keys/haier-one-release.p12" -noout
```

Enter the existing keystore password at the prompt; do not put it in the command or send it in chat. Continue only if OpenSSL reports that the MAC is verified and can read the certificate/key bags. If it reports an EOF, malformed ASN.1/PKCS12, or MAC/password error, stop and preserve the original files; do not overwrite the key.

If the local PKCS12 validates, regenerate the Base64 file directly from that exact keystore:

```sh
base64 -w 0 "$HOME/.haier-one-keys/haier-one-release.p12" > "$HOME/.haier-one-keys/haier-one-release.base64"
wc -c < "$HOME/.haier-one-keys/haier-one-release.base64"
```

The second command prints only the character count, not the secret. To copy the contents manually in Termux:

```sh
cat "$HOME/.haier-one-keys/haier-one-release.base64"
```

Long-press the terminal output, choose **Select all**, then **Copy**. In the repository's **Settings → Secrets and variables → Actions**, edit only `HAIER_ONE_KEYSTORE_BASE64`, replace its entire value, and save. Paste the complete single-line contents—not the file name, shell prompt, or command. Never paste the Base64 value or password into ChatGPT, an issue, a commit, or a PR.

Keep the other secrets unchanged unless CI specifically identifies one of them:
- `HAIER_ONE_STORE_PASSWORD` (or the supported legacy name `HAIER_ONE_KEYSTORE_PASSWORD`): the existing PKCS12 password.
- `HAIER_ONE_KEY_ALIAS`: `haier-one`.
- `HAIER_ONE_KEY_PASSWORD`: the private-key password.

A successful trusted push must report `owner-managed persistent keystore` in `HAIER-ONE-RELEASE.txt`. Record the certificate SHA-256 fingerprint privately and confirm it remains identical on every subsequent release.

**Important:** the current CI diagnostic shows the Base64 secret decodes to a 2,609-byte file, but Java reports `java.io.EOFException` while opening it. That means the decoded content is not a complete readable PKCS12 file; it is not evidence that the password is wrong. Validate the local `.p12` with OpenSSL first, then refresh only the Base64 secret from that file. Do not uninstall or clear any app to work around signing problems.
