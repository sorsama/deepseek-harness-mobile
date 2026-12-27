# Architecture

DSH Mobile is a **five-module** Gradle project (`:app`, `:core`, `:sharedUi`, `:mock-harness`,
`:conformance`) plus the `iosApp/` SwiftUI host shell (Kotlin 2.3.21, Compose Multiplatform 1.11.1,
Hilt 2.57.2, AGP 8.7.3, `compileSdk = 36` / `targetSdk = 36`).

```
core/           Kotlin Multiplatform — shared logic in commonMain (Android + iOS),
                  no Android imports; OkHttp/commonmark/java.time stay in jvmMain,
                  and the Darwin client/mux/pinning/URL/multipart live in iosMain.
  wire/         the DeepSeek Harness web-client protocol:
                  envelopes (client-request / server-response), lenient WireJson codec,
                  RpcTransport (OkHttp in jvmMain; Ktor in commonMain for iOS/tests),
                  PlainHttp, WireUrl, RpcMultipart, TerminalInputLedger,
                  WsChannel (OkHttp) / KtorMuxSocket / DarwinMuxSocket,
                  RemoteStreamMux (bidirectional /api/remote.mux streams),
                  DshApiClient, Harness021Api, MarketApi, ReasoningTranslation,
                  ConnectionLoop (readiness handshake + exponential backoff),
                  HarnessSession, RelayPairing, HarnessLaunchLine, TransportFailure
  wire/dto/     kotlinx.serialization ports of the harness schemas (sessions,
                  history/follow, control, host, workspace, skills, goals, settings,
                  web providers, credentials, llm, account, subagents, presets,
                  permissions, plugins, stream protocol, commands, file uploads, usage)
  session/      EventFold (raw events → ConversationSnapshot), AssistantLiveState,
                  AssistantStream, ChunkRows, Continuation, LineDiff, RewindCuts,
                  PreviewPaths, WorkingDirectory, ToolAbort, ToolResultText,
                  TrajectoryTiming, TrajectoryDetail, PhotoBatchAdmission
  account/      AccountController, AccountFailure, AccountState, SignInRoute
  browser/      BrowserAddress, BrowserReach, MentionedAddresses
  market/       pluginMarket parsing, validation, query, loader & caps
  permission/   ApprovalPrompt, SandboxRefusal
  preset/       PresetComposition
  rates/        BalanceCurrency, BalanceEstimate, ExchangeRates, RateTable
  settings/     HarnessSettingsController, SettingsPages, SettingsSchema, SettingsFields,
                  SettingsDrafts, SettingsNumbers, SettingsFailure
  team/         AgentTeam projection reader (0.2.1-rc.2 & 0.2.2-rc.2+)
  uisync/       dsh-ui-sync protocol v1, discovery, hit regions, item store, settings, state
  usage/        SessionUsage, UsageRepository, UsageStatus, ModelSetupProblem
  markdown/     Markdown, HtmlSanitizer, InlineHtml, SyntaxHighlight, ContentDirection
                  (commonmark MarkdownPage stays in jvmMain)
  notify/       CompletionClassifier (turn/goal/approval/question/idle with dedup keys)

sharedUi/       Compose Multiplatform UI library shared by Android and iOS (builds the
                  static `DshShared` framework for iOS; Ktor stays strictly in iosMain;
                  `-Pdsh.iosOnly=true` skips `:app` on Macs without an Android SDK).
  commonMain/   Ink/Paper theme + SeasonalComposerEffects, shared components & DsIcons,
                  Connect & Pair screens/controllers, SessionDrawer & list models,
                  ChatContent / ChatTranscript / Composer / ChatTopBar / ChatRequests,
                  AdaptiveShell & ShellPlan & ResizableListWidth, ModelsController &
                  provider directory/profile helpers, RuntimePresentation & state types,
                  SessionStore (over StorePlatform, HarnessConnection, LastSessionStore),
                  675 strings in 11 locales under composeResources/
  androidMain/  Android fonts, back handler, locale counts, window/input helpers
  iosMain/      iOS entry point (DshApp, MainViewController), IosConnectionLink,
                  IosConnectStore (NSUserDefaults), IosKeychain, IosPairPorts,
                  IosQrScanner (AVFoundation), IosHaptics, IosMainPage, IosChatPane

iosApp/         SwiftUI shell around `DshShared`, XcodeGen `project.yml`, 11-locale
                  InfoPlist.strings, scripts (`generate.sh`, `version.sh`,
                  `build-unsigned-ipa.sh`, `simulator-check.sh`)

app/            Android app with two `distribution` flavors:
                  - `github` (`com.labteto.dshmobile`): full app with built-in harness
                    runtime and in-app updater (code in `app/src/github/`, debug helpers
                    in `app/src/githubDebug/`, tests in `app/src/testGithub/`)
                  - `play` (`com.zyphite.dshmobile`): Google Play build without the
                    updater or built-in harness, plus optional Play Billing tip jar
                    (`app/src/play/.../distribution/tips/`)
                  Debug builds add `.debug` and label **DSH Mobile Debug** (`app/src/debug`).
                  `main` talks to flavor code only through `distribution/` seams.
  connection/   HostsStore (DataStore), DiscoveryEngine (`probeHarness`),
                  ConnectionManager (implements HarnessConnection),
                  ConnectionService (`specialUse` foreground service), KeepAliveWorker
  di/           Hilt modules
  models/       Android wiring for shared ModelsController
  notify/       NotificationObserver (classifier → channels, dedup, deep links)
  rates/        ExchangeRateRepository (noBackupFilesDir/exchange-rates.json)
  termux/       TermuxBridge, TermuxScripts, TermuxHarnessController
  translation/  ReasoningTranslationEngine, TranslationCache, AlreadyInTarget
  ui/adaptive/  CaptionBar, FormPane, WindowFold (Jetpack WindowManager)
  ui/addons/    UiAddonsLayer, UiAddonsWebView, discovery/policy/recovery/hidden chats
  ui/input/     AppShortcuts, hardware keyboard routing, drop/paste helpers
  ui/media/     AttachmentImages (LruCache + BitmapFactory)
  ui/voice/     DictationController, AndroidSpeechEngine, language & text helpers
  ui/web/       WebDownloads, WebDownloadNames (safe Save-as for WebViews)
  ui/screens/   connect, pair, main (drawer, chat, commands, preview, browser),
                  settings, harnesssettings (incl. Account), models, addons
  (github only) runtime/ (installer, supervisor, engine, service, updates, workspace/
                  WorkspaceTree + WorkspacesProvider + GuestCommandRunner +
                  ProjectOperations), ui/screens/runtime/, update/, ui/update/

mock-harness/   Ktor implementation of the /api protocol, demo harness & CI fixtures
conformance/    JVM tests against real harness checkouts (0.2.2-rc.5 & 0.3.0-rc.4,
                  both OkHttp and Ktor transports)
tools/          capture/ (traffic recorder), icons/ (DsIcons generator),
                  shared-strings/ (11-locale sync), brand/ (adaptive icon converter),
                  play/ (`check-play-apk.sh` policy gate)
```

