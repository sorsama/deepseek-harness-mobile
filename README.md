<p align="center">
  <img src="docs/images/banner.jpg" alt="DSH Mobile, the DeepSeek Harness on your phone" width="100%">
</p>

<h1 align="center">DSH Mobile</h1>

<p align="center">
  An Android app, now with an iPhone and iPad beta, for driving a <a href="https://github.com/deepseek-ai/deepseek-harness">DeepSeek Harness</a> from your phone.
</p>

<p align="center">
  <a href="https://dshm.zyphite.com"><img alt="Website" src="https://img.shields.io/badge/website-dshm.zyphite.com-4176E6?style=flat-square"></a>
  <a href="https://dshm.zyphite.com/en/beta"><img alt="Google Play closed beta" src="https://img.shields.io/badge/Google%20Play-closed%20beta-01875F?style=flat-square&logo=googleplay&logoColor=white"></a>
  <a href="https://discord.gg/KNQSuDfhYv"><img alt="Discord" src="https://img.shields.io/badge/Discord-join%20the%20chat-5865F2?style=flat-square&logo=discord&logoColor=white"></a>
  <a href="https://github.com/sponsors/sorsama"><img alt="Sponsor" src="https://img.shields.io/badge/Sponsor-GitHub%20Sponsors-EA4AAA?style=flat-square&logo=githubsponsors&logoColor=white"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/sorsama/deepseek-harness-mobile?style=flat-square"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/actions/workflows/ci.yml"><img alt="CI" src="https://img.shields.io/github/actions/workflow/status/sorsama/deepseek-harness-mobile/ci.yml?branch=main&style=flat-square"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square">
  <img alt="iOS 15+ beta" src="https://img.shields.io/badge/iOS-15%2B%20beta-0A84FF?style=flat-square">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-blue?style=flat-square"></a>
</p>

<p align="center">
  <b>English</b> ·
  <a href="README.zh-CN.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.th.md">ไทย</a>
</p>

The DeepSeek Harness is an AI coding agent that runs on your computer and has a web interface.
DSH Mobile connects to that harness and gives you the same controls in a native Android app. You can
start a task at your desk, then follow it, answer its questions and approve its commands from
your phone.

You do not need a computer. On most Android phones the app can run the harness itself: tap
**Set up** once and the phone has its own harness. If you already run the harness on a computer,
the app connects to that one instead, over your Wi-Fi or from anywhere through a relay.

This is an unofficial, community-built app.

