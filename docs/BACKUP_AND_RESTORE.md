# Backing up IRL

## What to keep

Keep a copy of the whole project folder somewhere outside the machine that builds it, such as an external drive or cloud storage. It holds the Android source, resources, tests, the Gradle wrapper, the documentation and the release notes.

Gradle caches and build output do not need to be kept; `app/build/`, `.gradle/` and `.kotlin/` are regenerated on the next build.

The one thing that is not in the repository is the release signing key. Keep the keystore and its passwords in a separate secure place. Losing the key means no future build can update an existing installation in place, and committing it would hand out the ability to sign as the app.

## Restoring on another machine

1. Install Git, Android Studio, Android SDK Platform 37, Build Tools 36 and JDK 17 or newer.
2. Clone or extract the project into a folder you can write to.
3. Open the folder in Android Studio and let Gradle sync, or build from the command line as [Building IRL](BUILDING.md) describes.
4. For a release build, put the keystore back and set the `irlRelease*` Gradle properties or the matching `IRL_RELEASE_*` environment variables.

## Making an archive

From the project root:

    tar -czf "IRL-backup-$(date +%Y-%m-%d).tar.gz" --exclude=.git --exclude=build --exclude=.gradle .

On Windows the same folder can be zipped from Explorer. Keep the archive off the machine you are about to format, and open it once on the other side to confirm it restored.
