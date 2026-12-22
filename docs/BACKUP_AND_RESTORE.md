# IRL backup and restore

## What to save before formatting

Keep a copy of the complete IRL project folder somewhere outside this computer, such as an external drive or cloud storage. The project contains the Android source, images, documentation, custom .agents skills, release APK, and verification evidence.

The IRL-backup-YYYY-MM-DD archive contains the project files and this restore guide. It omits generated Gradle caches and build outputs because Android can recreate them. Keep any signing key and its password backup separately in a secure location. They are not part of this archive.

This computer showed only its C: drive when the backup was prepared. An archive saved here will be erased if you format this drive. Copy the archive to an external drive or cloud storage and confirm it opens there before formatting.

## Restore IRL on the new computer

1. Install Git, Android Studio, Android SDK Platform 37, Build Tools 36, and a JDK 17 or newer.
2. Extract the archive to a folder you can write to.
3. Open the extracted IRL folder in Android Studio and let Gradle sync.
4. The custom IRL engineering skill is under .agents/skills/irl-android-engineer. Other bundled project skills are alongside it.
5. Build or install the Creator edition with .\\gradlew.bat :app:assembleCreatorDebug, or the Consumer edition with .\\gradlew.bat :app:assembleConsumerDebug.

The first Gradle build downloads dependencies. The release signing key is stored separately from this project backup. The public v1 APK is kept under `releases/v1` and the current APKs under `releases/` (git-ignored so they can be uploaded directly to GitHub Releases).

## Restore Codex context

Install Codex on the new computer and sign in to the same ChatGPT account and workspace. Saved Codex chats remain with the account unless deleted, subject to workspace retention settings. Open the restored IRL folder as the project. Codex can read the project skills from .agents/skills and the current handoff from docs/RECOVERY_NOTES.md.

Codex app settings, sign-in credentials, and local machine state are not included in this project archive. Sign in again on the new computer. Do not copy authentication files such as auth.json.

## Make another archive

From PowerShell in the IRL folder, run:

    .\\tools\\backup\\backup-irl.ps1 -Destination E:\\IRL-Backups

Replace E:\\IRL-Backups with a folder on your external drive. The script creates a dated ZIP archive there and prints its SHA-256 checksum.
