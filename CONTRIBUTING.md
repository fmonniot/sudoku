# Contributing

## Building and testing

```sh
./gradlew testDebugUnitTest      # app unit + Robolectric tests
./gradlew -p buildSrc test       # build-logic tests (versionCode derivation)
./gradlew :app:assembleRelease   # release APK in app/build/outputs/apk/release/
```

CI ([.github/workflows/android.yml](.github/workflows/android.yml)) runs all
three on every pull request and on pushes to `main`.

Dependabot PRs (Gradle and GitHub Actions, weekly) get auto-merge turned on by
[.github/workflows/dependabot-auto-merge.yml](.github/workflows/dependabot-auto-merge.yml),
so they squash-merge once the required **Build and test** check passes.

## Versioning

The version name comes from the nearest `v*` git tag (see
[scripts/version.sh](scripts/version.sh)): `v1.2.3` builds `1.2.3`, later
commits build `1.2.3-N-gHASH`, and with no tag at all it is `0.0.0-dev`. The
`SUDOKU_VERSION` environment variable overrides it.

The `versionCode` is derived from the version name
(`major * 1_000_000 + minor * 1_000 + patch`, see
[buildSrc/src/main/kotlin/VersionCode.kt](buildSrc/src/main/kotlin/VersionCode.kt)),
so every release installs over the previous one.

## Release signing

Without extra setup, the `release` build type signs with the debug key so the
project always configures and assembles. To sign with the production key:

1. **Generate a production keystore** (one time, outside the repo):

   ```sh
   keytool -genkeypair -v \
     -keystore ~/.android/sudoku-release.keystore \
     -alias sudoku-release \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

   Store both passwords in a password manager: losing them means you can no
   longer update the installed app under the same signing identity.

2. **Create `app/keystore.properties`** (copy
   `app/keystore.properties.example`) pointing at that keystore. It is
   `.gitignore`'d, as are `*.keystore` and `*.jks` files: never commit them.

3. **Let CI sign releases.**
   [.github/workflows/release-apk.yml](.github/workflows/release-apk.yml) runs
   when a GitHub release is published, builds the signed APK and attaches it
   to the release as `sudoku-vX.Y.Z.apk`, where Obtainium (or a similar tool)
   can pick it up. To backfill an older release, run the workflow by hand with
   that release's tag. The workflow reads four repository secrets
   (Settings › Secrets and variables › Actions):

   | Secret | Value |
   |---|---|
   | `ANDROID_KEYSTORE_BASE64` | `base64 -i ~/.android/sudoku-release.keystore` (one line) |
   | `ANDROID_KEYSTORE_PASSWORD` | the keystore password |
   | `ANDROID_KEY_ALIAS` | the key alias (e.g. `sudoku-release`) |
   | `ANDROID_KEY_PASSWORD` | the key password |

   If a secret is missing or the APK ends up debug-signed, the job fails
   instead of publishing an APK that can't update the installed app.

## Cutting a release

1. Create and publish a GitHub release with a new `vX.Y.Z` tag on `main`.
2. Wait for the **Release APK** workflow to attach `sudoku-vX.Y.Z.apk`.
