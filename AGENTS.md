# AGENTS.md

Sipwell is a small Android app (Kotlin, Jetpack Compose, single module `app`) that tracks drinks. See README.md
for features, build, versions and signing.

- Documents, code comments and commit messages are in English. The UI has English (default) and German strings
  (`res/values`, `res/values-de`); every new string needs both, or lint fails. Axel is funny in both languages:
  write his lines anew instead of translating them.
- Logic that needs no Android classes lives in `logic/` and in `ui/WaterSim.kt`, with JVM tests in `app/src/test`.
- `Drink.id` is stored in the database. Never rename or reuse one. Merged drinks go into `Drink.MERGED`.
- State that changes every frame (`frame`, `level` in `Tank.kt`) is read only in draw and layer blocks, never in
  composition. Otherwise the whole screen recomposes 60 times a second.
- Colours come from `Palette` in `Theme.kt`, for day and night.
- After a UI change, run `ScreenTest` and look at the pictures in `app/build/screenshots`.
- Check before a push: `./gradlew testDebugUnitTest lintDebug assembleDebug`.
- Finished work always goes to `main`, without asking Mark: open a pull request, merge it as soon as its checks are
  green, then check that the release workflow published the new APK. Mark decided this for this repository; it
  covers normal merges only, not force pushes or skipping failed checks.
- `runs-on` reads `vars.LINUX_RUNNER` with an `ubuntu-latest` fallback; the self-hosted runner has no sudo.
- The Git tags are the version counter: the release workflow deletes old releases, but never their tags.
- Never commit keystores or passwords. Signing material comes from repository secrets.
