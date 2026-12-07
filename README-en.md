# Salawat (com.salawat.reminder) v1.17, versionCode 27

Standard Gradle project: Gradle 8.7 wrapper, AGP 8.5.2, compileSdk 34, targetSdk 34, minSdk 26, root project "Salawat".

## Build
    ./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk (debug key)
    ./gradlew assembleRelease    # needs a signing key, see below

## Release signing (nothing secret is stored in this repo)
Set env vars or gradle.properties entries:
SALAWAT_KEYSTORE (path), SALAWAT_KEYSTORE_PASSWORD, SALAWAT_KEY_ALIAS (default: salawat), SALAWAT_KEY_PASSWORD (default: same as keystore password).
Without them assembleRelease gives an unsigned APK.

## GitHub Actions
Same as your current main.yml (gradle-version 8.7, `gradle assembleDebug`); `./gradlew assembleDebug` also works.

## Notes
- The four sound files in app/src/main/res/raw must stay as they are.
- `legacy/` holds the old build.sh pipeline and the web source (source-web).