## Data flow

1. `ConnectionManager` performs the readiness handshake and pumps the mux;
   frames fan out as SharedFlows.
2. `SessionStore` (in `:sharedUi/commonMain/.../data/SessionStore.kt`, decoupled from Android via
   `StorePlatform`, `HarnessConnection`, and `LastSessionStore`) folds session events into
   `ConversationSnapshot`s from that session's `session/follow` stream (opened with
   `assistantStream: true`), keeps the workspace registry from `workspace/follow`, and merges
   queue/jobs/projection snapshots from `session/control`. Typed projection views (permissions,
   stats, usage, context, image limits, `conversationContinuation`, `agentTeam`) are *derived*
   from that snapshot rather than fetched, so they stay in lockstep with the transcript and cost no
   round trips.
2a. The reply being written never enters the durable window. Its
   `assistant-stream` frames are folded by `AssistantLiveState`, whose
   transient chunks are handed to the fold beside the durable events and
   rendered as one provisional `streaming` message; the settlement event
   (`assistant/message` or `assistant/attempt`) retires it the moment it
   lands. A reconnect seeds the state from the snapshot's baseline, so a
   partial answer survives the socket.
2b. On first connect `baseline()` resolves a landing session
   (`data/InitialSession.kt`): the session last opened on this harness,
   else the most recently active one. Reconnects keep whatever was open.
