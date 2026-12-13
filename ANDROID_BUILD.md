# نُور الأَبَد — نُور الأَبَد | Android build guide

## Current project architecture

This repository is a native Android application built with Kotlin, Jetpack Compose, Room, DataStore and Gradle. Do not wrap it in Capacitor.

## Requirements

- JDK 21 (required by Robolectric when running Android SDK 36 unit tests)
- Android SDK Platform 36 (the Android Gradle Plugin is configured for API 36.1)
- Android SDK Build Tools installed by Android Studio or the CI runner
- Internet access for the first Gradle dependency download

## Build a debug APK locally

From the repository root:

```bash
chmod +x ./gradlew
./gradlew --no-daemon clean testDebugUnitTest assembleDebug
```

APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

The debug APK is signed with Android's standard debug key and is for testing only. It is not the release APK for distribution.

## Release signing

Never commit a keystore or passwords. Create a dedicated upload key and keep at least one encrypted offline backup.

Example (run locally in a secure terminal; choose your own strong passwords):

```bash
keytool -genkeypair -v \
  -keystore noor-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

Keep the keystore outside the repository. Set these environment variables in the secure build environment:

- `KEYSTORE_PATH`: absolute path to the keystore file
- `STORE_PASSWORD`: keystore password
- `KEY_PASSWORD`: alias password

Then run:

```bash
./gradlew --no-daemon clean assembleRelease
```

The current Gradle release signing configuration uses alias `upload`. Do not lose the key: future APK updates must be signed with the same key.

### Protected GitHub Actions release build

The workflow `.github/workflows/android-release.yml` is manual-only. It never uses a debug key as a release key and fails closed when signing secrets are missing.

1. Keep the original upload keystore if this package has ever been distributed. Do not generate a replacement key for an app that must update installations signed by the original key.
2. Encode the keystore file as one Base64 line. On Linux: `base64 -w 0 noor-upload-key.jks`. On macOS: `base64 < noor-upload-key.jks | tr -d '\n'`.
3. In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:
   - `NOOR_KEYSTORE_BASE64`: the one-line Base64 keystore content
   - `NOOR_STORE_PASSWORD`: the keystore password
   - `NOOR_KEY_PASSWORD`: the password for alias `upload`
4. After merging this PR into the default `main` branch, open **Actions → Android Release → Run workflow**. The workflow runs unit tests, builds `assembleRelease`, verifies the APK signature with `apksigner`, and uploads `noor-al-abad-release-apk`.

Never paste a keystore or its passwords into issues, pull requests, source files or chat. Keep an encrypted offline backup of the exact keystore used for the first public release.

## GitHub Actions

The workflow at `.github/workflows/android-ci.yml` runs unit tests and builds a debug APK on pushes, pull requests, or manual dispatch. Download the artifact named `noor-al-abad-debug-apk` from the completed workflow run. It also builds a release-variant smoke APK using a randomly generated, one-run CI-only signing key and verifies its signature. That temporary release APK/key is not uploaded or used for distribution; only the debug APK artifact is published by this workflow.

A successful debug build does not mean that release signing, Play policy compliance, runtime behavior, or the religious content audit has passed.

## Android permissions already declared

- Internet and network state
- Approximate location
- Notifications
- Boot completed
- Overlay permission
- Foreground service / special-use foreground service

The app requests approximate location at runtime. The overlay feature requires the user to grant the special overlay permission in Android Settings. Notification permission is requested by the reminders UI on Android 13+.

## Bundled Quran dataset

- `app/src/main/assets/quran-uthmani.txt`: Tanzil Quran Text (Uthmani, Version 1.1), preserved verbatim.
- `app/src/main/assets/quran-metadata.xml`: Tanzil surah metadata, including Arabic names, verse counts and revelation types.
- `app/src/main/assets/TANZIL_NOTICE.txt`: required source and license attribution.
- `QuranTextRepository` loads the assets off the main thread and rejects incomplete or out-of-order data unless the 114-surah / 6,236-ayah checks pass.
- The asset text itself must not be modified, normalized, stripped of diacritics or rewritten. The in-app Quran source link points to https://tanzil.net.
- Basmala presentation follows the surah convention: Al-Fatiha includes it as ayah 1, other surahs show the separate opening Basmala except At-Tawbah (surah 9).

## Tafsir source and redistribution terms

- Edition: Arabic At-Tafsir Al-Muyassar, key `arabic_moyassar`, verified version `V1.0.1` dated `09/11/2026`.
- Publisher: King Fahd Complex for the Printing of the Holy Quran in Madinah.
- Digital source/API: QuranEnc.com. API pattern: `https://quranenc.com/api/v1/translation/sura/arabic_moyassar/{surah_number}`.
- The source permits download and republication subject to its published conditions: do not modify/add/delete content; clearly attribute publisher and QuranEnc.com; show the version; preserve edition metadata; report observations; update to newer editions; and do not place inappropriate ads with the tafsir.
- `app/src/main/assets/QURANENC_NOTICE.txt` preserves the source notice and the conditions used by this integration.

## Current known product limitations

- The full Tanzil Uthmani Quran text is now bundled locally: 114 surahs and 6,236 ayahs. The original text asset is retained verbatim with its attribution notice; do not normalize or edit its Arabic text.
- Tafsir al-Muyassar is fetched per surah from the official QuranEnc API under the publisher's published redistribution conditions. The verified source edition is V1.0.1 (09/11/2026), published by the King Fahd Complex. Full surah responses are checked for verse count and order before being cached in Room; downloaded surahs remain available offline. Source text and footnotes are stored without paraphrasing.
- Quran recitation uses EveryAyah MP3 URLs. The reader can optionally download one surah for the selected reciter into app-private storage, resume incomplete downloads, cancel or delete the cached surah, and play validated local MP3 files without a network connection. Each ayah is saved only after its MP3 signature passes validation; individual files are capped at 32 MiB, each surah cache at 512 MiB, and a minimum 128 MiB of free storage is required before a new ayah is downloaded. Completed ayah files remain available after an interrupted download. The audio cache is excluded from Android cloud backup and device transfer. When neither a valid cached file nor a usable network stream is available, the player reports an error rather than simulating playback progress.
- Prayer times are calculated locally; they are not fetched from a prayer-times API.
- Qibla uses a local bearing calculation and device compass sensors; compass calibration and device sensor behavior must be tested on physical devices.
- Reminder scheduling uses `setAndAllowWhileIdle`, which is inexact. Exact-time reminders require a separate design, permission/policy review and fallback behavior.
- No backend or account synchronization is configured in this repository.

## Before public release

1. Perform a final visual comparison of the bundled Quran against an authoritative printed Mushaf, including Basmala placement, verse boundaries and Uthmani script rendering on physical devices.
2. Validate all adhkar, hadith references and grades with trusted references; keep every source attribution visible.
3. Add optional offline download/retention management for EveryAyah recitations and test background audio lifecycle.
4. Verify location permission handling, timezone/DST behavior, high-latitude prayer calculation behavior and compass calibration.
5. Test reminder delivery under Doze, reboot, permission denial and battery restrictions.
6. Run unit, instrumentation and physical-device tests on multiple Android versions and screen sizes.
7. Configure a protected release signing secret, verify the APK signature and test update installation with the same signing key.
