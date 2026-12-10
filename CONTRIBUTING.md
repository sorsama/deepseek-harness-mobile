# Contributing

Thanks for your interest in DSH Mobile!

Questions, or stuck on something? Ask on the [Discord](https://discord.gg/KNQSuDfhYv). Bugs and feature requests belong in [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues).

## Setup

- Android Studio (Koala or newer) with JDK 17+ and Android SDK 35.
- `./gradlew :app:assembleGithubDebug` builds the debug APK of the GitHub distribution, the one with
  everything. `./gradlew :app:assemblePlayDebug` builds the Google Play distribution (see below).
  Unit tests: `:app:testGithubDebugUnitTest` and `:app:testPlayDebugUnitTest`; lint:
  `:app:lintGithubDebug` and `:app:lintPlayDebug`. Debug APKs land in
  `app/build/outputs/apk/<github|play>/debug/`.

## Two distributions

`:app` has a `distribution` product flavor dimension with two flavors, same `applicationId`:

- `github`: what GitHub Releases ship. Everything, including the in-app updater and the built-in
  harness runtime (proot and a downloaded Debian and Node bundle).
- `play`: the Google Play build. Google Play's Device and Network Abuse policy does not let an app
  update itself except through Google Play, or download executable code from anywhere else, so this
  flavor has neither the updater nor the built-in harness. It connects to a harness on a computer
  (LAN or relay) or to one run through Termux.

The code of both features lives in `app/src/github` (with its manifest entries, `jniLibs`, tests in
`app/src/testGithub`, debug-only helpers in `app/src/githubDebug`) and is not compiled into `play`.
`main` reaches it only through the files of the `distribution` package, which exist twice with the
same names and signatures: the real one in `src/github`, a stand-in in `src/play`. A new place where
the app touches the updater or the built-in harness goes through a seam there, not an `if`.
`tools/play/check-play-apk.sh` (run by CI) fails when a Play APK carries either feature.
`.github/workflows/play.yml` builds the Play bundle on `v*` tags and uploads it to Google Play, and
[docs/PLAY-RELEASE.md](docs/PLAY-RELEASE.md) is the owner's setup and release guide for it.

## Development against a real harness

1. Run the DeepSeek Harness: `dsh web` on your computer (default port 3080).
2. Device/emulator via USB: `adb reverse tcp:3080 tcp:3080`, then pick
   **This phone** in the app (it probes `127.0.0.1:3080`). Or run the harness
   in Termux on the device itself — see `harness/TERMUX.md`.
3. Wi-Fi LAN mode: apply `harness/cordis.patch.lan.yml` as described in
   `harness/README.md`.

## Repository layout

- `core/` - Kotlin Multiplatform: the wire protocol (DTOs, RPC client, WebSocket
  downlinks, reconnect loop), session event folding and notification classifier build
  from `commonMain` for Android and iOS; the OkHttp transport and commonmark renderer
  stay in `jvmMain`. iOS targets are compiled on CI, not on a Windows desktop.
- `app/` — Android UI: Compose screens, connection/discovery, foreground
  service, notifications, i18n.
- `mock-harness/` — Ktor mock of the harness `/api` server for tests.
- `tools/capture/` — Node script that records real harness traffic into JSON
  fixtures for conformance tests.

## Conventions

- Kotlin official code style; one file per screen/component where sensible.
- The wire layer parses leniently (unknown keys/events/tool cards must fall
  back, never crash).
- UI strings live in `values*/strings.xml` only — never hardcode. A screen that has moved to `:sharedUi` (the
  Connect screen so far) reads its strings from `sharedUi/src/commonMain/composeResources/values*/strings.xml`
  instead, in the same 11 languages; `docs/IOS.md` ("Strings") has the rule and `tools/shared-strings/sync.mjs`.
- Pull requests need CI green (unit tests + lint + assemble).

## Windows and system bars

The app draws edge to edge, so every window has to pad for the status bar, the gesture or
navigation bar and the keyboard itself. Two windows got this wrong in 0.19.0 (the Automations
footer and the Terminal key row sat under the gesture bar on a real phone), because a plain Compose
`Dialog` is laid out *inside* the system bars on Android 15 and newer while its content is measured
at the full display height.

- A full-screen page or a viewer: **`DsFullScreenDialog`** (`ui/components/DsFullScreen.kt`).
- A centred confirmation, a rename, a small form: **`DsDialog`**.
- A picker or a list of choices from the bottom: **`DsBottomSheet`**.
- Never call `Dialog(`, `DialogProperties(`, `AlertDialog(`, `Popup(` or `ModalBottomSheet(`
  directly, and never write `decorFitsSystemWindows` anywhere else. `WindowRulesTest` scans
  `app/src/main/java` and fails the build with the file, the line and the component to use.
- Anything pinned to the bottom of a screen (a footer, a key row, a composer) must sit inside the
  insets, not under them. Check it on the emulator with **both** gesture navigation
  (`adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural`) and three-button
  navigation (`...navbar.threebutton`), on an API 35 or newer image. Unit tests and lint cannot see
  this kind of bug.

## Release

Tag `v*` → the Release workflow builds and publishes a signed APK (when
signing secrets are configured) or an unsigned APK.