3. Screens observe `StateFlow`s and render; user actions go back through
   `SessionStore` → `DshApiClient` (`POST /api/<namespace>/<method>`), and
   pending approvals and foreground questions are answered through `$events/result`;
   continued questions use `userQuestions/answer`. A
   picked file is streamed to `/api/session/uploadFileBinary` as soon as it is
   picked, and the message cites the receipt that came back.
4. `NotificationObserver` classifies host events into completion events and
   posts channel-notifications that deep-link into sessions. Turn and goal
   completions reach it from `SessionStore`, which owns the only stream
   they travel on.

## Theme, appearance and touch

- **One palette object, two schemes.** `ui/theme/Color.kt` holds the raw Ink (dark) and Paper
  (light) scales; `ui/theme/Theme.kt` exposes the semantic `DsColors` roles through
  `LocalDsColors`/`DsTheme.colors`. Screens never read primitives directly, so a token change
  restyles the whole app — that is what made the Ink redesign a theme swap plus a component pass
  instead of twenty-one independent restyles.
- **The appearance is user data, not a build constant.** `ThemeCustomization` (scheme, accent,
  OLED canvas, app text size, haptics, optional `SeasonalTheme` festive composer overlay: Winter,
  Halloween, Lunar New Year in `SeasonalComposerEffects.kt`) is assembled in `AppRoot` from
  `AppSettings` and handed to `DshTheme`. Accent palettes carry a dark and a light ramp; AMOLED
  only moves the canvas rungs; text size is applied by scaling the local `Density.fontScale` (so
  every `sp` and the user's system font scale compose); haptics are gated through
  `LocalHapticsEnabled`, which `rememberDsHaptics()` reads. Festive composer effects honor the
  system reduced-motion setting.
- **Persistence follows the settings recipe** in `connection/HostsStore` (Keys → mapper →
  `setSetting`). `themePreference` is additionally mirrored to `SharedPreferences` so
  `DshApplication.onCreate` can set AppCompat night mode before any activity; the window
  background resources (`values/colors.xml`, `values-night/colors.xml`) follow the same scheme so
  a language-driven recreate never flashes the wrong colour.
- **Haptics are a vocabulary, not a buzz.** `DsHaptics` maps tap / toggle / selection / confirm /
  reject / attention / long-press to distinct platform effects (API-aware fallbacks), and every
  control that matters calls the matching one. Disabling haptics in Appearance silences all of it.
- **Motion is tokenised.** `DsAnimations` carries the kit's curves (standard, decelerate,
  overshoot), screen/sheet/card/list transitions and the 0.97 press scale. Compose honours the
  system animation scale; loops only run for live states (streaming, shimmer while loading).
- **Contrast is part of the token contract.** Status colours that appear at caption sizes use the
  text-tuned light-scheme values (`success`/`error` differ from their fill variants); the Paper
  accents were chosen to pass AA on the warm canvas. See `.team/design-recon/SPEC.md` for the
  measured table that the implementation follows.
- **Non-Latin text falls back.** Geist/Geist Mono are bundled as Latin subsets in `res/font`; the
  platform fallback carries the other ten shipped languages, and every layout is verified for
  RTL (start/end alignment, auto-mirrored icons) and large font scales.

## Built-in harness runtime

