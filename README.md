# Open Notes Customized

An Android notes app with Markdown editing, note widgets, and in-place editing of external text files.

## Usage

- Add the **Notes** widget to the home screen and select a note. Headings, lists, quotes, code, and inline Markdown appear in the widget. Tap a checkbox to update the note, or tap the widget to open the note.
- Tap the folder beside search to open a text file. You can also use **Open with** or **Edit** in a file manager. Supported formats include Markdown, JSON, JSON Lines, JSON5, GeoJSON, CSV, XML, YAML, TOML, configuration files, scripts, and subtitles.
- To create a separate note from a text or Markdown file, use **Import Notes** in backup settings or share the file with Open Notes.
- Use **Save** to write back to the original when the provider grants write access. Use **Save a copy** to keep a separate file. Files can be up to 4 MB and must use UTF-8 or Unicode with a byte order mark.

## Build and release

With JDK 21 and Android SDK 36 installed, run the local Gradle wrapper.

```sh
./gradlew :app:testFdroidDebugUnitTest :app:lintFdroidRelease :app:assembleFdroidRelease
```

For a GitHub release, increment the version code and version name on `dev`, validate the build, then fast-forward `main` to the tested commit. Sign the F-Droid APK locally with the fork's existing release key, verify the signature, and include the APK's SHA-256 checksum in the release. Publish the signed APK with `gh release create --target <commit>`.

## Debug signing key backup

The key used for the `v1.7.0-debug` prerelease is backed up as the `OPEN_NOTES_DEBUG_KEYSTORE_B64` GitHub Actions repository secret. GitHub only exposes its value to authorized workflows. For recovery, use a temporary maintainer-run workflow on a trusted ref. Decode the secret inside the runner and encrypt the keystore to a recovery public key before uploading the encrypted file as an artifact. Keep the decoded keystore out of logs and artifacts. After decrypting locally, check that the certificate for alias `androiddebugkey` matches the published `v1.7.0-debug` APK with `apksigner verify --print-certs`.
