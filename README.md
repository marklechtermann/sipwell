# Sipwell

Track how much water you drink each day, with the help of Axel, an axolotl who lives in your phone and
dries out when you forget to drink.

![Sipwell: a dry morning, almost there, the goal reached, the night, and the drinks](docs/screens.webp)

- **The home screen is the tank.** Every drink falls in, splashes, and raises the water. Axel goes from
  dried out to crowned king, and he has an opinion about it: tap him. Tilt the phone and the water sloshes.
- **One tap for the usual.** The four shortcuts follow your habits of the last two weeks.
- **16 drinks** with fitting sizes (espresso 40 ml, can 330 ml, big bottle 1 l) or any amount in steps of 10 ml.
  Every drink counts in full, except alcohol: beer counts half and wine not at all.
- **Calories and sugar cubes** (3 g each) for every drink, every day and the last 30 days. They are rough averages;
  the values are in `Drink.kt`. The natural sugar in milk is not counted.
- **Your daily goal**, from 500 to 5000 ml. A new goal counts from today; earlier days keep theirs.
- **History** by week, with streak, average and the mix of drinks. Forgotten drinks can be added to earlier
  days, and every entry can be removed and brought back.
- **Reminders**, off by default. Axel only complains when you are behind for the time of day, and the
  notification has a button for 250 ml of water.
- Light and dark, German and English. No account, no network access, no tracking.

## Install

Every push to `main` produces a release. Download `sipwell-X.Y.Z.apk` from the
[latest release](../../releases/latest) on the phone, open it, and allow installing from that source.
Updates install over the old version because every release is signed with the same key.

Requires Android 8.0 (API 26) or newer.

## Build locally

Needs JDK 17 or newer and the Android SDK (`ANDROID_HOME` or `local.properties` with `sdk.dir=...`).

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

To try the app in an emulator on Linux or WSL2, run `scripts/emulator.sh`. It checks the system, installs missing
SDK packages, creates the virtual device `sipwell`, then builds, installs and launches the app.
`scripts/emulator.sh --check` only checks and changes nothing.

The tests need no device: `ScreenTest` drives the real activity with Robolectric and leaves pictures of all
screens in `app/build/screenshots`.

A debug build is signed with the local debug key, so it cannot be installed over a release build (and the
other way round) without uninstalling first.

## Versions and releases

- `version.txt` holds the floor version (for example `0.1.0`).
- `scripts/version.sh next` returns the higher of `version.txt` and the highest `vX.Y.Z` tag plus one patch.
  Raise `version.txt` to start a new minor or major line.
- `versionCode` is `major * 1,000,000 + minor * 1,000 + patch`, so it always grows.
- Nothing is committed back: the Git tags are the counter. **Do not delete the tags.**
- Only the newest release is kept. The workflow deletes the older ones once the new one is published.

| Workflow | Trigger | What it does |
| --- | --- | --- |
| `ci.yml` | Pull request, manual | Unit and screen tests, lint, debug build |
| `release.yml` | Push to `main`, manual | Version, tests, lint, signed release APK, tag and GitHub release, then deletes the older releases |
| `rerun.yml` | A failed CI or Release run | Starts the failed jobs again, at most twice |

The jobs run on `vars.LINUX_RUNNER` and fall back to `ubuntu-latest` when the variable is not set.

## Release signing

`release.yml` reads four repository secrets: `SIGNING_KEYSTORE_BASE64` (the PKCS12 keystore, base64
encoded), `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`. Locally, Gradle signs
the release build when `SIGNING_KEYSTORE_PATH` and the three other variables are set.

Keep a backup of the keystore outside GitHub: without it, no update can be installed over an existing
installation.

## Pictures and fonts

Axel, the drinks and the scenery were generated with `microsoft/mai-image-2.6` through the
`m-generate-image` skill of the home repository; the poses use the first picture of Axel as a reference.
The fonts are Bagel Fat One (reduced to Latin characters) and Nunito, both under the SIL Open Font License
(see `licenses/`).
