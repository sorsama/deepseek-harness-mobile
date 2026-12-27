# DSH Mobile User Guide

This guide covers everything shipped in DSH Mobile (through **0.27.1**) for Android and the iOS
beta. For step-by-step setup of each connection backend, see:

- **Built-in harness (Android, GitHub APK):** [`harness/ON-DEVICE.md`](../harness/ON-DEVICE.md)
- **Local network & HTTPS:** [`harness/README.md`](../harness/README.md)
- **Termux (Android):** [`harness/TERMUX.md`](../harness/TERMUX.md)
- **iPhone & iPad sideloading (Beta):** [`docs/IOS.md#installing-on-an-iphone`](IOS.md#installing-on-an-iphone)
- **Tablets, foldables & Chromebooks:** [`docs/ADAPTIVE.md`](ADAPTIVE.md)
- **Trust model & privacy:** [`docs/SECURITY.md`](SECURITY.md)

## Distributions: GitHub vs Google Play

On Android, DSH Mobile ships in two builds that can be installed side by side:

| | GitHub Releases (`com.labteto.dshmobile`) | Google Play (`com.zyphite.dshmobile`) |
|---|---|---|
| Built-in on-phone harness (Beta) | Included | Not included (Play policy) |
| In-app updater | Included (**Settings → About**) | Not included (updates via Google Play) |
| LAN, HTTPS, Relay & Termux modes | Included | Included |
| Supporting the project | GitHub Sponsors link | Optional tip jar (Google Play Billing; unlocks nothing) |

Because the package IDs and signing keys differ, the two builds keep separate local storage. If you
switch from the GitHub APK to Google Play, pair or sign in again in the Play app (then uninstall the
GitHub copy if you no longer need it). Debug builds install separately as **DSH Mobile Debug**.

## Connecting & signing in

Choose one mode on the Connect screen:

- **This phone:** runs the built-in harness (GitHub APK, 64-bit Android 8.0+), connects to Termux
  (**Use Termux instead**), or connects over USB with `adb reverse tcp:3080 tcp:3080`.
- **Local network:** connects to `dsh web --host <lan-ip>` on the same Wi-Fi, or an `https://`
  reverse proxy / native HTTPS harness. Paste the whole `http://…/?token=…` link printed by
  `dsh web` into the address field (or tap the paste button) to connect and sign in in one step.
- **Relay:** connects from anywhere through [dsh-relay](https://github.com/sorsama/deepseek-harness-relay).
  Scan the pairing QR code (recommended, pins the relay's certificate key up front) or enter the
  address and pairing code manually.

Harnesses you connect to appear under **Recent**. Entering `127.0.0.1` or `localhost` remembers the
harness under **This phone**.

## Sessions & Remote Control

Open the session list by swiping from the left edge (or tapping the list button on wide layouts).

- **Sorting & grouping:** sort by **last update** (date headings shown once per day), switch to
  **Manual** order (no repeated date headings), or **Group by project** and collapse projects you
  are not actively using.
- **Pinning & reordering:** pin important sessions to the top. To reorder without cluttering rows
  with drag handles, press and hold a session and choose **Move session** (drag it into place, then
  tap it or **Done**). In **By project** view, hold a project header to reorder projects.
- **Wide screens (tablets, foldables, desktop):** keep the session list pinned beside the chat or
  switch it back to a drawer. Drag the divider edge to resize it; both the width and pin state are
  remembered on the device. On short landscape screens, the header, filters, search box, and
  waiting-session strip scroll with the list so sessions remain visible.
- **Archiving:** archiving a session with running work opens **Stop and archive** directly, listing
  what is running (turn, background job command line, or subagent) so you can confirm once. Restore
  sessions later from **Archived sessions**.
- **Search & filters:** one search field works across sessions, models, commands, plugins, scheduled
  tasks, and workspace files. Pull down to refresh the session list.
- **Visual cues:** the mascot appears only on sessions that are running or waiting for you; idle and
  archived rows show a small dot so titles stay aligned.
- **Remote Control sheet:** tap the host pill in the sidebar to open Remote Control with sticky
  **Disconnect** and **Reconnect** controls, shortcuts to **Models & API keys**, **DeepSeek
  Account**, **Harness settings**, and **App settings**, quick switching between remembered
  harnesses, built-in/Termux quick controls, and live sidebar and connection preferences.

## Chatting with the agent

### Top bar, tabs & Details

- **Single-row top bar:** the session title sits above the model name; tap that pair to open the
  model picker (subagent chats show the model without the picker). Run status, agent preset, team,
  and subagent tags appear on one row underneath only when applicable.
- **Collapsing tabs:** scrolling back through older messages collapses the **Chat**, **Trajectory**,
  and **Files** tabs to give the transcript more room; scrolling toward the newest message (or
  reaching it) brings them back. Tabs stay visible in Trajectory, Files, and while a sheet is open.
- **Details panel:** shows the session's model, context usage, token stats, goal, plan mode,
  background jobs, DeepSeek balance (when signed in), and **Copy session ID**.

### Composer, send modes & attachments

- **Empty session:** tapping the composer (or the empty-state prompt) with no open session creates
  or reuses a session and focuses the keyboard automatically.
- **Long prompts & full-screen editor:** once a draft wraps past one line, the composer lifts into a
  bounded drawer over the chat so controls stay visible above the keyboard. Tap the expand button to
  open the full-screen editor; it shares the same draft.
- **Attachments:** attach photos and files from the `+` sheet (images are normalized by the harness;
  other files are uploaded verbatim and cited by receipt). On Chromebooks and desktop windows, drag
  files or text onto the chat pane, or paste copied images/files with `Ctrl+V`.
- **Mentions & slash commands:** use `@` to reference files or sessions, and `/` to run commands
  and skills (the sheet separates commands and skills). Slow commands such as `/compact` wait for
  the harness to finish instead of timing out at 30 seconds.
- **Queue vs Steer:** set the default behavior while a turn is running in **Settings → Chat →
  Default send mode**. Flip it for a session in the `+` sheet, or hold **Send** to override for a
  single message.
- **Dictation (Android):** tap the microphone button (or press `Ctrl+M` with a keyboard) to dictate
  into the draft at the caret. Dictation uses the phone's own `SpeechRecognizer` (preferring an
  offline model), never sends audio to the harness, and never auto-sends. Hold the microphone button
  (or go to **Settings → Chat**) to choose the dictation language or turn the button off. See
  [`docs/SECURITY.md`](SECURITY.md#dictation) for privacy details.

### Transcript, approvals & long-running work

- **Work steps verbosity:** in **Settings → Chat → Work steps**, choose **Compact** (default),
  **Standard**, **Detailed**, or **Fully expanded**. This affects chat, replayed sessions, and
  subagents without changing Trajectory or Details.
- **Readable tool cards & output viewer:** tool results display unwrapped text and syntax-colored
  file reads with horizontal scrolling (**Wrap lines** toggles wrapping per block). Long results
  preview the start with **Show all** to open a full-screen searchable, selectable viewer. Stopped
  commands appear in amber as **Stopped**. Raw JSON stays accessible in the hold menu.
- **Hold menus:** press and hold (or right-click on desktop) a message, tool call, or file to copy
  it, edit and resend a sent message, mention a file in your next message, inspect raw JSON, or
  rewind. Tapping anywhere else clears text selection.
- **Approvals, questions & plans:** answer command approvals (**Allow once** / **Reject**), single
  or multi-select questions (with scrolling options, free-text answers, and timed questions where
  enabled), and plan reviews. On the built-in harness with **Ask me first**, the full command text
  is shown before running.
- **Retry after a failed turn:** when a turn fails in a retryable way (rate limit, server/network
  fault, timeout, or cut-off reply) and nothing is running or queued, tap **Retry** on the failure
  row to ask the model to pick up without resending your message (needs harness `0.2.2-rc.2+`).
- **Rewind:** when the host has `dsh-rewind-plugin` installed, hold a sent message to rewind to it.
- **Thought-process translation:** tap **Translate** inside an opened reasoning block, or enable
  **Settings → Chat → Auto-translate thought process** (off by default). Translations are cached
  locally and **Show original** stays one tap away. Token-based providers consume tokens; Bing and
  Google do not. Requires the translator plugin on the harness.
- **Subagents & Agent Teams (Beta):** open subagents from tool cards or the Subagents sheet, read
  their transcripts, send follow-ups (when continuable and the parent is live), or stop them. Tapping
  an expanded subagent card again collapses it. When a session has Agent Teams enabled (`0.2.2-rc.2+`
  or the experimental bundle on `0.2.1-rc.2`), a **Team** chip opens a read-only roster and task
  board showing task status, blockers, write scopes, and owners.
- **Trajectory tab:** displays a **Where the time went** stacked breakdown per turn (TTFT, writing,
  tools, approval wait, other) plus session totals. Tap any model reply or tool call to open the
  inspector (timing, tokens, input/output, **Copy**, and **Show raw JSON**).
- **Goals, todos, queue & background jobs:** each has its own dock or panel so you can pause, edit,
  steer, follow output, or stop work without losing your place in the transcript.

## Models, API keys & DeepSeek Account

Open **Settings → Models** (or via **Remote Control**).

- **Default for new chats:** pick the default model and reasoning level (when supported) for new
  chats; existing chats keep their own selection.
- **Provider directory:** browse configured and available providers with readiness indicators and
  monogram badges. Add or update an API key, base URL, or protocol. Keys are sent directly to the
  harness once (`credentials/set`) and are never saved, logged, or copied by the app; the screen
  blocks screenshots (`FLAG_SECURE`). Saving a key over plain HTTP prompts for confirmation first.
- **Custom providers (Harness 0.3+):** tap **Add a custom provider** to configure OpenAI Chat
  Completions, OpenAI Responses, Anthropic Messages, or Google Gemini endpoints. Use **Find models**
  for endpoint discovery (**Add** or **Add all matches**) or **Add model** manually. Reopen any
  provider to reorder models, edit context/output limits, modalities, reasoning efforts, or retry
  policy. **Reset to defaults** restores built-in model lists. Pick another default before deleting
  a provider currently set as default.
- **One-tap Sign in to DeepSeek (0.27.0+):** on the built-in harness or any loopback harness
  (Termux, `adb reverse`), tap **Sign in to DeepSeek** from the Connect card, setup wizard
  completion screen, harness Manage page, sidebar Remote Control sheet, Models screen, or in-chat
  setup prompt. The browser opens DeepSeek's sign-in page and returns to the app; once signed in,
  the app selects an available `deepseek-account` model automatically when no API key is configured.
  For LAN or Relay harnesses, sign in on the harness computer (DeepSeek redirects to loopback).
- **Account page (`Settings → Harness settings → Account`):** shows sign-in status, profile,
  balance (with optional second-currency estimate), bonus/notification notices (`0.2.2-rc.5+`), active
  sign-in cancellation, and **Sign out**.

## Harness settings

Open **Settings → Harness settings** to configure whichever settings pages the connected harness
exposes (pages the harness does not compose are hidden):

- **Web search:** choose search and fetch providers (`web/listProviders` on Harness 0.3+), results
  per search, and billing mode (`auto`, `account`, or `api-key` on `0.2.2-rc.5+`; older harnesses
  show API key and endpoint fields).
- **Shell:** command timeout and output cap (`bash-sandbox` or `pwsh-sandbox`).
- **Subagents:** maximum depth, concurrency, allowed models, and default model (`0.3+`).
- **Agent loop:** parallel tool-call controls.
- **Session log:** upload switch.
- **Permissions:** default permission preset (`mobile-permission` on the built-in harness, or
  `permission` on desktop harnesses).
- **Agent presets:** default preset settings (read-only **View contents** with YAML export is also
  available in the chat's agent preset sheet).
- **Additional plugin pages:** generic schema-driven pages for any other auto-generated namespace,
  including nested objects and nullable fields.

Changed values are marked **Changed** with **Reset to default**. Fields that require a harness
restart say so.

## Plugins & Desktop UI add-ons

- **Installed plugins (`Settings → Plugins`):** compact list of bundles (version, active module
  count, toggle, or lock state), search, and **All / On / Off** chips. Tap a bundle to toggle
  individual modules, update, or remove it. **Install or update** and **Create plugin** handle
  local/package installs with explicit package review and recovery across restarts.
- **Discover:** appears when the harness enables the optional plugin market bundle. Browse, filter
  by category/label, search, inspect compatibility and source repository/package, manage **Markets**,
  and install through the standard confirmation prompt. *(Installing from a market requires `pnpm`
  on the harness, which the built-in phone runtime does not include.)*
- **Desktop UI add-ons (`Settings → Add-ons`):** requires the [`dsh-ui-sync`](COMPATIBILITY.md#ui-add-ons-dsh-ui-sync)
  plugin on the harness (`0.2.0+`, or `0.2.1+` for RTL mirroring; `dsh-relay` `0.5.0+` over relay).
  Renders desktop web-plugin items (such as pets or composer buttons) over the chat in a transparent
  WebView layer. Choose **Both**, **Phone**, **Desktop**, or **Off** per item (synced with the
  harness). Use **Find add-ons** to trigger discovery without opening the desktop browser. Press
  and hold an add-on to hide add-ons for the current chat or open **Add-on settings**; toggle them
  back anytime in **Details → Show add-ons in this chat**. The layer defaults **On** only on devices
  with 6 GB RAM or more because the hidden web page uses roughly 250 MB.

## Workspace: Files, Preview, Terminal & Browser

- **Files:** browse the session's workspace, search, pin/mention files, and refresh.
- **Preview:** full-screen rendering for Markdown (GitHub-style, safe YAML frontmatter), code with
  syntax highlighting, diffs, CSV/TSV tables, JSON trees, notebooks, HTML/SVG (sandboxed, no JS),
  PDFs, images, video, audio, and archives — with find in file and **Save a copy** (streams in
  chunks). Relative links the agent writes against its current working directory fall back cleanly
  when that differs from the session's original folder. Large files decode off the main thread;
  files invalidated mid-read retry automatically.
- **Terminal:** live shell on the harness computer using a single duplex stream (`terminal/attach`
  on Harness `0.2.1-alpha.3+`, falling back cleanly on older hosts).
- **Browser tab:** opens `http://` and `https://` pages (such as a dev server the agent started) in
  an isolated WebView profile with address bar, back/forward, reload/stop, **Open in browser**,
  **Copy link**, and **Clear site data for this tab**. Tapping local links in chat opens them here,
  and the tab lists local URLs mentioned in the conversation. On LAN or relay connections,
  `localhost` refers to the phone rather than the harness computer, so the tab explains why and
  offers the computer's private address when available. Pages have no access to app credentials or
  JavaScript bridges. See [`docs/SECURITY.md`](SECURITY.md#the-workspace-browser-tab).

## Appearance & App Settings

Open **Settings**:

- **General:**
  - **Language:** 11 languages (English, Chinese, Hindi, Spanish, French, Arabic, Bengali,
    Portuguese, Russian, Urdu, Thai) with full RTL support. Changes apply in place without losing
    your scroll position.
  - **Also show balance in:** **Off** (default), **Match my region**, or one of 20 currencies
    (USD, CNY, EUR, JPY, GBP, KRW, INR, HKD, SGD, TWD, AUD, CAD, CHF, RUB, BRL, MXN, THB, IDR,
    TRY, SAR). Adds a truncated estimate beside your DeepSeek balance on the usage card and Account
    page using daily cached rates from ExchangeRate-API (jsDelivr fallback).
- **Appearance:** Light (Paper), Dark (Ink), or System; 7 accent presets or a custom hex/HSV color
  picker; **OLED black** canvas (dark scheme); text size slider; haptic feedback switch and
  strength tester; and optional **Festive theme** for the message box (**Winter**, **Halloween**, or
  **Lunar New Year**) with a live mini preview. Festive themes stay clear of the composer center and
  respect the system's reduced-motion setting.
- **Chat:** follow streaming, **Default send mode** (Queue / Steer), **Work steps** verbosity,
  **Auto-translate thought process**, **Dictation button**, and **Dictation language**.
- **Notifications:** separate channels for turn finished, goal status, action required, app updates
  (GitHub build), and harness updates (GitHub build). **Keep connected in background** holds the
  live connection open with an ongoing notification.
- **About & updates:** app version, protocol baseline, **Check for updates** (controls GitHub app
  and runtime checks), **Notify me about new app versions**, and **Download and install** (GitHub
  build only). Harness runtime updates are managed separately on **Settings → Harness on this
  phone** (GitHub build only).
- **Data:** forget remembered hosts (clears encrypted relay tokens) or clear remembered last
  sessions.

## Getting help

- **Discord:** <https://discord.gg/KNQSuDfhYv>
- **Bugs & feature requests:** <https://github.com/sorsama/deepseek-harness-mobile/issues>
- **Security issues:** report privately via [`SECURITY.md`](../SECURITY.md)
