# Contributing

Thanks for your interest in DSH Mobile!

Questions, or stuck on something? Ask on the [Discord](https://discord.gg/KNQSuDfhYv). Bugs and feature requests belong in [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues).

## Setup

- Android Studio (Koala or newer) with JDK 17+ and Android SDK 36 (`compileSdk = 36`, `targetSdk = 36`).
- `./gradlew :app:assembleGithubDebug` builds the debug APK of the GitHub distribution, the one with
  everything. `./gradlew :app:assemblePlayDebug` builds the Google Play distribution (see below).
  Debug builds append `.debug` and label **DSH Mobile Debug** so they install alongside releases.
  Unit tests: `:core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest`;
  lint: `:app:lintGithubDebug :app:lintPlayDebug`. Debug APKs land in
  `app/build/outputs/apk/<github|play>/debug/`.
- On macOS (Xcode 16+, JDK 17, `brew install xcodegen`): run `iosApp/generate.sh` and open
  `iosApp/DSHMobile.xcodeproj`, or pass `-Pdsh.iosOnly=true` to Gradle when no Android SDK is
  installed. See [docs/IOS.md](docs/IOS.md).

## Two distributions

`:app` has a `distribution` product flavor dimension with two flavors and separate `applicationId`s
so both can be installed side by side with independent storage:

- `github` (`com.labteto.dshmobile`): what GitHub Releases ship. Everything, including the in-app
  updater and the built-in harness runtime (proot and a downloaded Debian and Node bundle), plus a
  link to GitHub Sponsors.
- `play` (`com.zyphite.dshmobile`): the Google Play build. Google Play's Device and Network Abuse
  policy does not let an app update itself except through Google Play, or download executable code
  from anywhere else, so this flavor has neither the updater nor the built-in harness. It connects
  to a harness on a computer (LAN or relay) or to one run through Termux, and adds an optional Play
  Billing tip jar (`app/src/play/java/.../distribution/tips/`).

Each flavor ships its own adaptive launcher icon (`app/src/play/res/` for Play). The code of both
GitHub-only features lives in `app/src/github` (with its manifest entries, `jniLibs`, tests in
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
3. Wi-Fi LAN mode: run `dsh web --host <lan-ip>` (harness `0.2.1-alpha.2+`), or apply
   `harness/cordis.patch.lan.yml` on older hosts as described in `harness/README.md`.
4. Real-host conformance tests (CI runs both `0.2.2-rc.5` and `0.3.0-rc.4` on OkHttp and Ktor):

   ```sh
   DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
   DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
   ```

Debug helpers: `RuntimeDebugActivity` and `UpdateFeedOverride` live in `app/src/githubDebug` for
driving the built-in runtime and testing updates over adb; iOS debug builds support `-Dsh*` launch
arguments (documented in [docs/IOS.md](docs/IOS.md#the-ios-app)).

## Repository layout

- `core/` — Kotlin Multiplatform: wire protocol (DTOs, RPC/stream clients, Ktor/OkHttp/Darwin
  transports, reconnect loop), session event folding, settings/account/market/ui-sync/rates/browser
  logic, and notification classifier. iOS targets are compiled on macOS CI (`ios-compile` and
  `ios-app`).
- `sharedUi/` — Compose Multiplatform UI shared by Android and iOS: theme (incl. festive composer
  themes), components, `DsIcons`, Connect/Pair, session list, chat, composer, requests, adaptive
  shell, `ModelsController`, runtime state/presentation, and `SessionStore`.
- `iosApp/` — SwiftUI host shell, XcodeGen `project.yml`, 11-locale `InfoPlist.strings`, and build/
  simulator scripts.
- `app/` — Android app: `src/main` (shared Android screens, connection, notifications, browser,
  add-ons, dictation, translation, FX rates), `src/github` (built-in runtime + updater), `src/play`
  (Play stand-ins + tip jar + icon), `src/githubDebug`, `src/debug`, and `src/testGithub`.
- `mock-harness/` — Ktor mock of the harness `/api` server, demo harness, and CI fixtures.
- `conformance/` — JVM conformance tests against real harness checkouts.
- `tools/` — `capture/` (record live traffic), `icons/` (`node tools/icons/generate.mjs [--check]`),
  `shared-strings/` (`node tools/shared-strings/sync.mjs [--check|--prune]`), `brand/`
  (`svg-to-vector.mjs`), and `play/` (`check-play-apk.sh`).

## Conventions

- Kotlin official code style; one file per screen/component where sensible.
- The wire layer parses leniently (unknown keys/events/tool cards must fall
  back, never crash).
- UI strings live in `values*/strings.xml` only — never hardcode. Screens in `:sharedUi` (Connect,
  Pair, session list, chat transcript, composer, top bar, requests, adaptive shell) read from
  `sharedUi/src/commonMain/composeResources/values*/strings.xml` in the same 11 languages; see
  `docs/IOS.md` ("Strings") and `node tools/shared-strings/sync.mjs`.
- Guard tests keep boundaries intact: `NoKtorOnTheAppPathTest`,
  `SharedUiHasNoKtorOnTheAndroidPathTest`, `SharedResourcesTest`, `DsIconsMatchMaterialTest`,
  `WindowRulesTest`, and `ProotBinariesTest`.
- Pull requests need CI green (unit tests + lint + assemble + Play APK policy check + iOS compile
  and simulator checks + conformance suites).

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

Tag `v*` triggers:
- `.github/workflows/release.yml` — runs unit tests and lint for both flavors, builds and verifies
  the `github` release APK (staged as `app-release.apk` with `SHA256SUMS.txt`), and publishes a
  draft GitHub Release.
- `.github/workflows/play.yml` — builds the `play` Android App Bundle, checks it carries no `proot`
  or `zstd` libraries, and uploads it to Google Play (skips pre-release tags with `-`). See
  [docs/PLAY-RELEASE.md](docs/PLAY-RELEASE.md).

Unsigned iOS `.ipa` artifacts are currently produced by the `ios-ipa` job in
`.github/workflows/ci.yml` rather than `release.yml`.