The [project site](https://dshm.zyphite.com) has a one-page overview, and the
[documentation index](docs/README.md) and [user guide](docs/USER-GUIDE.md) cover every screen,
setup mode and developer reference (see also the
[wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki)).

Questions, stuck on something, or just want to chat? Join the [Discord](https://discord.gg/KNQSuDfhYv).

## Screenshots

| Connect | Chat | Trajectory | Details |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/home.png" width="200" alt="Connect screen with the harness address filled in"> | <img src="docs/images/chat.png" width="200" alt="A reply streaming in while the top bar says Working and the stop button is showing"> | <img src="docs/images/trajectory.png" width="200" alt="Trajectory tab listing every tool call of the first turn"> | <img src="docs/images/session-info.png" width="200" alt="Details panel with the session, its model, context use and activity"> |
| Paste the link the harness prints, and you are connected and signed in. | Replies stream in. Tool calls fold into one row you can open. | Every tool call, turn by turn. | The session's model, context, goal, plan mode and jobs. |

| Subagents | Terminal | Sessions | Preview |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/subagent.png" width="200" alt="A subagent's transcript with its findings and a box for a follow-up message"> | <img src="docs/images/terminal.png" width="200" alt="A terminal on the harness computer showing a passing test run"> | <img src="docs/images/sessions.png" width="200" alt="The sessions drawer sorted by last update, with a card for the session that needs you, a running session and date headings"> | <img src="docs/images/preview.png" width="200" alt="A README in full-screen preview, drawn like GitHub draws it, with badges, a table and a code block"> |
| Read what a subagent did and send it a follow-up. | A real shell on the harness computer. | See what is running and what needs you at a glance. Sort by last update, group by project or set your own order. | A README drawn the way GitHub draws it, on its own screen. |

| Appearance | Color picker | Light theme | Dark theme |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/appearance.png" width="200" alt="Appearance settings with a custom accent color, text size and the haptics options"> | <img src="docs/images/accent-picker.png" width="200" alt="The custom color picker with a hue strip, a brightness area and a hex field"> | <img src="docs/images/light.png" width="200" alt="The chat in the light theme"> | <img src="docs/images/dark.png" width="200" alt="The chat in the dark theme"> |
| Seven accent colors or any color you like, and haptics you can try. | Pick a color with the strip and the area, or type a hex code. | Light, with a warm paper look. | Dark, or follow the system. |

## What you can do

- Chat with the agent. Replies stream in with their reasoning, code blocks and tool calls. You
  can attach photos and files, reference files and sessions with `@`, and run commands and skills
  with `/`. Tapping the composer with no open session creates or reuses one and focuses the input.
- Dictate a message on Android using the phone's own speech recognizer (prefers offline models,
  11 languages, `Ctrl+M` from a keyboard; audio never goes to the harness).
- Control how much detail you see: four **Work steps** levels (**Compact**, **Standard**,
  **Detailed**, **Fully expanded**), readable unwrapped tool output with a full-screen searchable
  viewer, **Auto-translate thought process** (with the translator plugin), **Retry** on retryable
  failed turns (`0.2.2-rc.2+`), and **Rewind** (with `dsh-rewind-plugin`).
- Press and hold a message, a tool call or a file (or right-click on desktop) to see what else you
  can do with it: copy it, fix a message you sent and send it again, mention a file in your next
  message, inspect raw JSON, or rewind. Tap anywhere else to clear text selection.
- Answer what the agent needs from you: approve or reject a command, answer its questions (incl.
  timed questions), and review a plan before it starts.
- Keep an eye on long work. Goals, todo lists, queued or steered messages (**Default send mode**),
  background jobs, subagents and **Agent Teams** (read-only roster and task board) each have their
  own view, and you can pause, steer or stop them.
- Manage sessions and hosts easily: pin, drag or hold-to-move sessions and projects, group by
  project, pull to refresh, **Stop and archive** when work is running, **Copy session ID** from
  Details, and switch hosts or shortcuts from the sidebar **Remote Control** sheet.
- Inspect performance on the **Trajectory** tab with a **Where the time went** timing bar per turn
  and a record inspector for timing, tokens and raw JSON.
- Find things with one search field that works the same everywhere: sessions, models, commands,
  plugins, scheduled tasks and workspace files.
- Get a notification when a turn finishes, a goal completes or gets blocked, or the agent is
  waiting for an answer. The connection stays up in the background.
- Use the full **Workspace**: browse and preview files (Markdown, code, diffs, CSV tables, JSON
  trees, notebooks, sandboxed HTML/SVG, PDFs, pictures, video, audio and archives, with find and
  **Save a copy**), open a real **Terminal**, and view dev servers or local links in the isolated
  **Browser** tab.
- Manage the harness itself: **Models and API keys** (incl. custom OpenAI/Anthropic/Gemini
  providers, model discovery and defaults), **DeepSeek Account** sign-in (with one-tap sign-in on
  the built-in and loopback harnesses, plus optional second-currency balance estimates), **Harness
  settings** (Web search/fetch, Shell, Subagents, Agent loop, Session log, Permissions, Agent
  presets and generic pages), plugins (incl. **Discover** markets), desktop UI add-ons
  (`dsh-ui-sync`), scheduled tasks and archived sessions.
- Adapt to any screen: phones, tablets, foldables (book and tabletop hinges), and Chromebooks /
  desktop windows with a pinned resizable session list, keyboard shortcuts, mouse hover/right-click,
  and drag-and-drop or `Ctrl+V` attachments. See [`docs/ADAPTIVE.md`](docs/ADAPTIVE.md).
- Make it yours. The Ink design comes in light and dark, with seven accent presets or a custom
  color, true black for OLED screens, adjustable text size, haptics you can test, and optional
  **Festive themes** for the message box (**Winter**, **Halloween**, **Lunar New Year**).
- Use the app in English, Chinese, Hindi, Spanish, French, Arabic, Bengali, Portuguese,
  Russian, Urdu or Thai. Right-to-left languages are supported.
- Update the app from inside the app on GitHub builds: it downloads the new version, checks it, and
  hands it to Android's installer. (Google Play builds update through Google Play.)

See the [user guide](docs/USER-GUIDE.md) for details and the [changelog](CHANGELOG.md) for what
changed in each release.

## No computer needed: the harness on your phone (Beta)

| Connect | Set-up | Harness page | Projects | Approval |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/images/on-device/connect.png" width="160" alt="The Connect screen on This phone, with the built-in harness card and its Set up button"> | <img src="docs/images/on-device/setup.png" width="160" alt="The set-up page unpacking, with the explanation of how commands work on a phone"> | <img src="docs/images/on-device/control.png" width="160" alt="The harness page with the command choice, projects and harness updates"> | <img src="docs/images/on-device/projects.png" width="160" alt="Projects on this phone, with a cloned repository"> | <img src="docs/images/on-device/approval.png" width="160" alt="A command waiting for Allow once or Don't allow, shown in full"> |
| A new install opens here. | Download, check, unpack, start, sign in. | Start, stop, commands, updates, storage, log. | Clone, import, share and open in Files. | With Ask me first, every command waits for you. |

**Beta.** The built-in harness is new in 0.22.0 and was tested on emulators and one Samsung phone, so it may not work on every phone yet. A harness on your computer (Local network, Relay) or in Termux works as before.

The app can run the DeepSeek Harness inside itself: a small Linux system with Node.js and the
harness, downloaded once, checked against a signature, and run with `proot`. It is the same harness
you would run on a computer, with the same sessions and tools.

- **What it costs.** About 155 MB to download the first time and about 1.1 GB on the phone (1.4 GB
  free while it sets up). The harness uses about 300 to 400 MB of memory while it runs. It needs a
  64-bit phone with Android 8.0 or newer, and either a DeepSeek account (one-tap **Sign in to
  DeepSeek**) or an API key for a model provider, which you add in the app (**Settings → Models**).
- **What it can do.** Chats, agents and subagents, files and shell commands (`git`, `node`,
  `npm`, `curl`, more through `apt-get`), cloning Git repositories, and everything the app does with
  a harness on a computer.
- **What it cannot do.** Run commands in a sandbox (Android allows none inside an app), reach your
  photos, downloads or other apps, or run a model on the phone. It talks to your model provider over
  the internet.
- **Commands.** You choose what happens when the agent wants to run a command: **Run it**, or **Ask
  me first**, which shows each command in full and waits for Allow or Reject. Either way the harness
  stays inside the app; a command can use the internet and change the harness's own files and
  projects.
- **Your files.** Projects live in the app and show up in the system Files app under **DSH Mobile**,
  so you can open them, copy files in and out, or share a project as a zip.
- **Updates.** New harness versions arrive without an app update: the app tells you once and
  installs them when you tap Update (or by itself on Wi-Fi, if you turn that on). If a new version
  does not start, the previous one comes back. The app itself updates from **Settings, About**.
  The two are separate.
- **Keeping it running.** Android stops background work. The harness page has a checklist
  (notifications, battery, the background process limit), and some phone makers need their own
  setting.

The full guide, with troubleshooting by the messages the app shows, is
[`harness/ON-DEVICE.md`](harness/ON-DEVICE.md).

## iPhone and iPad (Beta)

<p align="center">
  <img src="docs/images/releases/0.25.0/devices/ios-beta-iphone-ipad.png" alt="DSH Mobile on an iPhone and an iPad: a chat asking to allow a command, and the session list beside a chat" width="100%">
</p>

**We are beta testing iOS now.** Since 0.25.0 the app also runs on iPhone and iPad, with the same
session list and chat as on Android. An iPad shows the list and the chat side by side. So far it has
only been checked in the iOS simulator, so expect rough edges, and please
[open an issue](https://github.com/sorsama/deepseek-harness-mobile/issues/new) with your device, the
iOS version and what you saw.

- **What works:** connecting to a harness on your computer over the local network, pairing with a
  relay, the session list, reading and sending in a chat, stopping a reply, and answering approvals,
  questions and plan reviews.
- **Not yet:** attachments, Settings, picking a model or an agent preset, slash commands, subagents,
  the Trajectory and Files tabs, dictation and notifications. The built-in harness is Android only.
- **Install:** each release has a `DSH-Mobile-<version>-unsigned.ipa`. Sideload it with Sideloadly
  or AltStore and your Apple ID (iOS 15 or newer); the steps are in
  [Installing on an iPhone](docs/IOS.md#installing-on-an-iphone). With a free Apple ID the app has
  to be signed again every 7 days.

## Getting started

### 1. Install the app

Download the APK from the [latest release](https://github.com/sorsama/deepseek-harness-mobile/releases/latest)
and install it. You need Android 8.0 or newer.

Or join the **Google Play closed beta** for automatic updates. The Play build uses a separate
package ID (`com.zyphite.dshmobile` vs GitHub's `com.labteto.dshmobile`), so it installs side by
side with separate storage (pair again if switching). Because of Google Play policy it leaves out
the built-in on-phone harness and in-app updater, and offers an optional tip jar instead of the
GitHub Sponsors link.

<p>
  <a href="https://dshm.zyphite.com/en/beta"><img alt="Join the Google Play closed beta" src="https://img.shields.io/badge/Google%20Play-Join%20Closed%20Beta-01875F?style=for-the-badge&logo=googleplay&logoColor=white"></a>
</p>

### 2. Make the harness reachable

With the built-in harness (above) there is nothing to set up here: choose **This phone** and tap
**Set up**. To use a harness on a computer instead, it only listens on that computer by default.
Pick the setup that matches where your phone will be.

#### Same Wi-Fi as the computer

Start the harness on the computer's local network address. On
harness 0.2.1-alpha.2 and newer:

```sh
dsh web --host 192.168.1.20
```

Use your computer's real address instead of `192.168.1.20`. The harness prints a line like
`dsh web: http://192.168.1.20:3080/?token=…`. In the app, choose **Local network**, paste that
whole link into the address field (or tap the paste button), and tap **Connect**. The token in the
link signs the phone in, and the harness then appears under **Recent** for next time. Older harness
versions need a small patch instead of `--host`; see [`harness/README.md`](harness/README.md).

#### Away from home

Install [dsh-relay](https://github.com/sorsama/deepseek-harness-relay), a
harness plugin that adds a password, encryption and device pairing. Then choose **Relay** in the
app and scan the pairing QR code. The [Relay wiki page](https://github.com/sorsama/deepseek-harness-mobile/wiki/Relay)
walks through it.

#### USB cable or emulator

Run `dsh web` on the computer and `adb reverse tcp:3080 tcp:3080`. In
the app, choose **This phone** and sign in with the link `dsh web` printed.

#### On the phone itself

Choose **This phone** and tap **Set up**: the app downloads and runs the harness itself, then signs
in. See [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md).

If you prefer your own Node and harness versions, the harness can also run in
[Termux](https://f-droid.org/packages/com.termux/) (open **Use Termux instead** on the same
screen), and the app can start and stop it and sign in for you. Setting up Node in Termux does not
work on every device yet; read [`harness/TERMUX.md`](harness/TERMUX.md) first.

#### Your own HTTPS reverse proxy

Paste its `https://` address in **Local network** mode. The proxy
encrypts the connection, but it does not check who is connecting. See
[`harness/README.md`](harness/README.md).

### 3. Start working

Pick a session from the list (swipe in from the left edge) or start a new one. If a connection
fails, the app says why, and the wiki's
[troubleshooting page](https://github.com/sorsama/deepseek-harness-mobile/wiki/Troubleshooting) is
organized by those messages.

## Community and help

- **Questions, help and chat:** the [Discord server](https://discord.gg/KNQSuDfhYv).
- **Bugs and feature requests:** [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues).
- **Security problems:** report them privately through the [Security policy](https://github.com/sorsama/deepseek-harness-mobile/security/policy), not on Discord or in a public issue.
- **Support the project:** if the app saves you time, you can [sponsor it on GitHub](https://github.com/sponsors/sorsama).

## Sponsors

Thank you to everyone who sponsors the project. Your support keeps it going.

<!-- sponsors:start -->
<a href="https://github.com/OrekiDawson"><img src="https://avatars.githubusercontent.com/u/182470837?s=112&amp;u=9d3e209232cc0b80e4b4325b555dd8c8949a1b00&amp;v=4" width="56" height="56" alt="OrekiDawson" title="Oreki"></a>
<!-- sponsors:end -->

## Security

Read [docs/SECURITY.md](docs/SECURITY.md) before you connect over a network. A signed-in phone can
do anything the agent can do, and the agent runs commands on your computer. Treat signing in like
giving out shell access.

- Local network mode checks the sign-in token but does not encrypt anything. Use it only on a
  network you trust.
- Relay mode adds encryption and a pinned certificate, and works from outside your network.
- Keep the `dsh web` link private. Anyone who has it can sign in until the harness restarts.
- The built-in harness stays inside the app and cannot see your photos, contacts or other apps,
  but there is no sandbox for its commands: a command can use the internet and change the
  harness's own files, settings and saved API keys. Choose **Ask me first** to read each command
  before it runs.

## Compatibility

DSH Mobile is tested against **DeepSeek Harness 0.2.2-rc.5 through 0.3.0-rc.4**. Older harness
versions back to 0.1.6 still work for the most part, but newer features need a newer harness. The
[compatibility table](docs/COMPATIBILITY.md) lists which app version goes with which harness,
runtime, `dsh-relay` and `dsh-ui-sync` release.

## Building from source

```sh
./gradlew :app:assembleGithubDebug      # debug APK (what GitHub Releases ship: updater and built-in harness)
./gradlew :app:assembleGithubRelease    # release APK, signed when the keystore environment is set
./gradlew :app:assemblePlayDebug        # the Google Play variant: no in-app updater, no built-in harness
./gradlew :core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

Debug builds show up as **DSH Mobile Debug** so they can sit beside a release install. For iOS
builds on macOS, see [`docs/IOS.md`](docs/IOS.md#building-and-running-on-a-mac).

To check the app against a real harness, build a harness checkout and run the conformance suite
(CI runs it against both `0.2.2-rc.5` and `0.3.0-rc.4`, on OkHttp and Ktor):

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

Release builds take their version from the git tag. [CONTRIBUTING.md](CONTRIBUTING.md) covers the
development loop, the module layout, flavor checks and the release steps.

| Path | Contents |
|---|---|
| `app/` | The Android app: platform screens, flavors (`github` / `play`), connection, notifications, translations |
| `sharedUi/` | Compose Multiplatform UI shared by Android and iOS: theme, components, Connect/Pair, session list, chat, models, runtime state, adaptive shell |
| `core/` | Kotlin Multiplatform protocol code: wire types, RPC/stream clients, Ktor/OkHttp/Darwin transports, reconnect logic, settings/account/market/ui-sync/rates logic, session event fold |
| `iosApp/` | SwiftUI host shell, XcodeGen config (`project.yml`) and iOS build/simulator scripts |
| `conformance/` | Tests that start a real harness and check every call the app makes |
| `mock-harness/` | A small fake harness server and CI fixtures for tests |
| `tools/` | Developer scripts: `capture/` (record live traffic), `icons/`, `shared-strings/`, `brand/`, `play/` |
| `harness/` | Setup guides for the built-in harness, local network and Termux |
| `docs/` | [Docs index](docs/README.md), [user guide](docs/USER-GUIDE.md), [architecture](docs/ARCHITECTURE.md), [protocol](docs/PROTOCOL.md), [compatibility](docs/COMPATIBILITY.md), [iOS](docs/IOS.md), [adaptive](docs/ADAPTIVE.md), [Play release](docs/PLAY-RELEASE.md), [security](docs/SECURITY.md) |

The relay plugin lives in its own repository,
[sorsama/deepseek-harness-relay](https://github.com/sorsama/deepseek-harness-relay).

## License

[MIT](LICENSE). Third-party material bundled with the app is listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). DeepSeek Harness and its brand belong to their
owners. This project is not affiliated with them.
