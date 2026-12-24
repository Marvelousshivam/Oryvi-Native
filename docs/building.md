# Building Oryvi

## What you need

- JDK 17 or 21
- The Android SDK with API 36. Android Studio brings both
- The internet for the first build, to fetch libraries

The app runs on Android 8 (API 26) and later.

## The usual commands

| To do this | Run |
|---|---|
| Test the engine, backups and translations | `./gradlew :core:test` |
| Build the test app | `./gradlew :app:assembleDebug` |
| Install it on a connected phone | `./gradlew :app:installDebug` |
| Walk through every screen on a connected phone | `./gradlew :app:connectedUitestAndroidTest` |
| Build the release version, unsigned | `./gradlew :app:assembleRelease` |

On Windows, write `gradlew.bat` instead of `./gradlew`.

## Three copies of the app

They can sit side by side on one phone and never share a record.

| Copy | Name on the phone's system | For |
|---|---|---|
| Release | `space.oryvi.app` | Real use. Smaller, optimised, and it blocks screenshots |
| Debug | `space.oryvi.app.debug` | Trying changes |
| Uitest | `space.oryvi.app.uitest` | Automatic phone tests, so they can't touch what you logged |

Debug and uitest are signed with `app/debug.jks`. **That key is public on purpose.** Never sign a release with it.

## Windows helpers

Double-click these in [`tools/`](../tools/):

1. **`Build Oryvi.bat`** builds whenever the code changes. Leave its window open.
2. **`Make Beta.bat`** makes the signed app.
3. **`Test Beta.bat`** tries that app on your phone.

## Making a release

1. Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`. Android refuses an update whose `versionCode` isn't higher.
2. Write what changed in `CHANGELOG.md`, and set the same version in `CITATION.cff`.
3. Run `tools/Make Beta.bat`. The first time, it makes your signing key in `Oryvi signing key` in your user folder.
4. Run `tools/Test Beta.bat`, then the checks by hand in [publishing.md](publishing.md).

> [!WARNING]
> **Keep the signing key and its password safe, in two places.** Android only accepts an update signed with the same key. If you lose it, nobody can update without losing their record.

The script stops if a test fails, if the signature is wrong, or if the finished app can reach the internet. The result is in `release/`, with a SHA-256 file so others can check their download.

## If it doesn't build

| Problem | Try |
|---|---|
| "SDK location not found" | Open the project once in Android Studio, or write `sdk.dir=…` in `local.properties` |
| Wrong Java version | Set `JAVA_HOME` to JDK 17 or 21 |
| A phone test never ends | A phone on Wi-Fi debugging dropped off. Use a cable |
| Everything rebuilds each time | Something is changing the files' dates, such as a sync tool |
