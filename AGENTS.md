# IRL: agent instructions

Any coding agent working in this repository reads this file at the start of a session. It covers what this project is and the full procedure for publishing a release.

## What IRL is

IRL is an offline-first Android screen-time app (`dev.notdropkun.irl`, Kotlin + Jetpack Compose). The phone talks to nothing by default. The only network call is the update check the user starts from Settings.

Requires JDK 17+, Android SDK Platform 37, and Build Tools 36.0.0.

## Ground rules

- Do not change app behaviour, wording, or visuals unless the task asks for it. Surgical edits only, and say what changed.
- Never weaken the privacy claims. No analytics, no telemetry, no cloud storage, and no new permissions without updating `docs/PRIVACY.md` and the README in the same change.
- Never touch the release signing key, the version of an already-published release, or the assets on a published GitHub release.
- The `consumer` flavor (`dev.notdropkun.irl`) is the only shipped build. The `creator` flavor (`dev.notdropkun.irl.creator`) is debug-signed and is never released.

## "Publish this APK"

When the user says "publish this APK", "release this", "ship it", or similar, run this whole procedure end to end and report the result. Do not stop partway for confirmation unless a check fails.

### 1. Read the current state

- `app/build.gradle.kts`, `defaultConfig { versionCode, versionName }`: the single source of truth for the version.
- `gh release list`: the newest published tag.
- The top of `CHANGELOG.md`: the newest section.

Never reuse a version and never go backwards. The last shipped release is v1.0.3, `versionCode = 4`, `versionName = "1.0.3"`, so the next release is at least `versionCode = 5`.

### 2. Bump the version

In `app/build.gradle.kts`, inside `defaultConfig`:

- `versionCode`: previous highest plus one. An integer, never reused and never lowered. Android will not install a lower one over a higher one.
- `versionName`: a semver string. Patch (`1.0.4`) for fixes and polish, minor (`1.1.0`) for new features, major (`2.0.0`) for a redesign. Default to a patch bump.
- The Git tag is `v` plus `versionName`, exactly (`v1.0.4`). The in-app update check compares the release tag with the installed `versionName`, so the two must match.

### 3. Write the changelog entry

Add a new section at the top of `CHANGELOG.md`, above the previous release:

```
## [1.0.4] - YYYY-MM-DD
```

Use `### Added`, `### Changed`, `### Fixed`, and `### Security & Privacy` subsections, only the ones that apply. Match the existing style: a bold lead-in and one plain sentence. This section becomes the release notes, so write it for someone deciding whether to update.

### 4. Commit and push before building

Commit the version bump and the changelog together to `main` and push. The release tag is created from `main`, so the source that produced the APK has to be there first. Never publish from a dirty tree.

### 5. Build the signed consumer release

```powershell
.\gradlew.bat :app:assembleConsumerRelease --no-daemon
```

Output: `app\build\outputs\apk\consumer\release\app-consumer-release.apk`. Wait for `BUILD SUCCESSFUL`. The task already runs lint vital, R8 minification, and packaging, so a green build covers those.

Signing:

- The release signing config is built from four values, each read from a Gradle property or an environment variable: `irlReleaseStoreFile` / `IRL_RELEASE_STORE_FILE`, `irlReleaseStorePassword` / `IRL_RELEASE_STORE_PASSWORD`, `irlReleaseKeyAlias` / `IRL_RELEASE_KEY_ALIAS`, `irlReleaseKeyPassword` / `IRL_RELEASE_KEY_PASSWORD`.
- They are already configured on this machine, in the global `%USERPROFILE%\.gradle\gradle.properties` or the environment. Never print, edit, commit, or ask for them.
- The keystore is `irl-release.p12` and lives outside the repo (`*.p12` is gitignored). Never regenerate it: a new key breaks in-place updates and the in-app updater.
- The trap: if any of the four values is missing, `app/build.gradle.kts` silently falls back to the debug signing config for the release build. The APK then carries the wrong certificate, will not install over an existing IRL, and the updater rejects it. The certificate check in step 6 is what catches this. Never skip it.

### 6. Verify before uploading, all four must pass

