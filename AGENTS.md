# Open Notes Customized

- This is the HensuCG/open-notes-customized fork. Commit changes on `dev`; fast-forward `main` to the tested release commit when publishing.
- Use the installed Android CLI (`android --help`) and local Gradle wrapper. Use JDK 21 (the source target is Java 17) and the installed Android SDK; do not replace existing toolchains.
- Validate feature changes with `./gradlew :app:testFdroidDebugUnitTest :app:lintFdroidRelease :app:assembleFdroidRelease`. Use the `fdroid` variant for GitHub APK releases (`com.opennotes`).
- Build and sign release APKs locally, then publish using `gh release create --target <commit>`. Increment both `versionCode` and `versionName`. Do not publish unsigned APKs or use GitHub Actions to build release assets.
- Keep the fork's signing key in the ignored `.signing/` directory. Reuse it for every release, keep passwords private, and never commit the key or passwords. Verify APK signatures and record the SHA-256 checksum with each release.
- Preserve existing note data: every Room schema change needs a migration registered in `AppModule`. Include new persistent note fields in both entity mappings and backup serialization, with defaults for older backups.
- Line numbering is per note. `LineNumbering` replaces only leading integer-plus-dot prefixes, numbers blank physical lines, and maps selection/composition offsets. Route every content edit, including images and formatting, through normalization while enabled. Disabling keeps the current text.
- Pure black widgets are independent of the app and system theme. Apply black backgrounds and white text to note, empty-state, and add-note widgets. Refresh both widget types after the preference changes.
- Add user-facing strings to English, French, and Spanish resources. Keep README usage and release instructions current.
- `app/lint-baseline.xml` records only the 65 pre-existing upstream translation gaps. Do not add new feature strings or suppress other checks in that baseline.
- Both note-field overloads must request `KeyboardCapitalization.Sentences` so the IME can capitalize after sentence punctuation. Preserve user-entered text and casing; do not implement capitalization by rewriting note content.
- Use `android emulator list` to find an AVD, create `medium_phone` if needed, and start it with the Android CLI for keyboard and input behavior changes. Run `NoteKeyboardCapitalizationTest` against Android's actual input connection, not just a keyboard-options constant.

- Open external text files with the folder button beside search or a file manager's Open with/Edit menu. Supported files are UTF-8 or Unicode with a BOM, up to 4 MB.
- External documents are edited in place through granted content URIs, with explicit Save and Save a copy actions. Preserve encoding/BOM/newlines, keep private drafts across recreation, and detect external changes before truncating a file. Do not import a file as a note or silently overwrite a read-only/conflicting source.
- Every repository write, deletion, and bulk import must schedule a durable widget refresh. Glance's in-memory Flow collection expires; it is not a refresh mechanism by itself. Widget checkbox callbacks must atomically edit the latest row, validate the widget binding and expected source line, and preserve other note fields.
- Use the shared Markdown parser so checkboxes take precedence over generic lists. Test widget taps, app edits after Glance inactivity, and both directions of database synchronization on an emulator. Grant widget binding only to the emulator test package with `adb shell appwidget grantbind --package com.opennotes --user 0`.
- Render widget inline Markdown with Android parcelable text spans derived from the app's Markdown parser. Keep fenced code literal and task taps bound to their original source lines.
- When adding external text formats, cover both the codec's filename and MIME checks and the Android Open with filters. Keep the folder picker available for text files whose providers use generic MIME types or opaque URIs.

- The fork and upstream shipped different Room version 7 schemas. Preserve the conditional version 7 to 8 migration and test the version 6, fork version 7, and upstream version 7 upgrade fixtures. Keep file-manager Open with and Edit routed to in-place editing. Use the import picker or Share to create a note from a text file.
