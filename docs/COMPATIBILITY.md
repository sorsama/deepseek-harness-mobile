# Compatibility

DSH Mobile speaks the DeepSeek Harness web-client protocol over `/api`. The protocol is not versioned on the wire, so the app pins the harness release its call shapes were checked against. `DshCore.PROTOCOL_BASELINE` is shown in Settings → About.

## Harness

| DSH Mobile | Harness | Notes |
|---|---|---|
| 0.27.1 | 0.2.2-rc.5 – 0.3.0-rc.4 | Same wire protocol and harness support as 0.27.0. Splits the Google Play package ID (`com.zyphite.dshmobile`) from GitHub (`com.labteto.dshmobile`), targets Android 16 (`targetSdk = 36`), adds distinct flavor launcher icons, and fixes the no-session composer and Android IME focus behavior |
| 0.27.0 | 0.2.2-rc.5 – 0.3.0-rc.4 | Adds full Harness 0.3 direct probing (`desktopFiles/canOpen` and `desktopFiles/open`, falling back on 404 to `session/canOpenWorkspacePath` and `session/list`), custom provider/model management and settings parity (`web/listProviders`, Subagent `defaultModel`, Permissions and Agent preset defaults), and one-tap DeepSeek sign-in for the built-in harness calling `models/initializeDefaultModel` (falling back on 404 to `session/initializeDefaultModel` on 0.2.x); see [the protocol notes](PROTOCOL.md#0270-contract-changes-harness-030-rc4). Retains full 0.2.2-rc.5 compatibility and real-host CI conformance |
| 0.26.0 | 0.2.2-rc.5 | The pinned harness moves to 0.2.2-rc.5 (`dsh-v0.2.2-rc.5`, `9c2670d`); the protocol baseline label stays as it is. The app reads what rc.2 to rc.5 changed (and `models/catalog` from 0.2.3-alpha.4+) while keeping the older forms as a fallback, told apart by the answer and never by a version: continuing a failed turn (`conversationContinuation`, needs rc.2 or later), `subagents/interruptByUser`, `subagent/delivery-unavailable`, subagent names in the catalog and in tool receipts, the `agentTeam` projection as a mode of every session, `account/getNotifications` and `account/reportNotificationEvent`, and the Search API's billing settings; see [the protocol notes](PROTOCOL.md#0260-contract-changes-harness-022-rc5). The real-host conformance suite passes on 0.2.2-rc.5 in CI; Android was checked on an Android 14 emulator against a live Local network harness on 0.3.0-rc.3 (token auth, session list, `models/catalog`, chat composer and festive themes; signed-in account and built-in harness were not re-run). iOS simulator tests and the unsigned `.ipa` build passed in CI against the mock harness fixtures |
| 0.25.0 | 0.2.2-rc.1 | Same pinned harness and protocol baseline label as 0.24.0. Plugin add-ons need the `dsh-ui-sync` plugin on the harness (0.2.0, or 0.2.1 for right-to-left mirroring) and, through a relay, relay 0.5.0 or later. The Browser tab, dictation and the balance in a second currency add no harness calls. The iOS beta (iPhone and iPad) uses the same calls as Android for connecting, pairing, the session list, chat and requests; it was checked only in the iOS simulator in CI against the mock harness fixtures, not on a real device and not against a live harness. Android was checked against a Local network demo harness on 0.2.1-rc.2 on an Android 17 emulator. The built-in harness was not re-run for this release |
| 0.24.0 | 0.2.2-rc.1 | Same pinned harness and protocol baseline label as 0.23.0. It adds optional calls, each gated so a harness that lacks them simply does not show the feature: `settings/describe`, `settings/mutate` and `credentials/*` (Harness settings), `account/*` (Account), `pluginMarket/*` (Discover, which needs the harness's optional plugin market bundle), the `agentTeam` session projection (the Team chip, which needs the Agent Teams bundle) and `agentPresets/read` (View contents). Checked against a Local network demo harness on 0.2.1-rc.2, on emulators (Android 17 and Android 11): Harness settings pages (read, edit, reset, a refused change), Account (state, start and cancel sign-in), Discover (markets, search, the install confirmation), the Team projection and View contents. Saving an API key and a signed-in account were not exercised. The built-in harness was not re-run for this release. Installing from a market needs pnpm, which the built-in harness's runtime does not have, and DeepSeek sign-in completes only on a harness reached at this phone's own loopback address |
| 0.23.0 | 0.2.2-rc.1 | No protocol change, same harness and protocol baseline label as 0.22.0. Checked against a Local network demo harness on 0.2.1-rc.2, on emulators (Android 17 and Android 11). The built-in harness was not re-run for this release. Auto-translate thought process needs a harness with the translator plugin set up; without it the switch says so and does nothing |
| 0.22.0 | 0.2.2-rc.1 | The built-in harness (Beta) runs harness 0.2.2-rc.1 from runtime release 2026.11.15-2, whose `minAppVersion` is 0.22.0. On emulators it ran chats, commands (Run it and Ask me first), clones and harness updates; a Local network demo harness on 0.2.1-rc.2 still connected and listed its sessions. Same protocol baseline label as 0.19.0 |
| 0.20.0 | 0.2.2-rc.1 | Same harness and protocol baseline as 0.19.1, with no wire changes: pull-to-refresh in Sessions, session-list resync, dialog scrim dismissal and the split Commands/Skills sheet |
| 0.19.1 | 0.2.2-rc.1 | Same protocol baseline and the same harness as 0.19.0, with no wire changes. The sessions drawer fix (#70) was also checked against 0.2.1-rc.2 |
| 0.19.0 | 0.2.2-rc.1 | All 15 real-host conformance scenarios pass on 0.2.2-rc.1, which changed live state frames, schedule edits, subagent chat addresses and image reads. Saving or deleting an automation needs a 0.2.2 host, because `schedule/edit` replaces `schedule/update` and `schedule/delete`. The in-app protocol baseline label still names the 0.2.1-rc.2 fixture until that fixture is regenerated |
| 0.18.0 | 0.2.1-rc.2 | Same protocol baseline as 0.17.0. Rewind to this message, from holding a sent message, needs dsh-rewind-plugin on the host |
| 0.17.0 | 0.2.1-rc.2 | All 15 real-host conformance scenarios pass on rc.2, including a typed round trip through `terminal/attach`. The terminal falls back to follow-and-call on hosts before 0.2.1-alpha.3 |
| 0.16.0 | 0.2.1-alpha.2 | All 14 real-host conformance scenarios passed across full and targeted runs; Android and signing gates in [validation](VALIDATION-0.16.0.md) |
| 0.15.0 | 0.2.1-alpha.1 | Same protocol baseline as 0.13.0 |
| 0.14.0 | 0.2.1-alpha.1 | Same protocol baseline as 0.13.0; the rewind picker needs dsh-rewind-plugin on the host |
| 0.13.0 | 0.2.1-alpha.1 | Protocol baseline; real-host conformance and pre-UX Android E2E passed, including an older-host check on 0.2.0-rc.1; see [validation](VALIDATION-0.13.0.md) for final UX verification status |
| 0.12.2 | 0.2.0-rc.1 | Nothing this client uses changed since 0.1.7-rc.2; 0.1.7-rc.x and 0.1.6-alpha.x hosts still work |
| 0.12.1 | 0.2.0-rc.1 | The agent preset chip never shows |
| 0.12.0 | 0.1.7-rc.2 | Still reads 0.1.6-alpha.x |
| 0.11.5 – 0.11.7 | 0.1.6-alpha.2 | Against 0.1.7, tool cards lose their results and presets, subagents, jobs, previews and archiving fail |
| 0.11.4 | 0.1.6-alpha.1 | Empty queue dock on later master; PTC dispatch rows in the transcript |
| 0.11.3 | 0.1.6-alpha.1 | Answered question cards stick |
| 0.11.1 – 0.11.2 | 0.1.6-alpha.1 | Answers and approvals refused by any harness ≥ 0.1.2 |
| 0.11.0 | 0.1.6-alpha.1 | See [validation](VALIDATION-0.11.0.md) |
| 0.10.0 – 0.10.1 | 0.1.3-alpha.1 | |
| 0.9.3 | 0.1.2-alpha.1 | No streaming on 0.1.3; commands refused |
| 0.9.0 – 0.9.2 | 0.1.2-alpha.1 | Cannot send messages |
| 0.6.0 – 0.8.0 | 0.1.1-rc.2 | |
| 0.5.0 | 0.1.0-rc.8 | |
| 0.4.0 | 0.1.0-rc.7 | |
| 0.1.0 – 0.3.1 | 0.1.0-rc.5 | |

0.11.x was built against master just past 0.1.6-alpha.1.

0.13.0 retains the existing wire fallbacks for 0.2.0-rc.1, 0.1.7-rc.x and
0.1.6-alpha.x. New management methods need host support. The tested 0.2.0-rc.1 host
returned 404 for `schedule/catalog`, so Automation was hidden from the drawer and
Details while sessions, chat and questions worked. Retaining the other fallbacks
does not establish a fresh test result for every older host; see
[0.13.0 validation](VALIDATION-0.13.0.md).

0.14.0 sends nothing new to the harness. Its rewind picker runs the dsh-rewind plugin's own
`/rewind` subcommands and reads their text output, so it depends on that plugin rather than on
the harness. It turns on only when the session's command catalog lists `rewind` next to the
plugin's `snapshot-auto-cleanup`. The output formats were checked against dsh-rewind-plugin
0.15.0-beta.1 and 0.15.1. The contributor drove the first version on a device against harness
0.2.0-rc.1 with 0.15.0-beta.1, and the review fixes were tested on an emulator against a scripted
host.

0.15.0 sends nothing new to the harness either. Before a preview offers open-on-host, it asks
`session/canOpenWorkspacePath`, which connection discovery already calls. When a workspace link's
name suggests the wrong kind (a file without an extension, a folder with a dot in its name), the
app corrects itself from the `workspace-file/not-directory` error of `workspaceFiles/list` and the
`workspace-file/not-regular-file` error with `kind: directory` from `workspaceFiles/stat`. Both
are in the harness source at 0.2.1-alpha.1. On a host that answered differently, the first guess
would stand and the app would show the error. The contributor checked the screens on a device
against their own host. The review fixes were tested on an emulator with device tests, not
against a live host.

- Do not interchange 0.10 and 0.9 on harness 0.1.3 and 0.1.2: live replies and command arguments changed. Upgrade both app and harness, or neither.
- 0.9.0 cannot speak the 0.1.1 protocol; the handshake fails.

## Built-in harness runtime

The harness the app can run on the phone comes from [`sorsama/dsh-mobile-runtime`](https://github.com/sorsama/dsh-mobile-runtime),
a third versioned contract. Each runtime release states the lowest app version that may install it
(`minAppVersion`); an older app says so and offers its own update. Harness updates arrive without
an app update as long as they keep that number.

| DSH Mobile | Runtime releases | Harness | Notes |
|---|---|---|---|
| 0.22.0 – 0.27.1 | `2026.11.14-1` to `2026.11.15-2` | 0.2.2-rc.1, Node.js 24.22.3 | All of these ask for app 0.22.0. `2026.11.15-1` adds the Android command presets (`runtime.permissions` version 1). `2026.11.15-2` (version 2) sends an approval's whole text, refuses one above 256 KiB, and puts a code on every denial; the app asks for version 2 before "Ask me first" is relied on. Releases `-1` and `-2` of 2026.11.14 reused a layer id for different content; the app matches layers on id and SHA-256, so they update correctly. Since 0.27.0, one-tap DeepSeek sign-in works directly against the built-in harness; `mobile-permission` exposes the permission setting in Harness settings. Installing from **Plugins → Discover** needs `pnpm`, which the runtime does not include |

Tested on x86_64 emulators (API 30, API 34 desktop and API 35) and one Samsung phone. arm64 phones
run the same releases built for `arm64-v8a`.

## UI add-ons (`dsh-ui-sync`)

| DSH Mobile | `dsh-ui-sync` | Notes |
|---|---|---|
| 0.26.0 – 0.27.1 | 0.2.0 – 0.2.1 | Adds per-chat hide, hold menu, chrome-aware inset/layout clearance, and `Details → Show add-ons in this chat` |
| 0.25.0 | 0.2.0 – 0.2.1 | `0.2.0` adds `a11y`, `focus`, `back`, `motion`, `follow-wait`, and `item-store` features; `0.2.1` adds `host/direction` right-to-left mirroring. Through a relay, requires `dsh-relay` 0.5.0 or later |

## Relay

[`dsh-relay`](https://github.com/sorsama/deepseek-harness-relay) is a separate versioned contract.

| DSH Mobile | dsh-relay | Notes |
|---|---|---|
| 0.25.0 – 0.27.1 | 0.5.0+ (for UI add-ons); 0.2.1+ (core chat/API) | Relay 0.5.0+ adds the WebView handoff needed by `dsh-ui-sync` add-ons; earlier relay contracts still serve core RPC, streams, pairing and multipart downloads |
| 0.11.0 – 0.12.2 | 0.2.1 | From 0.11.2 the `Host` header brackets an IPv6 literal; from 0.12.0 `readBytes` answers as multipart, which the relay passes through |
| 0.10.0 – 0.10.1 | 0.2.1 | Pairing payload and mDNS TXT `v: 1` |
| 0.9.1 – 0.9.3 | 0.2.1 | |
| 0.9.0 | 0.2.0 | |
| 0.8.0 | 0.1.1 | |

A relay older than 0.2.0 cannot serve harness ≥ 0.1.2: every proxied call returns 401 without the relay's own harness session. The `dsh-relay` 0.2.1 npm package is a [stale build](https://github.com/sorsama/deepseek-harness-relay/pull/6) that also answers 401; install from source with `dsh plugin --profile web add github:sorsama/deepseek-harness-relay#v0.2.1`. The app reports that 401 as the harness refusing the relay.

Pairing `kind` and `v` are checked and refused, rather than degraded; see [protocol notes](PROTOCOL.md).
0.13.0, 0.14.0 and 0.15.0 retain that relay contract; a live relay run is not yet recorded for any
of them.

## Conformance

The suite skips when no checkout is selected or discoverable. An explicitly selected missing or unbuilt checkout fails. CI builds and tests **two** pinned commits — **`0.2.2-rc.5`** (`9c2670d3bce5275e0d1610272958121af87787bb`, job `harness-conformance`) and **`0.3.0-rc.4`** (`22a53e17f6b4c38096bfa655da76c46f2f9887b3`, job `harness-conformance-030`) — and runs each pass on **both** OkHttp and Ktor (`-Pdsh.transport=ktor`):

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

The conformance suite covers:

- launch-token exchange, browser session cookies, unauthenticated 401 handling, and native HTTPS (`NativeTlsConformanceTest`);
- the `$events` ready frame, transport selection check, and argument names for every endpoint exercised (`HandshakeConformanceTest`, `EndpointCatalogueConformanceTest`);
- the inbox queue and extra streams beyond `$events` and `session/control` (`InboxQueueTest`), plus duplex `terminal/attach` round trips (`TerminalAttachConformanceTest`);
- multipart `readBytes` answers byte for byte and real tool-calling call/result pairing (`ToolResultConformanceTest`);
- agent presets and working-directory projections (`AgentPresetConformanceTest`, `HarnessAlpha2ConformanceTest`);
- automation creation, `schedule/edit` conflict checks (`updatedAt`), history, deletion, plugin manager bundles, and absent late replies (`Harness021ConformanceTest`);
- timed questions that continue after timeout and accept a later answer (`TimedQuestionConformanceTest`);
- Harness settings page discovery, field kinds, revision-fenced writes, and redacted credential slots (`HarnessSettingsConformanceTest`);
- 0.2.2-rc.5+ team mode, `conversationContinuation`, and account notification endpoints (`Harness022Rc5ConformanceTest`).

Timed question ownership and draft behavior also have local regression coverage. See [0.13.0 validation](VALIDATION-0.13.0.md) for tested boundaries.

For the previous baseline, set `DSH_LEGACY_CONFORMANCE=true` alongside `DSH_HARNESS_SRC`;
this skips `Harness021ConformanceTest` and `TimedQuestionConformanceTest` while exercising
existing endpoints. Test definitions are not passing-run evidence; results are recorded
in the validation document.

## Version policy

- The app degrades on shape: unknown events and content pass through. A capability-unavailable
  or missing-method response hides the corresponding control. HTTP 403, authentication errors
  and transport failures remain visible and do not mark the capability unavailable.
- There is no version-shaped branch. Harness 0.1.2 removed `host.describe`, so nothing on the wire says which version is running.
- Baseline changes retain source-derived contract fixtures and run `:conformance` against the pinned source. `tools/capture` can additionally record wire traffic.

## Breaking changes by harness release

See [protocol notes](PROTOCOL.md) for the shapes.

### 0.3.0-rc.4 (and 0.2.3-alpha.3+)

- **Desktop file openers moved.** Native file opening moved from `session/canOpenWorkspacePath` and
  `session/openWorkspacePath` to `desktopFiles/canOpen` and `desktopFiles/open`, returning HTTP 404
  on the old paths. Direct reachability probes ask `desktopFiles/canOpen` first, falling back
  strictly on `capability-unavailable` to `session/canOpenWorkspacePath` and then `session/list`.
- **Default model initialization moved.** After DeepSeek sign-in, `models/initializeDefaultModel`
  replaces `session/initializeDefaultModel`; the app falls back strictly on
  `capability-unavailable`.
- **Web providers list.** `web/listProviders` supplies registered search and fetch providers with
  localized titles and descriptions for the Web search settings page.
- **Custom providers & settings.** Full OpenAI Chat Completions, OpenAI Responses, Anthropic
  Messages, and Google Gemini provider management, subagent `defaultModel`, permission presets, and
  agent preset defaults work alongside `0.2.2-rc.5`.

### 0.2.3-alpha.4

The model catalog moved from `session/modelCatalog` to `models/catalog`; the value is the same and
`session/selectModel` is unchanged. The app asks `models/catalog` first and the old path only when the
host reports the new one missing, so a 0.2.3-alpha.4 host and a 0.2.2 host both fill the model line and
the picker. Checked against an isolated `dsh web` on 0.2.3-alpha.4 and on 0.2.3-alpha.2: each answers 200
to its own path and HTTP 404 to the other. Before this the 0.2.3-alpha.4 host left the chat's model line
shimmering and the picker on "Loading" for as long as the chat was open, while the chat itself worked.

### 0.2.2-rc.2 – rc.5

- **Continue after a failed turn:** `conversationContinuation` projection enables **Retry** via
  `session/prompt` with empty `content: []` and `mode: "queue"`.
- **Subagent interruption & delivery:** `subagents/interruptByUser {childSessionId}` replaces
  `subagents/interruptByParent`; `subagents/prompt` may refuse with `subagent/delivery-unavailable`.
  Subagents carry names (`agent-1`, `reviewer/checker`) resolved by id first and path segment second.
- **Agent Teams:** moved from the experimental bundle into `packages/team/agent-team`; `agentTeam`
  is always published as `{enabled, tasks, failure?}` without `members`.
- **Account notices:** `account/getNotifications` and `account/reportNotificationEvent` replace
  `account/getUnnotifiedBonuses` and `account/ackBonusNotified` (fallback kept for ≤0.2.2-rc.1).
- **Web search billing:** `web-deepseek-api` dropped `baseURL`, `apiKeyEnv`, and `apiKey` in favor
  of `searchBilling` and `fetchBilling` (`auto`, `account`, or `api-key`).

### 0.2.2

Live projections are folded per committed event: one `session/control` `projection` frame carries
`changes:[{key,val}]` for every key the event touched, where through 0.2.1 a frame named a single
`key`/`value`. The app normalizes both, so model selection, permissions, todos, goal, plan, the
inbox queue, subagent catalog and agent preset continue to update live. `session/follow` gained
`activate`, which the app now sends so an opened session is promoted like the web client's follow;
the host never promotes a subagent child this way. `session/page`'s `throughSeq` became optional,
which changes nothing for the app (it still pins the follow cursor).

`session/attachment` now takes the whole durable image reference (`{sessionId, attachment}`
instead of `attachmentId`); the app sends it and keeps the id-only request only as a fallback for a
host that refuses the new form as invalid input.

The schedule management API was replaced: `schedule/update` and `schedule/delete` are gone and both
are one `schedule/edit` (`{id, action, patch?, expectedUpdatedAt?}`), the conflict check compares
`updatedAt` rather than a complete record, `schedule/list` is the host-wide paged list, and catalog
entries carry the destination as `target`, list `involvedSessionIds`, use `active|paused|ended`, and
include `kind:"rrule"` tasks. The app reads all of these; per-session Automations match the delivery
Session or any involved Session, the Inactive filter means "not active", and an RRULE task shows
its rule read-only rather than failing or crashing the editor. A 0.2.1 host keeps its old
`update`/`delete` methods, which this build no longer sends.

The `ask_user_question` intent union is open. 0.2.2 adds `kind:"approval"` (experimental CUA plugin);
the app decodes any unknown intent into an opaque value and renders the question's own options, so a
question batch is never dropped because of a presentation tag.

Child transcripts are opened with a subagent address, not a plain session address:
`{kind:"subagent", parentSessionId, childSessionId, mode}`. 0.2.2 hosts require it and
refuse a plain address with `subagent Sessions require their durable parent address`; the app
opens agent chats this way. A one-shot child is read-only, and a child whose descriptor has not
arrived yet (`unknown`) is read-only only until it does. A continuable child is messageable while
its exact parent Agent is live on the host (`subagents/prompt` answers `subagent/parent-unavailable`
otherwise).

### 0.2.1

New `schedule` management endpoints operate on Host storage records, separate from frozen legacy schedule events. Updates carry the complete observed `expected` record. `pluginManager` supports package operations and active install recovery by request ID. Timed questions use call IDs, claim streams and the durable `userQuestions` projection. A timeout permits continuation and never supplies an answer. Shipped presets remain blocking until the host enables timed mode.

### 0.2.0

Nothing this client uses changed. The new `productAnalytics` Remote is Desktop-only and unused here; scheduler failures now record synthetic error tool results (`ToolOutcomeUnknownError` or `ToolNotStartedError`), which the app folds like other error results.

### 0.1.7

Session format v4 moved tool-result call ids and error flags onto the message. Subagents moved from `subagents/list` to the `subagentCatalog` projection, jobs from `session/control` to `job/list`, and `readAll`/`readRelated` into multipart `readBytes`. Archiving a busy session is refused unless the request asks to stop its work. The app also reads the older 0.1.6 shapes.

### 0.1.3

Session format v2 removed durable assistant deltas and made the live assistant stream opt-in. Error codes became namespaced, commands take `submittedAttachments`, and file uploads were added.

### 0.1.2

`/api` moved to `namespace/method` and one `/api/remote.mux` socket. The `$events` ready frame replaced `host.describe`; answers use `$events/result` with `args`, and history uses `session/follow` plus `session/page`.

Every `/api` call needs a browser-session cookie obtained by exchanging the launch token at `GET /?token=`. A missing session returns 401, while a refused `Host`/`Origin` returns 403; behind a relay, the relay holds the harness session. The loopback-only `PRIVILEGED_METHODS` list was deleted, so a paired device can reach settings and credentials according to the relay's `privilegedMethods` policy.