Tools live in `%LOCALAPPDATA%\Android\Sdk\build-tools\36.0.0\`: `apksigner.bat` and `aapt2.exe`.

1. Package, version, label, debuggable:

```powershell
aapt2 dump badging app\build\outputs\apk\consumer\release\app-consumer-release.apk
```

Must show `package: name='dev.notdropkun.irl'`, `versionCode='<new>'`, `versionName='<new>'`, `application-label:'IRL'`, and no `application-debuggable`.

2. Permissions:

```powershell
aapt2 dump permissions app\build\outputs\apk\consumer\release\app-consumer-release.apk
```

Must match what the release intends and what `docs/PRIVACY.md` says. Since v1.0.3 that is `android.permission.INTERNET` and `android.permission.REQUEST_INSTALL_PACKAGES`, both for the update check. Any other permission is a stop and ask.

3. Signature:

```powershell
apksigner verify --print-certs app\build\outputs\apk\consumer\release\app-consumer-release.apk
```

The signer certificate SHA-256 must be `9ca6323e4a57d7b052c3a1a425f4024f9fe155682d34ad9940a41f06c9ceae66` (`CN=IRL, O=IRL, C=US`, the key used since v1.0.0). Any other value, especially `CN=Android Debug`, means the release signed with the wrong key. Stop, do not publish, report it.

4. Record the size and hash, both are needed for the release notes:

```powershell
(Get-Item app\build\outputs\apk\consumer\release\app-consumer-release.apk).Length
(Get-FileHash app\build\outputs\apk\consumer\release\app-consumer-release.apk -Algorithm SHA256).Hash
```

If any check fails, fix it or report it. Never publish an APK that failed a check.

### 7. Stage the asset

Copy the APK next to the repo or to the Desktop and name it `IRL-<versionName>.apk`, for example `IRL-1.0.4.apk`. The asset name, the README link, and the updater all use that exact pattern.

### 8. Publish the release

```powershell
gh auth status            # must be notdropkun
gh release view v1.0.4    # must fail: no release with this tag yet
gh release list           # no leftover draft holding v1.0.4
```

A draft release reserves its tag name, and `gh release create` fails while one exists. If a draft with this tag is sitting there, delete the draft first with `gh release delete v1.0.4 --yes`. Never delete a published release.

Build the notes file from the changelog section body for this version (from the line after the `## [x.y.z]` heading up to the next `## [` heading), then a blank line and:

```
**APK:** IRL-1.0.4.apk, <bytes> bytes
**SHA-256:** <hash>
```

Publish:

```powershell
gh release create v1.0.4 .\IRL-1.0.4.apk --target main --title "IRL v1.0.4" --notes-file .\notes-1.0.4.md --latest
```

`--latest` matters. The in-app update check reads `/releases/latest`, so without it the app never sees the update.

### 9. Verify what GitHub is actually serving

```powershell
gh release view v1.0.4 --json tagName,isDraft,isLatest,assets
curl.exe -sS -L -o served.apk https://github.com/notdropkun/IRL/releases/download/v1.0.4/IRL-1.0.4.apk
(Get-FileHash served.apk -Algorithm SHA256).Hash
curl.exe -sS -I -L https://github.com/notdropkun/IRL/releases/download/v1.0.4/IRL-1.0.4.apk
```

Expect `isDraft: false`, `isLatest: true`, an asset size equal to the local APK, a downloaded copy whose SHA-256 equals the local one, and a final `200` whose `Content-Length` matches. The hash comparison is the proof that the file GitHub serves is the file that was built.

### 10. Bring the docs with it

Do this in the same release so the repo and the release never disagree:

- README download badge and its `href` point at the new asset URL.
- README release badge shows the new version.
- README Quick Start carries the asset link, the new SHA-256, and `adb install -r .\IRL-<version>.apk`.
- `docs/assets/banner.png` has the version chip baked into the image. It needs re-exporting with the new version and re-uploading. GitHub's web uploader silently drops a file named `banner.png`, so delete the old one, upload the new one under a temporary name, then rename it back.

### Never

- Publish without the certificate check.
- Reuse or lower `versionCode`, or reuse a published `versionName`.
- Overwrite or delete an asset on a published release. A bad release gets a new patch version.
- Publish the creator flavor, or a debug build.
- Put keystore values, passwords, or the `.p12` file anywhere in the repo.