The app can run the DeepSeek Harness on the phone itself, without Termux. The harness
listens on `127.0.0.1:<port>` and the existing loopback mode ("This phone") talks to it like
any other local harness. The runtime is built and published by
[`sorsama/dsh-mobile-runtime`](https://github.com/sorsama/dsh-mobile-runtime); its README is the
contract (manifest schema, unpacking rules, proot command line).

- **What ships in the APK**: only proot and its loader (`jniLibs/<abi>/libproot.so`,
  `libproot-loader.so`, 64-bit ABIs only, provenance in `app/third_party/proot`). They are
  extracted to `nativeLibraryDir` (legacy packaging), the one app-owned place a targetSdk 29+
  app may execute from. A device without `arm64-v8a` or `x86_64` reports `NotSupported`.
- **What is downloaded**: two layers per ABI, a Debian base with Node.js and the harness, as
  zstd-compressed GNU tar files described by a signed `manifest.json`. The manifest signature
  (Ed25519, key pinned in `ManifestVerifier`) is checked before the manifest is parsed; every
  layer is checked against the manifest's size and SHA-256 before it is unpacked. Downloads
  resume with HTTP `Range` and live in the cache directory.
- **Where it lives**: `noBackupFilesDir/runtime/` (see `RuntimeLayout`): one directory per
  layer, `home/` (bound over the guest's `/root`, where the harness keeps its state),
  `workspaces/` (bound at `/workspaces`), per-start files in `run/`, the log in `logs/`.
  `installed.json` is the commit record, written last with an atomic rename; a layer
  directory it does not name is deleted. Updates never touch `home/` or `workspaces/`.
- **Updates**: only layers whose id or SHA-256 changed are fetched. Every update goes on trial:
  the replaced layers stay until the new release has printed its readiness line once; if it
  never does, the whole previous release (both layers, release id, command line) is put back
  and started (`UpdateOutcome.RolledBack`). "Go back" installs the manifest's `previous`
  release after verifying it with the same key; `ManifestPolicy.decide(allowOlder)` accepts a
  lower sequence only on that path. `RuntimeUpdateCoordinator` (plain Kotlin, wired by
  `RuntimeUpdates`) decides when to check (on app open at most every four hours, and a daily
  WorkManager job, `RuntimeUpdateWorker`, scheduled only while a runtime is installed), when to
  notify (once per release, on the "Harness updates" channel), and when an automatic install
  may run (opt-in, unmetered network, nothing in a turn, conditions held for 30 s). A release
  the person went back from, or one that already failed to start here, is never installed by
  itself. The control page asks before a hand-started update on a metered network.
- **App updates are separate.** The app's own update check (`UpdateChecker`) and the in-app
  updater (`update/InAppUpdater`: download, SHA-256 against `SHA256SUMS.txt`, signer and version
  checks, `PackageInstaller` session) know nothing about the runtime. Their optional daily
  background check rides on `KeepAliveWorker`; their notification has its own "App updates"
  channel. A harness release that needs a newer app sends the person to the app's update check,
  so the in-app updater offers the install.
- **Commands on a phone**: Android allows no kernel sandbox, so the runtime adds two presets
  (README "Shell commands and permissions on Android"). `CommandPermission` is the person's
  choice of default ("Run it" is `danger-full-access`, "Ask me first" is `ask-commands`),
  passed as `DSH_RUNTIME_DEFAULT_PERMISSION` on the next start, only when the installed manifest
  has `runtime.permissions`. `InstalledRuntime.commandPermissionsVersion` carries its version;
  below 2 (approval text cut at 2,000 characters) the control page says to update before relying
  on "Ask me first". In `:core`, `permissionDenialOf` reads a gate denial from the tool result's
  `error.code` (falling back to the version 1 sentence for the subagent case only), and
  `sandboxRefusalShown` recognises the sandbox refusal by `SANDBOX_UNAVAILABLE`, or on the
  built-in harness by the README's documented sentence when the harness dropped the code.
- **Models and API keys**: the screen (`ui/screens/models`, flows in `:sharedUi` `models/`) talks
  only to the connected harness (`llm/*`, `settings/*`, `credentials/*`). The key lives in the
  field's composition and is handed to one `credentials/set` call; the harness stores it in its
  home (`/root/.dsh` on the built-in harness).
- **Running**: proot is started through `/system/bin/sh -c "echo $; exec ..."` so the first
  output line is its pid. The base is the root; the harness layer, `home/`, `workspaces/`,
  a `resolv.conf` written from the active network's DNS and a `/proc/stat` with the real CPU
  count are bound in. The supervisor waits for the readiness line, then `LoopbackSignIn`
  (shared with the Termux path) exchanges its token for the session cookie. The token never
  reaches the log file or logcat.
- **Stopping**: proot ignores SIGTERM, so `Process.destroy()` does nothing. The supervisor
  sends SIGTERM to the guest's main process (node), then SIGQUIT to proot after 5 s, then
  SIGKILL to everything left. Before each start it stops any proot of this uid left by an
  earlier app process, then checks that the port is free.
- **Process and power**: `HarnessRuntimeService` (type `specialUse`) keeps the process in the
  foreground while the runtime installs or runs and holds a partial wake lock while it does
  (`HarnessRuntimeController.setHoldWakeLock` turns it off). Everything runs in the app
  process; there is no second process. Both foreground services (this one and the
  keep-connected `ConnectionService`, also `specialUse`) are asked for through
  `RuntimeServiceStarter`: `startService` while an activity is visible (no foreground clock),
  `startForegroundService` otherwise, one request at a time, and a refusal by Android 12+
  background limits retried when the app is next visible. Each service calls `startForeground`
  first in `onCreate` and `onStartCommand`. `ConnectionService` was `dataSync` until 0.22.0;
  it moved to `specialUse` so Android 15's six hours a day limit (and its `onTimeout`) no
  longer applies.
- **UI**: the controller exposes `StateFlow<RuntimeState>` (types in `:sharedUi`).
  `BuiltInHarnessHost` (app-scoped) adds the set-up flow on top: install then start, a
  download that broke off with the network resumed when it comes back, a cancel that deletes
  partial downloads, and the latest release's sizes read before anything is downloaded. It is
  the Android side of the shared `BuiltInHarness` port; iOS and 32-bit devices pass
  `NoBuiltInHarness`, and the Connect screen is then what it was before. What each state shows
  and which one action it offers is plain code in `:sharedUi` (`RuntimePresentation.kt`, tested
  in `commonTest`): the Connect card, the set-up page's step tracker, the failure-to-fix mapping,
  auto-start and whether "Use Termux instead" starts open. The screens are in `:app`
  (`ui/screens/runtime`): the card in "This phone" mode, the set-up page and the control page
  (also reached from Settings, "Harness on this phone"). The controller never connects; the
  Connect screen's own "connect when ready" rules do, the same as after a Termux start.
- **First run**: with no mode stored, `firstRunConnectMode` opens the Connect screen on "This
  phone" when the phone can run the built-in harness (or has Termux) and remembers no harness;
  Local network otherwise. A stored mode always wins.
- **Settings of its own**: `RuntimePreferences` keeps the wake-lock switch and "fast start"
  (the runtime's module pack; off sets `DSH_RUNTIME_MODULE_PACK=0` in the guest on the next
  start). Starting the harness when the app opens is an app setting beside Termux's
  (`AppSettings.autoStartBuiltInHarness`).
- Debug builds of the `github` flavor can drive the controller from adb through
  `RuntimeDebugActivity` (`app/src/githubDebug`).
- **Companion feature modules** (outside the runtime):
  - **Harness settings & Account:** `HarnessSettingsController` and `AccountController` in `:core`
    drive `settings/*`, `web/listProviders`, and `account/*` (`ui/screens/harnesssettings/`).
  - **Models & API keys:** `ModelsController` and `ProviderProfiles` in `:sharedUi` manage
    built-in and custom providers (OpenAI Chat Completions, OpenAI Responses, Anthropic Messages,
    Google Gemini), discovery, defaults, and `models/initializeDefaultModel` (`ui/screens/models/`).
  - **Plugin market (`Discover`):** `core/market/` + `MarketApi.kt` back the Discover tab in
    `Settings → Plugins` whenever the harness exposes `pluginMarket/*`.
  - **Desktop UI add-ons (`dsh-ui-sync`):** `core/uisync/` defines bridge protocol v1;
    `ui/addons/UiAddonsLayer.kt` overlays a transparent WebView profile over the chat, forwarding
    touches only inside reported hit rectangles and honoring per-chat hiding and RTL direction.
  - **Workspace Browser tab:** `core/browser/` validates addresses and reachability (flagging
    loopback on remote hosts) while `ui/screens/main/browser/` hosts an isolated WebView profile
    with safe downloads via `ui/web/WebDownloads.kt`.
  - **Dictation:** `ui/voice/DictationController.kt` wraps Android's `SpeechRecognizer` (no audio
    sent to the harness; inserts recognized text at the caret).
  - **Reasoning translation:** `translation/ReasoningTranslationEngine.kt` + `TranslationCache.kt`
    drive `cotTranslation/*` on demand or automatically when enabled.
  - **Balance currency conversion:** `core/rates/ExchangeRates.kt` +
    `rates/ExchangeRateRepository.kt` cache daily FX rates in `noBackupFilesDir/exchange-rates.json`.

### Projects (the `workspaces` folder)

`runtime/workspace/` is everything about the person's project files on the built-in harness.

- **`WorkspaceTree`** (plain Kotlin over `FsOps`) is the folder as documents: id mapping,
  listing, MIME types (`MimeTypes`), create, rename, copy, move, delete, search and recent
  files, with the symlink and escape rules in its class comment. **`WorkspacesProvider`** is the
  `DocumentsProvider` over it (cursors, file descriptors, `FileObserver` change notifications for
  folders being looked at). It is disabled in the manifest and enabled at start on devices that
  can run the runtime; its root is listed once a runtime is installed.
- **`GuestCommandRunner`** runs one program inside the runtime for the app itself, as an
  argument list (`ProotCommand.buildGuest`: the harness's binds, a clean environment, umask 022),
  with streamed and redacted output, a timeout and cancellation that kills the process tree.
  `HarnessRuntimeController.runGuestCommand` is the only door; `RuntimeEngine` refuses an
  install, update, go-back or uninstall while one runs, and the supervisor's stale-proot sweep
  leaves these proots alone. Today it runs `git clone` (`GitClone` builds the arguments and reads
  git's progress). The clone uses this rather than the harness's API because it must work with the
  harness stopped, needs no session, and takes an argument list with no shell anywhere.
- **`ProjectOperations`** (app-scoped) is the one long project operation at a time (clone,
  import a folder or a zip, share as zip, save a copy) with progress, cancel and clean-up, plus
  the project list (`ProjectList`), new empty projects, rename and delete. Imports and clones are
  built in a `.dsh-incoming-*` staging folder and renamed into place. `ZipImporter` and
  `ProjectTransfer` are plain Kotlin and unit-tested.
- **UI** (`ui/screens/runtime/ProjectsPage.kt`, `ProjectDialogs.kt`): the Projects page (from the
  control page and, on the built-in harness, from the chat list's menu), the four ways to start a
  project in the new-session dialog (which then opens a session in it), and Files, zip and copy
  for a project's workspace in the workspace list. Nothing of this shows on any other harness.

## Key invariants

- The wire layer never crashes on unknown data: unknown keys are ignored,
  unknown event/frame/card types fall back to `Unknown*` passthroughs.
- HTTP status is carrier-only; business failures arrive as `ok: false`
  with a typed, namespaced error code (see `docs/PROTOCOL.md`).
- The mux socket is **bidirectional** — the client opens and cancels
  logical streams on it. (Its two predecessors were downlink-only.)
- Every `/api` request needs a harness browser session; 401 and 403 are
  different facts and are reported separately.
- There is no loopback-only method tier: harness 0.1.2 deleted it, and one
  authenticated caller reaches the whole API (see `docs/COMPATIBILITY.md`).
- Every remembered host belongs to exactly one connect mode
  (`HostConfig.belongsTo`), and auto-connect never crosses modes. A loopback
  host is probed with its stored cookie; an anonymous probe of a 0.1.2+ harness
  can only ever answer 401.
- Nothing runs in Termux without a tap having asked for it, and the app never
  issues a Termux command from the background.
- Tool cards are derived in the app from raw call/result data; the host
  sends no render intent.
- Transient assistant rows never touch the durable cursor, never count as a
  gap, and are never paged; only the settlement is history.
- Protocol baseline: `DshCore.PROTOCOL_BASELINE` is `0.2.1-rc.2`
  (`DshCore.PROTOCOL_COMMIT` pins `687f282e8625c6b8d11ff58211a90524be2e4317`, fixture
  `core/src/jvmTest/resources/protocol/687f282.json`; older fixtures `4878cda.json`,
  `5badb15.json`, and `d743267.json` stay as historical regression coverage). CI runs real-host
  conformance against both **`0.2.2-rc.5`** (`9c2670d3bce5275e0d1610272958121af87787bb`) and
  **`0.3.0-rc.4`** (`22a53e17f6b4c38096bfa655da76c46f2f9887b3`) on both OkHttp and Ktor.

## Architecture guard tests & tooling

Automated tests enforce the structural boundaries above:

| Guard | Path | Enforces |
|---|---|---|
| `NoKtorOnTheAppPathTest` | `core/src/jvmTest/.../core/wire/` | `:core` classes reachable by Android never reference `io.ktor` (excluded from `:app`'s classpath) |
| `SharedUiHasNoKtorOnTheAndroidPathTest` | `app/src/test/.../shared/` | `:sharedUi` `commonMain` and `androidMain` never reference `io.ktor` |
| `SharedResourcesTest` | `app/src/test/.../shared/` | 11-locale parity between `:sharedUi` Compose resources and `:app` strings, no unused keys, CMP-safe format placeholders |
| `DsIconsMatchMaterialTest` | `app/src/test/.../ui/components/` | Every vector path in `DsIcons.kt` matches `androidx.compose.material` node for node |
| `WindowRulesTest` | `app/src/test/.../ui/` | No raw `Dialog(`, `AlertDialog(`, `Popup(`, `ModalBottomSheet(` or `decorFitsSystemWindows` in `app/src/main/java` |
| `ProotBinariesTest` | `app/src/testGithub/.../runtime/` | Committed `libproot.so` / `libproot-loader.so` bytes match `app/third_party/proot/SHA256SUMS` |
| `tools/play/check-play-apk.sh` | `tools/play/` | Built `play` APK contains no updater, install permissions, `HarnessRuntimeService`, `WorkspacesProvider`, `proot`, or `zstd` |

Helper scripts under `tools/`: `tools/shared-strings/sync.mjs` (11-locale string sync/`--check`/`--prune`),
`tools/icons/generate.mjs` (regenerates `DsIcons.kt` from `material-icons-*` sources),
`tools/brand/svg-to-vector.mjs` (adaptive icon VectorDrawable generator), and
`tools/capture/capture.mjs` (live traffic recorder).

## 0.13.0 state and management

- `HarnessUrl` resolves routes under a host's configured proxy path. `HostConfig`
  and `HostsStore` preserve that path; host identity includes the scheme and path.
- `Harness021Api` supplies Automation, plugin management and session-reference calls.
  `HarnessFeatures` edits existing tasks with their observed storage record and stages
  new-task drafts. `PluginManagerScreen` exposes package and plugin controls.
- `SessionStore` owns `QuestionSessions` and `PluginOperations`, so closing a screen
  does not discard a live question claim or restart an installation. Question projections
  determine whether a call is open, continued or settled. Install request IDs persist
  for recovery through `waitForInstall`; a missing result stays unknown.
- `ComposerRepository` saves text and structured references in local preferences,
  keyed by host and session. `ModernQuestions` separately saves answer drafts by host,
  session and call ID. Pending attachments and preview-panel state remain in memory.
- `PartialArguments` extracts display text from incomplete tool-call JSON.
  `DocumentFrontmatter` uses bounded, safe YAML parsing for Markdown previews.
