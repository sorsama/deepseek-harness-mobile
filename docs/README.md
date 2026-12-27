# Documentation

Everything in this repository for **users** and **developers** of DSH Mobile.

## For users

- **[User guide](USER-GUIDE.md)** — day-to-day guide to sessions, chat controls, models and API keys,
  DeepSeek sign-in, Harness settings, plugins and desktop UI add-ons, Workspace (Files, Preview,
  Terminal, Browser), dictation, appearance and festive themes, app updates, and Google Play vs
  GitHub builds.
- **[Built-in harness on Android (`harness/ON-DEVICE.md`)](../harness/ON-DEVICE.md)** — set up the
  no-computer, no-Termux harness (GitHub APK only), manage commands and projects, update or roll
  back, keep it running, and troubleshoot by exact error message.
- **[Local network & HTTPS setup (`harness/README.md`)](../harness/README.md)** — expose `dsh web`
  on your Wi-Fi or behind native HTTPS or a reverse proxy, plus older-host LAN patch instructions.
- **[Termux setup (`harness/TERMUX.md`)](../harness/TERMUX.md)** — run the harness in Termux instead
  of the built-in runtime (supported by both GitHub and Google Play builds).
- **[Adaptive layout & desktop input (`ADAPTIVE.md`)](ADAPTIVE.md)** — tablets, foldables, flip
  phones, ChromeOS/desktop windows, pinned resizable sidebar, keyboard shortcuts, mouse, and drag
  and drop.
- **[iPhone & iPad beta (`IOS.md#installing-on-an-iphone`)](IOS.md#installing-on-an-iphone)** —
  what works on iOS today and how to sideload the unsigned `.ipa`.
- **[Security & privacy (`SECURITY.md`)](SECURITY.md)** — trust models for every mode, commands on
  a phone, API keys, dictation, the Browser tab, desktop UI add-ons, exchange rates, updates, and
  what the app stores and connects to.
- **[Compatibility (`COMPATIBILITY.md`)](COMPATIBILITY.md)** — which app version goes with which
  DeepSeek Harness, built-in runtime, `dsh-relay`, and `dsh-ui-sync` release.

## For developers & maintainers

- **[Contributing (`CONTRIBUTING.md`)](../CONTRIBUTING.md)** — setup, flavor split (`github` vs
  `play`), repository layout, coding conventions, edge-to-edge window rules, test/guard commands,
  tools, and release steps.
- **[Architecture (`ARCHITECTURE.md`)](ARCHITECTURE.md)** — five-module Gradle layout (`:app`,
  `:core`, `:sharedUi`, `:mock-harness`, `:conformance`) plus `iosApp/`, data flow, theme system,
  built-in runtime, projects/DocumentsProvider, guard tests, and CI tooling.
- **[Protocol notes (`PROTOCOL.md`)](PROTOCOL.md)** — wire envelopes, auth, RPC and stream
  reference, Harness 0.2.x and 0.3.x changes, `pluginMarket/*`, `dsh-ui-sync` WebView bridge v1,
  `relay` contract, and session event format history.
- **[iOS port (`IOS.md`)](IOS.md)** — KMP/Compose Multiplatform architecture, Ktor vs OkHttp
  transport parity, `DarwinMuxSocket`, SPKI pinning, shared UI ports, strings sync, simulator CI,
  and debug launch arguments.
- **[Adaptive layout internals (`ADAPTIVE.md`)](ADAPTIVE.md)** — `planShell`, hinge handling,
  `resolveListWidth`, desktop input routing, and emulator verification commands.
- **[Google Play release guide (`PLAY-RELEASE.md`)](PLAY-RELEASE.md)** — owner setup, upload key,
  Play Console declarations, tip jar products, and CI workflow (`.github/workflows/play.yml`).
- **[Traffic capture tool (`tools/capture/README.md`)](../tools/capture/README.md)** — recording
  live harness traffic for inspection and fixtures.
- **[Vendored proot provenance (`app/third_party/proot/README.md`)](../app/third_party/proot/README.md)** —
  exact release, source commit, and SHA-256 verification for the GitHub flavor's bundled `proot`.
- **[Product principles (`PRODUCT.md`)](../PRODUCT.md)** — target users, Ink personality, and
  design principles.
- **[Security policy (`SECURITY.md`)](../SECURITY.md)** — private vulnerability reporting channels.

## Historical validation reports

Point-in-time test and release verification records kept for reference:

- [0.16.0 validation](VALIDATION-0.16.0.md)
- [0.13.0 validation](VALIDATION-0.13.0.md)
- [0.11.0 validation](VALIDATION-0.11.0.md)
- [Termux device validation](TERMUX-DEVICE-VALIDATION.md)
