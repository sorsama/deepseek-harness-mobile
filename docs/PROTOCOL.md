# Protocol notes

What DSH Mobile speaks, in one page. Authoritative shapes live in the harness
repository — `packages/api/*/src/types.ts`,
`packages/api/gateway/src/stream-protocol.ts`, `packages/llm/llm/src/assistant-stream.ts`
and `packages/client/file-upload/src/*` — and this document records the
subset the app implements, against harness **0.2.2-rc.5** through **0.3.0-rc.4**.
New management, settings, account, market, and question surfaces are additive. Where 0.1.7,
0.2.2 or 0.3.0 changed a shape the app still reads the older one too;
[0.12.0 contract additions](#0120-contract-additions-harness-017) lists the 0.1.x transitions.

## 0.27.0 contract changes (harness 0.3.0-rc.4)

- **Desktop file-opener moves and direct reachability probe.** Harness 0.2.3-alpha.3 moved native
  file opening from `session/canOpenWorkspacePath` and `session/openWorkspacePath` to
  `desktopFiles/canOpen` and `desktopFiles/open`. `desktopFiles/open` takes
  `{request: {path, action?, application?}}` (a verified host path without `sessionId`), and
  `desktopFiles/canOpen` takes empty args and answers `boolean`. The app asks `desktopFiles/canOpen`
  first, falling back strictly on `capability-unavailable` (HTTP 404 or absent-method gateway
  codes) to `session/canOpenWorkspacePath` and then `session/list` for minimal profiles without
  workspace file openers, without masking 401/403, transport, or non-harness answers.
- **Default model initialization after DeepSeek sign-in.** After completing DeepSeek account
  sign-in, the app calls `models/initializeDefaultModel` (empty args; Harness 0.2.3-alpha.4 and
  later), falling back strictly on `capability-unavailable` to `session/initializeDefaultModel`
  (Harness 0.2.2 and older), so the harness selects the first available `deepseek-account` model
  when no provider API key is configured.
- **Web search and fetch providers.** `web/listProviders` (empty args) answers
  `{search: WebProviderInfo[], fetch: WebProviderInfo[]}`, where each item carries
  `{id, title?, description?}` (`description` may be a plain string or a locale map such as
  `{"en": "...", "zh": "..."}`) for the Web search settings page.
- **Custom provider and settings parity.** The Models editor uses `settings/mutate` (path ops
  `{op: "set", path, value}` / `{op: "unset", path}`, CAS on `expectedRevision`), `credentials/*`,
  and `llm/discoverModels` (which also carries optional `inputModalities` per discovered model)
  for custom OpenAI Chat Completions, OpenAI Responses, Anthropic Messages, and Google Gemini
  providers, including capacities, modalities, reasoning efforts, retry policy, and native/keyless
  auth. `settings/replace` (`{ns, section, expectedRevision}`) and `settings/openSettingsDocument`
  are also implemented on `DshApiClient`. The Harness settings UI supports `subagent`
  `defaultModel`, `permission` / `mobile-permission`, `agent-preset-registry`, and nested object /
  nullable union fields in auto-generated plugin pages.

## 0.2.3 contract changes (harness 0.2.3-alpha.4)

- The model catalog moved off the Session controller to a Model controller. `models/catalog`
  answers there with the shape `session/modelCatalog` had (`default`, `routableProviders`,
  `groups`, `failures`), and `session/modelCatalog` is gone: the gateway claims no route for
  it, so the carrier answers HTTP 404. The app asks `models/catalog` first and
  `session/modelCatalog` only when the host reports the new one missing (a 404, or
  `gateway/invocation-unavailable` and `gateway/definition-unavailable` in an envelope). A 401,
  a 403, a transport failure, an unreadable value and the host's own refusal are returned as
  they came; none of them means the method is absent. `session/selectModel` and the
  `modelSelection` projection are unchanged.

## 0.26.0 contract changes (harness 0.2.2-rc.5)

Harness 0.2.2-rc.2 through rc.5 (`dsh-v0.2.2-rc.5`, `9c2670d`) keep everything below and change
these. The app never asks a harness for its version: each change is told apart by the shape of an
answer or by a call that is not there (HTTP 404, read as `capability-unavailable`), so a harness on
0.2.2-rc.1 or older keeps working as before.

- **Continue after a failed turn.** A new session projection, `conversationContinuation`, is the
  `seq` of the failed `turn/end` the reader may ask the model to pick up from, or null. The harness
  sets it only for a turn the reader started that failed in a way worth repeating as it is (a rate
  limit, a server or transport fault, a timeout, an empty or cut-off reply) and clears it when the
  next turn starts. The request is `session/prompt` with `content: []` and `mode: "queue"`; the
  harness records it as a `user/message` with empty content and `source.kind: "retry"`, and answers
  `session/agent-busy` when there is nothing to continue any more. The app shows **Retry** on
  that failure row only while nothing is running, nothing is queued and the session is not a
  subagent's, and it draws no bubble for the empty message, in the transcript or in the queue. An
  older harness publishes no such projection and refuses an empty prompt with `gateway/bad-request`;
  the app never sends one there.
- **Stopping a subagent** is `subagents/interruptByUser {childSessionId}`. It replaces
  `subagents/interruptByParent {parentSessionId, childSessionId, mode}`, which the app still sends
  when the first call is not there.
- **A child can refuse a message for a second reason.** `subagents/prompt` answers
  `subagent/delivery-unavailable` when the child cannot be resumed right now (its tree is at the
  subagent limit), next to `subagent/parent-unavailable`. Both are shown as "cannot be delivered
  now" with the draft kept.
- **Subagents have names.** A `subagentCatalog` entry carries `name` (`agent-1`, or the name the
  parent gave it), and a `subagent` tool call's receipt names the child by name, or by a slash path
  for a child started deeper in the tree (`reviewer/checker`), where it used to carry the child's
  session id. The app resolves a receipt against the calling session's catalog by id first and by
  the last path segment second.
- **Agent Teams are a mode of every session** (`packages/team/agent-team`; the experimental bundle
  is gone). `agentTeam` is always published and is now `{enabled, tasks, failure?}`. There is no
  `members` list: the team is the session's subagents, which the catalog already names. A task
  names its owner by session id (`ownerId`), with the agent path as `ownerName`. A new log-only
  event, `team/mode {enabled}`, records the switch. The app reads `enabled: false` as "no team",
  builds the roster from the catalog and matches owners by id. See
  [Agent Teams](#agent-teams-experimental-harness-021-rc2).
- **Account notices.** `account/getUnnotifiedBonuses` and `account/ackBonusNotified` are gone.
  `account/getNotifications {client}` answers `{nextPollAfterSeconds, notifications:[{id, createdAt,
  displayUntil?, title, body, actions:[{label, style, target:{type: dismiss | app_route, name?}}]}]}`
  or null while signed out, and `account/reportNotificationEvent {id, event: displayed | cta_clicked
  | dismissed, client}` answers whether the server recorded it. The app asks the new call first and
  the bonus calls only when it is not there. The account calls are now served by
  `packages/credentials/deepseek-account` under the same names.
- **The Search API has no key or endpoint of its own to edit.** The `web-deepseek-api` settings
  namespace lost `baseURL`, `apiKeyEnv` and `apiKey`, and gained `searchBilling` and `fetchBilling`
  (`auto`, `account` or `api-key`), which choose the DeepSeek credential each call is sent with.
  `web.searchProvider` and `web.fetchProvider` may be unset, which means the harness picks by the
  model in use. The Web search page draws whichever fields the namespace's schema has, and offers
  its key control for the Search API only when the schema still names a key.

Not read by the app yet: terminal ownership and takeover (`origin`, `control`),
`workspaceFiles/search`, and `agentTeams/setEnabled`. (`web/listProviders` is read since 0.27.0.)

## 0.18.0 contract changes (harness 0.2.2-rc.1)

Harness 0.2.2 keeps the 0.2.1-rc.2 baseline below for the shapes the app still reads, and changes
these:

- `session/control` folds projections per committed event: one `projection` frame now carries
  `{sessionId, seq, changes:[{key, val}]}` for every key that event touched, where through 0.2.1 a
  frame named a single `key`/`value`. The app normalizes the old shape to a one-element `changes`
  list. The control baseline is unchanged.
- `session/attachment` takes the whole durable image reference: `{sessionId, attachment:
  ImageAttachmentRef}`, verified by the host against its stored copy. The id-only request is kept as
  a fallback for older hosts only when the host refuses the new form as invalid input.
- `session/page`'s `throughSeq` is optional (omission selects the observed log end) and
  `session/follow` gained `activate`; the app still pins `throughSeq` and sends `activate:true` so an
  opened session is promoted as the web client's follow does. A subagent child is never promoted.
- `schedule/update` and `schedule/delete` are gone. Both are one `schedule/edit` request:
  `{id, action:"update"|"delete", patch?:{title?,prompt?,timing?,target?,active?},
  expectedUpdatedAt?}`. A successful update answers the catalog entry, a delete `{id,deleted:true}`,
  and a miss/conflict `{id,code}`; the conflict check compares `expectedUpdatedAt` rather than the
  complete record. `schedule/list` is host-wide and paged (`{active?,limit?,offset?}` →
  `{items,shown,total,limit,offset}`), `schedule/history` takes `{id,limit,before?}`, and
  `schedule/catalog` entries carry `target:{kind,sessionId?,create?}`, `involvedSessionIds`,
  `status:"active"|"paused"|"ended"` (0.2.1 sent `"inactive"`), `createdAt?`, `updatedAt?` and
  `kind:"rrule"` (`{rrule}`) tasks. The app reads the delivery Session as `target.sessionId`, treats
  non-active as inactive and displays an RRULE read-only.
- The `ask_user_question` intent union is open: `{kind:"plan-review",approve}` gained
  `{kind:"approval",approve,reject,always?,subject?,display?}` (the experimental CUA plugin). An
  intent changes presentation only, so the app keeps an unknown kind as an `Other` value and renders
  the question's own options rather than failing the batch; the answer encoding is unchanged.

## 0.17.0 contract changes (harness 0.2.1-rc.2)

Pinned source commit: `687f282e8625c6b8d11ff58211a90524be2e4317`.

- The terminal is one duplex stream. `terminal/attach` takes `{agentId, id}` and replaces
  `terminal/follow`, `terminal/write` and `terminal/resize`, which rc.2 no longer serves.
  The downlink carries `snapshot` (with `writable` and an optional
  `inputWindow{maxBytes,frameOverheadBytes}`), `output`, `state` (with `writable`) and
  `ack{sequence, refusal?}`. Input and resizes go up the same stream as mux `item`
  messages, `{type:"write",sequence,data}` and `{type:"resize",sequence,cols,rows}`,
  numbered from 1 per attachment. Encoded frames in flight stay within the snapshot's
  window and `maxBufferedBytes`, or the host fails the stream with
  `gateway/uplink-overflow`. Acks arrive in order and release that room.
  `TerminalInputLedger` keeps this bookkeeping. A host without `terminal/attach` gets
  the older follow-and-call terminal.
- The mux client sends `{type:"item",streamId,value}` and `{type:"end",streamId}` as well as
  `open` and `cancel`. Only the terminal writes into a stream.
- `job/registered` and `job/settled` are logged for every background job. The fold drops
  them; the tool card and the Details jobs list already show both facts.
- `workspace/follow` may send `{type:"replace",value:WorkspaceBaseline}` mid-generation.
  The app applies it as a fresh baseline.
- With hot reload, `pluginManager/installBundle` refuses a package that is already
  installed (`already-installed`). An update removes the old bundle and installs the new
  one, keeping the requested enabled state, as the web client does.

## 0.16.0 contract additions (harness 0.2.1-alpha.2)

Pinned source commit: `d743267388641bc76f17c45ce8b4c231aed1d32c`.

- `session/projections` takes `{request:{sessionId}}` and can return null,
  a sequenced `{kind,asOfSeq,values}` block, or unsequenced
  `{kind:"migration-required",values}` hints. Migration hints are never live cuts.
- Session summaries carry optional `formatStatus`; cached list projection watermarks
  cannot override a live preset. Fork requests explicitly set `allowMigration:false`;
  `session/migration-required` directs the user to open the original session first.
- `workingDirectory` projects the current directory after a `working-directory/change`.
  Chat tool paths and session details use it; the list retains the original project.
- `subagentCatalog` supports `external` runs, which have no local transcript or prompt target.
- Official plugin bundles expose `official`, `availability`, and `installTarget`.
  Catalog installs use that target, `saveExact:true` except for `link:` sources, and
  preserve the requested enabled state through build approval and recovery.
- Optional `cotTranslation/limits` metadata gates explicit reasoning translation through
  `cotTranslation/translate`. Requests identify session, provider and target language;
  fragments respect the host's UTF-16 cap. The original remains available.
- Native HTTPS uses the existing verified TLS transport, token exchange and cookie path.
  See [host setup](../harness/README.md).

The alpha.1 fixture remains historical regression coverage; alpha.2 examples live in
`core/src/test/resources/protocol/d743267.json`.

## Envelopes

All JSON. `rpcId` is a UUID minted by the initiator and echoed.

### Client → server (HTTP POST)

`POST /api/<namespace>/<method>` — every unary call. There is one form now;
the flat `POST /api/<method>` vocabulary (`session.list`, `host.describe`, …)
and `POST /api/respond` are both gone.

`{"args": …}` is the **payload**, not the body, and the envelope's `method` must
equal the path.

```json
{"type":"client-request","rpcId":"<uuid>","method":"commands/list",
 "payload":{"args":{"agentId":"<sessionId>"}}}
```

Args are a named object whose keys are the **host method's own parameter names**,
matched exactly — a missing key is refused as readily as an unexpected one. Two
consequences worth stating, because neither is a naming convention this client
chose:

- A parameter whose type is a lookup (an `Agent`) is named `<key>Id` on the wire,
  which is why a session-addressed method takes `agentId`.
- Several calls take flat arguments rather than a request object:
  `settings/update` takes `{ns, patch, expectedRevision}`, `credentials/set`
  takes `{ref, value}`, `agentPresets/copy` takes `{from, id, name?}`,
  `commands/execute` takes `{agentId, line, submittedAttachments}`. And
  `session/list`'s sole argument is genuinely named `_request` — the host method
  ignores it, but the wire name is the parameter identifier verbatim.

Key matching is only the first of two checks. An endpoint whose sole argument is
`request` then decodes that object against a strict codec, which refuses a
missing required field *after* the args themselves passed — and says so
differently: `wire field "request" failed boundary validation`, under code
`gateway/input-invalid` (a bare `internal` through 0.1.2). Both prompt
endpoints turn on a field this client did not always send: `session/prompt` and
`subagents/prompt` require a `requestId`, minted by the sender, one fresh id per
human message, which the host persists on the message the prompt is accepted as.
Omit it and every send fails while every other call still works.

The namespaces this app uses: `session`, `models`, `workspace`, `workspaceFiles`,
`directoryPicker`, `desktopFiles`, `settings`, `credentials`, `llm`, `web`, `account`, `skills`,
`subagents`, `agentPresets`, `permissionPresets`, `goals`, `commands`, `fileReferences`,
`pluginInventory`, `pluginManager`, `pluginMarket`, `fileUploads`, `schedule`, `userQuestions`,
`job`, `terminal`, `messageFeedback`, `sessionReferenceResolver`, `cotTranslation`, and
`$events`.

### Complete unary RPC index

Grouped by namespace (as called by `DshApiClient`, `Harness021Api`, `MarketApi`, and
`ReasoningTranslation`):

| Namespace | Methods |
|---|---|
| `session` | `list`, `search`, `create`, `page`, `modelCatalog` (fallback <0.2.3-alpha.4), `initializeDefaultModel` (fallback <0.2.3-alpha.4), `selectModel`, `rename`, `fork`, `projections`, `prompt`, `attachment`, `updateQueue`, `cancel`, `canOpenWorkspacePath` (fallback <0.2.3-alpha.3), `openWorkspacePath` (fallback <0.2.3-alpha.3) |
| `models` | `catalog`, `initializeDefaultModel` |
| `workspace` | `create`, `rename`, `delete`, `insertBefore`, `insertSessionBefore`, `archiveSession`, `unarchiveSession`, `pinSession`, `unpinSession` |
| `workspaceFiles` | `list`, `stat`, `read`, `readBytes` (multipart on 0.1.7+), `readRelated` (0.1.6 fallback), `readAll` (0.1.6 fallback) |
| `directoryPicker` | `pick`, `list`, `createDirectory` |
| `desktopFiles` | `canOpen`, `open` |
| `settings` | `describe`, `openSettingsDocument`, `update`, `replace`, `mutate` |
| `credentials` | `describe`, `set`, `unset` |
| `llm` | `listProviders`, `listConfigurableProviders`, `discoverModels` |
| `web` | `listProviders` |
| `account` | `getState`, `getProfile`, `getBalance`, `getNotifications`, `reportNotificationEvent`, `getUnnotifiedBonuses` (fallback ≤0.2.2-rc.1), `ackBonusNotified` (fallback ≤0.2.2-rc.1), `startSignIn`, `cancelSignIn`, `signOut`, `hasRunningAccountTasks` |
| `skills` | `list` |
| `subagents` | `list` (fallback <0.1.7), `prompt`, `interruptByUser`, `interruptByParent` (fallback <0.2.2-rc.2) |
| `agentPresets` | `list`, `select`, `read` |
| `permissionPresets` | `catalog` |
| `goals` | `create`, `edit`, `pause`, `resume`, `complete`, `clear` |
| `commands` | `list`, `execute` |
| `fileReferences` | `list` |
| `sessionReferenceResolver` | `candidates` |
| `fileUploads` | `upload` (base64 fallback when `/api/session/uploadFileBinary` returns 404) |
| `job` | `kill` |
| `terminal` | `environment`, `shells`, `list`, `create`, `write` (<0.2.1-alpha.3), `resize` (<0.2.1-alpha.3), `rename`, `close` |
| `messageFeedback` | `list`, `put`, `delete` |
| `schedule` | `catalog`, `edit`, `list`, `history` |
| `userQuestions` | `answer` |
| `pluginInventory` | `list` |
| `pluginManager` | `listBundles`, `listPlugins`, `registries`, `inspect`, `installBundle`, `waitForInstall`, `cancelInstall`, `setBundleEnabled`, `setPluginEnabled`, `removeBundle` |
| `pluginMarket` | `listIndexes`, `search`, `setIndexes` |
| `cotTranslation` | `limits`, `translate` |
| `$events` | `result` |

A path no gateway claims answers **404**; the `Host`/`Origin` fence answers
**403**; a caller with no browser session gets **401**. None of the three is a
broken connection, so the client maps them to `capability-unavailable`,
`forbidden` and `unauthenticated` and either hides the feature or asks the user
to pair, rather than reporting a transport failure.

### Models and API keys

The Models screen (`sharedUi/.../models/`) reads and writes model providers the way the
harness's own Models page does (`packages/client/ui-settings-models`, 0.2.2-rc.1):

- **Read:** `llm/listProviders` (live routes), `llm/listConfigurableProviders` (the
  directory, with `defaultBaseURL`, `baseURLEnv`, `nativeAuth` and `error` since 0.2.1),
  `settings/describe` (the namespace each provider is configured in), then one
  `credentials/describe` over the key references, at most 64 per call. A profile names its
  key with `apiKeyEnv`; one that names none uses `<ROUTE>_API_KEY`. The account route is
  listed only while the model catalog (`models/catalog`, or `session/modelCatalog` on a harness before 0.2.3-alpha.4) has models for it.
- **Write:** profile fields as `settings/mutate` path ops fenced on the namespace
  `expectedRevision` (`settings/conflict` when stale), then `credentials/set {ref, value}`.
  Removing a key is `credentials/unset {ref}`; removing an added provider unsets its key
  first, then its profile path.
- **Check:** `llm/discoverModels {settingsNs, request}` is registered only by the pi-ai
  family. The app sends it without `provider`, so the harness asks the endpoint rather than
  answering from its own catalog, and offers it only for a profile with a base URL and a
  protocol. DeepSeek has no check.
- **Turn failures** that send people to the screen are read from the `turn/end` error
  code only, never its message: `MISSING_CREDENTIAL`, `INVALID_CREDENTIAL`,
  `ACCOUNT_SIGN_IN_REQUIRED`, `NO_ADAPTER`.

The key crosses the wire in `credentials/set` (and in a check's `apiKey`) and nowhere else;
the app keeps no copy.

### DeepSeek account sign-in

The Account page (Harness settings) drives the `account` namespace
(`packages/api/account-controller`, harness 0.2.1-rc.2; `packages/credentials/deepseek-account`
from 0.2.2-rc.2, which also replaced the two bonus calls below with `getNotifications` and
`reportNotificationEvent`, see the 0.2.2-rc.5 changes at the top). The harness keeps the token in its own
credential store; no call returns it.

- **Read:** `account/getState {}` answers `{status: signed-out | credential-stored, links, attempt}`.
  The harness keeps the latest attempt after it ends, so `attempt.phase` (`initializing`,
  `waiting-browser`, `exchanging`, `committing`, `succeeded`, `cancelled`, `expired`, `failed`) is
  progress only for the first four; a signed-in harness still carries a `succeeded` attempt. Only a
  `waiting-browser` attempt has `authorizeUrl`, a one-time link. A failed attempt has `errorCode`
  (`no-response`, `network`, `protocol`, `storage`). `getProfile {client}`, `getBalance {client}` and
  `getUnnotifiedBonuses {client}` answer null while signed out; `ackBonusNotified {accountId, orderId,
  client}` answers false when the account changed. `client` is `{version, locale, timezoneOffsetSeconds}`.
- **Start:** `startSignIn {client, callbackOrigin, loginSource}` answers at once with an `initializing`
  attempt, or joins the one that runs. The harness never opens a browser. The client does, with
  `authorizeUrl`, and the sign-in ends when the browser is redirected to
  `<callbackOrigin>/oauth/callback`, a route the harness serves on its own web server for the length
  of the attempt (10 minutes at most). The harness accepts only `http://localhost`, `http://127.0.0.1`
  or `http://[::1]` with an explicit port as `callbackOrigin`; anything else is
  `gateway/internal` with `account: protocol`. So the browser that approves the sign-in must reach
  the harness at its own loopback address: the app starts a sign-in only for a harness reached on
  this phone's loopback (the built-in one, Termux, `adb reverse`), and for any other tells the person
  to sign in on the harness computer.
- **Finish:** there is no event for it. The official client follows the `account/watch` stream; the
  app asks `account/getState` again, every 0.5 to 2 seconds while an attempt runs, and at once when it
  comes back to the front. `deepseek-account/session-expired` arrives on `$events` when the harness
  drops a sign-in DeepSeek rejected.
- **Cancel and sign out:** `cancelSignIn {attemptId}` (a stale id changes nothing) and
  `signOut {client}`, which keeps API keys and stops tasks running on the account;
  `hasRunningAccountTasks {}` says whether any do.
- **No account service:** a harness with its account plugin switched off still exports the calls and
  answers `gateway/service-unavailable`; an older one answers `gateway/invocation-unavailable`.
  Either hides the page.

### Error codes

Every business code is namespaced since 0.1.3, `<service>/<fault>`. The ones
this client reads:

| Code | Was (0.1.2) | Meaning |
|---|---|---|
| `session/attachment-invalid` | `attachment-error` | a prompt's or command's attachments were refused; `details.reason` names the bound (`IMAGE_TOO_LARGE`, `FILE_NOT_STAGED`, `SUBAGENT_FILE_UNSUPPORTED`, …) |
| `session/agent-busy` | `agent-busy` | the agent cannot take the request now |
| `workspace/session-active` | (0.1.7) | archive refused: the session still has work running; `details.activity` names it |
| `job/not-found` | (0.1.7) | `job/kill` found no row under that id; the client treats it as already gone |
| `session/not-found` | `session-not-found` | no such session |
| `gateway/arguments-invalid` | `internal` | the args object did not match the descriptor |
| `gateway/input-invalid` | `internal` | a `request` object failed its codec |
| `gateway/bad-request`, `gateway/internal`, `gateway/cancelled` | `internal` | the gateway's own failures |

The four the client mints itself — `capability-unavailable`, `unauthenticated`,
`forbidden`, `internal` — describe the carrier and are unchanged.

`commands/execute` is the **only** command write path. `session/prompt` does not
inspect its content — a leading-slash prompt reaches the model as ordinary user
text — so the client adjudicates the draft against `commands/list` before sending
and only calls `session/prompt` when the line names no registered command. That
miss is load-bearing: a `/name` line the catalog does not claim is how a *skill*
is invoked, and the host's pre-step boundary resolves it. The remote answers with
no `value` when the line parses to no command; since the codec folds an absent
value into `{}`, the discriminator is the presence of `commandId`.

Its argument shape is fixed:

```json
{"args":{"agentId","line","submittedAttachments":[
  {"type":"image","mediaType":"image/png","data":"<base64>","name":"a.png"},
  {"type":"file","receiptId":"<from an upload>"}]}}
```

`submittedAttachments` is required, empty or not — it was `images` through
0.1.2, and 0.1.3 renamed it when files joined, so the two releases refuse each
other's key. A non-empty batch is only accepted by a command whose
`commands/list` descriptor declares `input.attachments` (`input.images` through
0.1.2) — `/goal` and `/plan`, nothing else. The executor enforces that, not the
composer, but the client refuses first so the draft and the attachments survive
a refusal. Sub-command grammar stays with the host: `/plan off` and `/goal
pause` answer with an ordinary error result rather than being adjudicated here.

`session/prompt` answers `{accepted: true}` and nothing else. Through 0.11.4 this
document described a `command` slot on that response, and `unknown-command` /
`command-error` codes, as dead schema the host never populates; in the current
types there is no such slot and there are no such codes.

### Files (no envelope on the way up)

Since 0.1.3 any file can accompany a prompt or a command. The bytes never ride
either: they are **staged first**, and the message cites a receipt.

```
POST /api/session/uploadFileBinary?sessionId=<id>&name=<display name>
Content-Type: application/octet-stream
<bytes>
```

The route is a fetch route rather than a Remote, so it answers HTTP 200 with a
**bare** result — `{"ok":true,"value":{"receiptId","file":{attachmentId,name,bytes}}}`
or `{"ok":false,"error":{code,message,details}}` — and not a `server-response`
envelope. Carrier misuse is a plain status: 415 for any other content type, 400
without `sessionId`, 405 for any method but POST. A chunked body is accepted, so
a provider that will not say a file's size costs only the progress display.

The same receipt is minted by the `fileUploads/upload` Remote from canonical
base64 (`{"args":{"agentId","request":{"data","name?"}}}`), which is what the
client falls back to — for files up to 20 MB — when the route answers 404: a
deployment that composes no file-upload service, or a relay that does not
proxy the path.

A receipt is scoped to the session that uploaded it and spent by the one prompt
or command that cites it; the host retires it when it observes the accepted
message. Citing a receipt from another session, or one already spent, is refused
as `session/attachment-invalid` with reason `FILE_NOT_STAGED`. A subagent
follow-up refuses files outright (`SUBAGENT_FILE_UNSUPPORTED`).

The stored file is verbatim — no normalization, unlike images — and appears in
the log as a content block:

```json
{"type":"file","attachment":{"attachmentId":"sha256:…","name":"notes.txt","bytes":42}}
```

There is no read-back route for a file; the bytes are for the agent's own file
tools, and the client renders the block as a name-and-size chip.

### Answers that carry bytes (multipart)

From harness 0.1.7 a Remote whose result holds raw bytes is answered as
`multipart/form-data` rather than JSON. Today that is `workspaceFiles/readBytes`
(and `officeToPdf/render`, which this client does not call). The `metadata` part is
the ordinary envelope with `null` wherever a byte array sat, plus a list saying
which part fills it; each array rides in its own `bytes-N` part:

```
Content-Type: multipart/form-data; boundary=…
--…  name="bytes-0"; filename="blob"   <raw bytes>
--…  name="metadata"
{"type":"server-response","rpcId":"…","result":{"ok":true,"value":{…,"data":null}},
 "attachments":[{"path":["data"],"codec":"bytes","part":"bytes-0"}]}
```

A failure is still a JSON envelope. `RpcMultipart` (`core/.../wire/`) splits the
body; the transport hands it over undecoded whenever the `Content-Type` is
multipart.

### Downloads (no envelope)

`GET /api/session.export?sessionId=<id>[&includeDescendants=true]` streams the
session-log ZIP as an attachment (`Content-Disposition: attachment;
filename="dsh-session-<id>.zip"`). It is answered directly, not through an RPC.

### Server → client

Unary response (HTTP 200):

```json
{"type":"server-response","rpcId":"<same>","result":{"ok":true,"value":{}}}
{"type":"server-response","rpcId":"<same>","result":{"ok":false,"error":{"code":"session/agent-busy","message":"...","details":{}}}}
```

### Answering a question request

Pending requests arrive as **waterfall** frames on `$events` (below) and are
settled through the Gateway's own unary endpoint, `POST /api/$events/result`:

```json
{"type":"client-request","rpcId":"<uuid>","method":"$events/result","payload":{"args":{
  "clientId":"<from the ready frame>","eventId":"<from the waterfall frame>",
  "outcome":{"kind":"result","value":{"answers":[…]}}}}}
```

The `args` wrapper is not optional here either: the Gateway reads this endpoint
as an ordinary Remote, and a bare `{clientId, eventId, outcome}` payload is
refused with `gateway/internal` — *Remote event result requires exactly one
plain-object args field*. The app posted it bare through 0.11.2, which failed
every question answer and every approval on the wire.

`clientId` binds the reply to the current connection generation and `eventId` to
one pending request; the host refuses a reply carrying a retired generation,
which is what stops an answer typed before a reconnect from resolving a request
the host has already replayed. There is no separate approval id any more — the
`eventId` is the correlation.

`outcome.kind` is one of `next` (decline, and let the host's own later listeners
try), `result` (claim it), or `rejected` (fail it). The three are different
decisions, not degrees of one.

The value is the event's own return type: an approval answers a bare outcome
string (`allowed-once` | `rejected`), a question answers the answer object.
`custom` rides the **answer item**, not the batch:

```json
{"answers":[
  {"id":"approach","selected":["Rewrite (Recommended)"]},
  {"id":"notes","selected":[],"custom":"ship it on Friday"}]}
```

The payload is parsed with a schema that **strips** undeclared keys rather than
rejecting them, so a misplaced field does not fail — it vanishes, and the answer
is accepted without it. Then every clause below must hold, or the whole batch
is refused with the wait still open and the tool call still blocked. (Through
0.11.4 this document named that refusal `bad-response`. No such code exists in
the harness at the pinned baseline or at current master — only in two archived
design notes — so the client must read the refusal as "refused", not match a
string.):

- one answer per question, **in request order**; the host pairs them by position
  and compares each `id`, so a partial or reordered batch is refused;
- no duplicate labels, and every label must be one the question itself offered
  (a question with no options can carry no selection);
- `custom` omitted when there is none — a present-but-blank one is a refusal;
- on a **single-select** question, `custom` and a non-empty `selected` are
  mutually exclusive, and `selected` may carry at most one label;
- a skipped question is still answered, with `selected: []` and no `custom`.

Dismissing the request is a rejection, not an answer:

```json
{"outcome":{"kind":"rejected","error":{
  "name":"UserQuestionError","code":"cancelled",
  "message":"the user closed this question request"}}}
```

Answering every item with an empty selection is *not* a dismissal: it is a valid
answer, and the model reads it as no preference. Nor is `next` a dismissal — it
delegates to the host's own remaining listeners rather than ending the request.

A failed `$events/result` fails the whole connection generation upstream, and the
host replays the pending event on the next one. The client therefore keeps **no**
retry queue for these: retrying would answer the same question twice.

### Streams (one WebSocket, bidirectional)

`/api/remote.mux` carries every server-initiated stream as an independently
cancellable **logical stream**. It replaces `/api/events.mux` and
`/api/events.host`, and unlike them it is written to — a client that sends
nothing receives nothing.

Client → host:

```json
{"type":"open","streamId":"1","endpoint":"session/follow","payload":{"args":{…}}}
{"type":"cancel","streamId":"1"}
```

Host → client:

```json
{"type":"item","streamId":"1","value":{…}}
{"type":"error","streamId":"1","error":{"code":"…","message":"…","details":{}}}
{"type":"end","streamId":"1"}
```

The host sends RFC 6455 Ping every `websocketHeartbeatIntervalMs` — **2000 ms**
by default (`packages/api/gateway/src/index.ts`), and the shipped web
composition does not override it — and the platform answers Pong at the protocol
layer, so idle liveness needs no application frame. The host terminates a socket
that misses two pongs in a row, so a dead link is dropped about six seconds in.
OkHttp answers every ping, so a healthy one never sees that. This document said
30s through 0.11.4; a ping every two seconds is a materially different fact for a
phone's radio, and it is the host's, not something this client can tune.

The streams this app opens:

| Endpoint | Opens with | Carries |
|---|---|---|
| `$events` | `ready` | host notifications and pending waterfalls |
| `session/control` | complete `baseline` | projections for every live session (one `changes:[{key,val}]` frame per committed event from 0.2.2; one `key`/`value` frame through 0.2.1), and queue and jobs from a 0.1.6 host |
| `session/follow` | complete `snapshot` (+ `assistantStream` baseline) | one session's journal, and the reply being written |
| `workspace/follow` | complete `baseline` | the workspace registry, its archive set and (0.1.7) its pin set |
| `job/list` | `{type:"rows",jobs}` | the open session's background jobs, whole-set on every change (0.1.7) |
| `job/follow` | `opened` | one job's retained output, then its settled state (0.1.7; opened from the Jobs card) |
| `workspaceFiles/changes` | `{kind:"ready"}` | invalidations for one open preview's file (0.1.7 takes a `path`) |
| `terminal/attach` | `snapshot` | duplex terminal stream (0.2.1-alpha.3+); downlink carries `snapshot`/`output`/`state`/`ack`, uplink carries `write`/`resize` items |
| `userQuestions/attachWait` | claim state | live claim and remaining countdown for a timed `ask_user_question` call |

**`$events`** is the connection's liveness source, opened unconditionally rather
than on demand. Its four frame kinds:

```json
{"type":"ready","clientId":"…","host":{"home":"/home/you"}}
{"type":"emit","event":"api-session/status","args":["<sessionId>",false]}
{"type":"waterfall","event":"approval/request","eventId":"…","agentId":"…","request":{…}}
{"type":"cancel","eventId":"…"}
```

`ready` must be first — every later answer is bound to the `clientId` it carries,
so a generation that never saw one has nothing to reply with. `emit` arguments
are **positional** (the host forwards the listener's own argument list), and an
`emit` is **never replayed** after a disconnect: state whose correctness depends
on recovery must come from a query or a stream baseline instead. A `cancel`
withdraws a delivered waterfall — another client answered first, or the host's
caller gave up.

A `cancel` never reaches the client whose answer settled the request. The host
drops the answering delivery and *then* cancels the ones that remain, so the one
client that learns nothing is the one that acted; asking again is no help either,
because a second answer to a settled event is early-returned `ok:true` rather
than refused. A client's own receipt is therefore the only signal it will ever
get that its card is done, and it has to take the card away on that alone —
keeping `cancel` for foreign answers and host-side cancellations. Through 0.11.3
the app waited for the frame instead, and every answered, dismissed or skipped
question card stuck on "Submitting…" until the app was force-stopped.

**`session/follow`** takes `{address, maxMessages?, assistantStream?}` and opens
with one complete snapshot, then yields durable events and — when the follower
opted in — the live assistant frames:

```json
{"type":"snapshot","header":{"version":2,"id":"…","createdAt":…,"isSeeded":false},
 "cursor":42,"records":[…],"hasMore":true,"projections":{…},
 "assistantStream":{"revision":7,"activeAttempt":{…}}}
{"type":"event","event":{"type":"turn/end","seq":43,"time":…,"data":{…}}}
{"type":"assistant-stream","frame":{"type":"chunk","attemptId":"…","revision":8,"index":0,"time":…,"chunk":{…}}}
```

Every reconnect sends another **complete** snapshot; there is no `afterSeq` and
no way to resume mid-stream. Following does not resume a stopped agent — the host
publishes a cold session's prepared snapshot immediately and promotes it in the
background — so opening a transcript is an observation, not an execution.

**`session/page`** is the unary half, and it **requires** `throughSeq`, which
comes from the matching follow generation's opening `cursor`. That pins the page
to the same log cut the live tail started from, which is what lets the two be
joined without a gap; `-1` denotes an empty log, and `beforeSeq` selects an older
page before that cut rather than replacing the cursor. There is no way to read
history without following first.

### History records

`records` (in a page or a follow snapshot) are plain events:

```json
{"type":"event","event":{"type":"turn/end","seq":4,"time":5,"data":{…},"ignorable":true}}
```

Through 0.1.2 a record could also be a packed `chunks` run of assistant deltas,
carrying the run's first `seq` and the inter-row time gaps. Session format v2 has
nothing to pack — the deltas are not durable events any more (below) — so a 0.1.3
or later host never sends one. This client still *reads* the packed class and
expands it back into one `assistant/chunk` per member: read as a single event a
run swallows the sequence numbers of everything after its first, and the hole
that leaves reads as a gapped journal.
An `ignorable: true` marks an informational event a reader that does not
recognise its `type` may skip. The harness writes every `plugin:<owner>/<record>`
record that way (the translator's `plugin:translator/request` and
`plugin:translator/result` are the common ones). This client keeps such a record
in the journal and lists it in Trajectory, but draws no transcript row for it.
An unknown `type` without the marker is a required event and still renders as a
passthrough row. History pages, follow snapshots and live entries all carry the
flag through to the fold.

### Session format V3: attempts and settlements

0.1.3 removed `assistant/chunk` from the durable log. A model attempt settles as
**one** event:

- `assistant/message` — `{turn, step, message, stream, usage?, interrupted?}`
  when the attempt produced a surface message. `stream` is the exact compact
  raw stream (below); the assembled `message` is what a transcript reads.
- `assistant/attempt` — `{turn, step, stream}`, new and log-only, when it did
  not: a retried provider failure, a cancellation before any text, a stream
  error. It carries no message and the client shows nothing for it.

The compact stream is lossless: a run of consecutive same-block deltas becomes
one record carrying the fragments and the inter-chunk time gaps, and every other
chunk is kept verbatim.

```json
[{"type":"text-chunks","time0":1000,"index":0,"dt":[5,-2],"texts":["Hel","lo"," there"]},
 {"type":"reasoning-chunks","time0":…,"index":0,"dt":[…],"texts":[…]},
 {"type":"tool-call-chunks","time0":…,"index":1,"dt":[…],"id":"call-1","name":"bash","args":[…]},
 {"type":"chunk","time":…,"chunk":{"type":"finish","reason":{"kind":"stop"}}}]
```

Member `k` of a run lands at `time0` plus the first `k` gaps (a gap may be
negative — the host's wall clock can step backwards). `name` on a tool-call run
is present only when every member agreed. The client expands this
(`core/session/AssistantStream.kt`) in exactly one place: the reconnect
baseline.

### The assistant stream

A follower that sent `assistantStream: true` receives the reply as it is
written, as process-local frames that are never logged, never replayed and
never paged:

```json
{"type":"start","attemptId":"s1:3","revision":7,"startedAfterSeq":41,"turn":2,"step":1}
{"type":"chunk","attemptId":"s1:3","revision":8,"index":0,"time":…,"chunk":{"type":"text-delta","index":0,"text":"Hel"}}
{"type":"end","attemptId":"s1:3","revision":9,"index":1,"outcome":{"kind":"committed","eventType":"assistant/message","seq":42}}
```

`chunk` carries the very shape `assistant/chunk` used to. Frames are dense:
`revision` counts every frame the host emitted (a `start` at revision 1 opens a
fresh agent lifecycle), `index` is the chunk's position in its attempt, and the
`end` carries the count it closes. `end.outcome` is `{kind:"committed",
eventType, seq}` naming the durable settlement, or `{kind:"abandoned"}` when no
durable event will follow.

The opening snapshot's `assistantStream` baseline is `{revision, activeAttempt?}`
where `activeAttempt` is `{attemptId, startedAfterSeq, turn, step, nextIndex,
stream}` — the compact prefix an attempt caught mid-stream had accumulated at the
cut, with `nextIndex` the position the next live chunk will carry. The host
forwards only frames after the cut, so the baseline and the tail join without
overlap. A host that predates the feature omits the key.

What the client does (`core/session/AssistantLiveState.kt`): keeps the one open
attempt's chunks, folds them **after** the durable window as a single
provisional message marked `streaming`, and retires the attempt the moment its
settlement lands on the event path — an `assistant/message` appended to the
surface, or an `assistant/attempt`, for the same turn and step, logged after
`startedAfterSeq`. A hole in `index` or an `end` whose count disagrees drops the
preview and nothing else: the settlement arrives regardless. This is a
simplification of the web client's `ClientAssistantStream`, which stages the
settlement until the `end` frame so the two swap atomically and reopens the
stream on a fault.

## Session projections

Several facts the UI needs never arrive as an RPC result — they are pushed as
`projection` frames on `session/control` and repeated in the `session/follow`
snapshot. The two baselines are produced independently, so neither is
authoritative on its own: the client keeps whichever carries the higher
watermark.

A `projection` frame's shape changed in harness 0.2.2. Through 0.2.1 every
frame named one unit: `{type:"projection",sessionId,key,value,seq}`. From 0.2.2
the host folds projections per committed event and one frame names every key
that event changed: `{type:"projection",sessionId,seq,changes:[{key,val}]}`.
The client normalizes the old single-key shape to a one-element `changes` list,
so both generations share one apply path.

| Key | Carries |
|---|---|
| `permissions` | `{options:[{value,name,description?}], currentValue}` — the preset picker, read-only; the write side is `/permission <value>` |
| `sessionStats` | `{turns, steps, llmMs, toolMs, ttftMs, ttftSteps, decodeMs, decodeTokens}` — `ttftMs` is a **sum** over `ttftSteps`, and throughput must be derived from `decodeTokens / decodeMs` |
| `tokenUsage` | `{uncachedInputTokens, outputTokens, cacheReadTokens, cacheWriteTokens}` |
| `contextPressure` / `contextBreakdown` | context-window occupancy, and what fills it |
| `imageLimits` | `{maxImageBytes, maxImagesPerMessage, maxMessageImageBytes, maxImagePixels, maxImageDimension, mediaTypes}` — the host's own attachment bounds, all of them enforced before upload; `maxImageDimension` is a per-side cap added in harness 0.1.0-rc.8, and 0.1.1-rc.2 raised every shipped bound (20MB per image, 200MB per message, 64M pixels, 8192px per side). Files have no published bound; the host refuses on upload |
| `modelSelection` | `{lastUsed, next}` — this session's durable model choice. The catalog lives at `models/catalog` (from harness 0.2.3-alpha.4; `session/modelCatalog` before it) and describes the *host generation*, so the per-session selection lives here. `next` wins when present |
| `goal`, `todos`, `plan`, `title`, `sessionListMetadata` | the docks and list metadata |
| `inbox` | `{"next-turn": [UserMessage], "next-step": [UserMessage]}` — the agent's pending input, and the queue dock's source since current master deleted `session/control`'s `queues` map and its `queue` frame. Placement is the client's to derive: next-turn is `queued`, next-step is `steering` from a `user` source and `context` otherwise |
| `agentPreset` | `string \| null` — the preset this session runs |
| `subagentCatalog` | `[{id, createdAt, mode: one-shot\|continuable\|unknown, label?}]` — the direct children, and since 0.1.7 the **only** source of them (`subagents/list` is gone). Activity is not in it: a child's running state is its own session row's `running` and `api-session/status` |
| `subagentTiming`, `subagent` | a child's active-turn duration, and a descriptor-backed child's identity |
| `turnOutline`, `schedule` | new in 0.1.2–0.1.3; carried but not yet read by this client |
| `agentTeam` | Agent Teams: `{members, tasks, failure?}` on every session once the bundle is on (through 0.2.2-rc.1), `{enabled, tasks, failure?}` on every session from 0.2.2-rc.2; read only on a Lead. See [Agent Teams](#agent-teams-experimental-harness-021-rc2) |

`turnBoundary` is **not** on this list, though 0.11.4 said it was: it is declared
in `SessionProjectionStateMap` only, which is host-side fold state, so it never
crosses the wire.

An absent key means the harness composes no such service; clients hide the
control rather than showing a dead one.

## Image attachments are normalized on ingest

Since harness 0.1.1-rc.2 the host re-encodes stored images down to its own
working size after admitting them, so the durable reference
(`{attachmentId, mediaType, bytes, width, height, name?, originalDimensions?}`)
describes the **stored** image, not the upload: `mediaType` may differ from what
the client sent, `attachmentId` is the digest of the normalized bytes, and an
animated GIF flattens to one frame. When scaling occurred, `originalDimensions`
carries the upload's pixel size. Byte-identical passthrough happens only for a
clean single-frame image already inside the normalization bounds. The client
treats `attachmentId` as opaque and renders what `session/attachment` returns,
so nothing here needs a branch — but nothing may assume the ref echoes the
upload either. Files, by contrast, are stored verbatim.

## Handshake & liveness

Connect = the `/api/remote.mux` socket opens (3 s budget) **and** the `$events`
stream yields its `ready` frame (5 s). That frame is the readiness signal
`host.describe` used to be: it proves the host installed its incremental
listeners before answering, so no baseline read can race them.

On loss: exponential backoff (500 ms × 2, cap 10 s, jitter), then a fresh
generation — new socket, new `$events`, new complete baselines from
`session/control` and `workspace/follow`, and a new complete snapshot (with its
assistant baseline) for whatever session is open. Ending `$events`, cleanly or
not, ends the generation.

## Authentication

Every `/api` request, the mux upgrade, the file-upload route and the
session-log download require a signed browser-session cookie. `GET
/?token=<launch token>` exchanges the token the harness prints at startup for
that cookie; the token is rejected on `/api` paths and in an `Authorization`
header.

**401** = no browser session. **403** = the `Host`/`Origin` fence refused where
the request came from; the app sends no `Origin`. The two need opposite remedies
and the app reports them separately (see `docs/COMPATIBILITY.md`).

Behind a relay the phone sends no harness cookie: the relay holds the harness
session and injects it upstream.

## Relay

`dsh-relay` is a harness plugin, not a different protocol. It terminates TLS,
authenticates, and forwards to the same loopback harness — so the envelopes, the
method set, the mux and the 3-second handshake budget are unchanged. Three things
differ on the wire.

From harness 0.1.2 the relay also has to hold a **harness** browser session and
inject it upstream. It strips the client's own `Cookie` before forwarding (that
header belongs to the relay's session, not the harness's), so without one every
proxied request is answered 401. The phone never carries the harness cookie
across the network.

**1. Every request carries a credential.**

```
Authorization: Bearer <token>
```

On `POST /api/*`, on `GET /api/session.export`, on `POST
/api/session/uploadFileBinary`, and on the `/api/remote.mux` **upgrade**. The
upgrade is the one that bites: it has no later request to carry a credential, a
relay refuses it at the handshake, and the loop can only report that as a stream
that would not open. Whether a relay proxies the upload route at all is the
relay's business; a 404 there sends the app to the `fileUploads/upload` Remote.

**2. TLS is pinned, not merely verified.**

`https://` itself is nothing new — the app has spoken it since 0.7.0, for a
harness behind a reverse proxy, where an ordinary CA decides. A relay is the
other way round. When the pairing payload carries a `fingerprint`, the app pins
it: SHA-256 over
the leaf certificate's DER SubjectPublicKeyInfo, base64 — byte-for-byte what the
relay publishes. Pinning replaces CA validation rather than following it
(`core/wire/RelayTls.kt`), because the relay's default posture is a self-signed
certificate the platform store would reject before a pin was ever consulted.

The relay mints a **new key** whenever the addresses its certificate covers
change, so a harness machine that moves networks rotates the pin. The app
reports that as a changed certificate, never as a transport failure, and never
falls back to CA validation.

**3. Pairing, once.**

Two calls outside `/api`, neither of which is forwarded upstream:

| Call | Auth | Answer |
|---|---|---|
| `GET /relay/health` | none | `{"service":"dsh-relay","ok":true}` |
| `POST /relay/pair` | none | `{deviceId, token, expiresAt, fingerprint?}`, or 403 `{"error":"pairing-failed"}` |

The claim body is `{"code","name"}` and **must** be sent with
`Content-Type: application/json`; without it the relay answers with an HTML page
rather than a token. It must go to the payload's `url` — the plain-HTTP
compatibility listener serves no relay route but `/relay/health`.

Neither call follows redirects. Relay 0.1.1 registers `/relay` on the harness's
own web server and redirects it to the relay's listener, so `/relay/health` is
also how the app resolves *where* a relay is: a 3xx naming the same path is the
harness pointing at it. Reading that answer rather than chasing it is what keeps
the recorded origin right — the target carries a different scheme and port, and
a 302 rewrites a POST into a GET, which would deliver the claim as a page view.

The QR payload is a single UTF-8 JSON object. `v` and `kind` are always present;
`plainUrl` and `fingerprint` are not. The app refuses any `kind` other than
`dsh-relay-pair` and any `v` above 1 — the one place it is strict rather than
lenient, because acting on a payload hands over a credential.

```json
{"v":1,"kind":"dsh-relay-pair","url":"https://192.168.1.5:3443",
 "plainUrl":"http://192.168.1.5:3444","fingerprint":"<base64 SPKI>",
 "code":"48213977","expiresAt":1755500000000}
```

### Status codes behind a relay

A relay answers **403, never 401**, for every unauthorized case of its own —
missing, expired, revoked, an untrusted `Host`, a cross-site marker, or a
privileged method that credential may not reach.

A 401 reaching the app from behind a relay therefore did not come from the relay:
it is the *harness* refusing the relay's own upstream request for want of a
browser session, forwarded verbatim. The app says so — the harness refused the
relay — and does not offer to pair again: the device token was accepted to get
that far, and a new one would change nothing. The fix is on the relay's computer
(see `docs/COMPATIBILITY.md`).

| Code | Meaning | What the app does |
|---|---|---|
| 401 | the harness has no browser session (forwarded from upstream) | Stops the loop and says the harness refused the relay. Pairing again is not offered — the fault is on the relay's computer |
| 403 | no usable credential | Stops the loop and says "pair again". No backoff — there is nothing to wait for. |
| 404 | path not proxied, or the harness lacks the capability | Existing `capability-unavailable` handling |
| 429 | rate limited or locked out | Backs off for `Retry-After`, defaulting to 60s when the header is absent — older relays omitted it on the lockout paths |
| 502 | the harness behind the relay is not answering | Existing reconnect handling |

403 is ambiguous with the harness's own `Host` fence, and no header on a rejected
upgrade disambiguates it. The app decides from what it already knows: an address
it holds a device token for reads 403 as "pair again", any other address reads it
as the trust fence. A 401 from a direct (non-relay) address is unambiguous — the
harness accepted where the request came from and has no session for this client —
and routes to the launch-token exchange instead.

### Discovery

The relay advertises `_dsh._tcp` over mDNS with TXT records `v=1`,
`relay=dsh-relay`, `tls=self-signed|files|off`, `plain=<port>` and
`pin=<base64 SPKI>`. The service port is the primary listener's. Nothing depends
on it: relay mode browses first and falls back to knocking 3443 and 3444 across
the phone's own /24.


## 0.11.0 contract additions

- Event envelopes retain structured `surfaceOp`, `sourceEventSeqs`, and `ignorable`.
  V3 replacement ranges refer to positions in the surviving model surface. Replacement
  copies do not duplicate or erase the human's append-origin transcript. The raw journal
  and its timing/metadata remain available in Trajectory, including system messages,
  request-series/context updates and image-offload records.
- `permissionPresets/catalog` returns `{options}` separately from the session's
  `{currentValue}` selection. Reconnect and `permission-presets/catalog-changed` invalidate
  the catalog. Auto review is offered only if present in those options.
- `agentPresets/list` no longer requires `hasDocument`; `modeSelectionEnabled` controls
  the composer preset switch. `subagents/prompt` includes `delivery: queue | steer`.
  Child transcripts open their own `session/follow` address and assistant baseline. That address
  must be a subagent address — parent and child session ids plus mode — not a plain session address.
- `workspace/unarchiveSession` takes `{request:{sessionId}}` and returns
  `{archivedSessionIds}`.
  `workspace/follow` reconnects with `{type:"baseline",value:{items,archivedSessionIds}}`;
  subsequent upsert/order/archive frames remain incremental.
- `workspaceFiles/list|stat|read|readBytes|readAll|readRelated|changes` use the flat
  lookup argument `workspaceFileScopeId`, plus `path` and the declared range or
  `relativePath`. A cold/child session ID resolves its own stored workspace header.
  `read` is line-paged; bytes use base64. Versions invalidate cached previews. The
  Android text preview retains at most 4 Mi characters per tab and binary reads at
  most the host cap or 32 MiB. Oversized pages report an error rather than truncating.
- `terminal/environment|shells|create|attach|rename|close` use `agentId`;
  `terminal/list` uses `sessionId`. Before 0.2.1-alpha.3, `terminal/follow|write|resize`
  took the same `agentId` plus an `attachmentId`, and the controller was named on
  `WebTerminalInfo.controllerId`.
  Every attachment begins with a complete snapshot, then monotonically sequenced output.
  Authentication and RPC stay in Kotlin. Bundled xterm receives rendering data and
  emits only input, resize, and readiness messages through its local bridge.
- `messageFeedback/list|put|delete` take `{request:...}` and return a nested business
  `{ok,value|error}` inside the successful RPC envelope. Creation sends an explicit
  JSON `ifVersion:null`; a conflict returns the current item. Failed submissions keep
  the entered note. Feedback never goes through `session/prompt`.

HTML/SVG previews disable JavaScript, file/content access, external network loads, and
navigation; they have no native bridge. Related assets are fetched by Kotlin through
`workspaceFiles/readBytes` with `options.baseFile` (`readRelated` on a 0.1.6 host) with
bounded size and timeout. Files the app cannot draw retain the path, retry, a hex dump of their
first bytes (a `readBytes` window of 16 KB), and a save-a-copy action that streams the file from
`readBytes` in 256 KB windows. Files over the preview caps (32 MB as bytes, 4 MB as text) are not an
error: the preview says so and offers the same save.

Photo picking uses `GetMultipleContents("image/*")`. URI reads, bounds decoding and
thumbnail decoding run sequentially off the main thread. The image admission ledger
includes staged and newly accepted images, excluding file receipts. Valid results are
staged together in picker order and sent in one prompt. Drafts and asynchronous work
belong to a `(host, session)` composer for the lifetime of the app process.

## 0.12.0 contract additions (harness 0.1.7)

Harness 0.1.7 writes session format v4 and moved several endpoints. Each item also says
what the app does with a 0.1.6 host, which it still serves. The app decides by what the
host answers; it never checks a version.

- **`tool/result` (format v4).** The message is tool-role, and the call id and error flag
  sit on it rather than on a wrapper block:
  `{role:"tool", source:{kind:"tool",callId}, toolCallId, isError?, content:[…body…]}`.
  Format v3 nested the body in `content:[{type:"tool-result", toolCallId, isError?,
  content:[…]}]`. The fold reads both and always hands the body itself to the tool card.
  A fork cut mid-turn closes each open call with a synthetic failed result
  (`ToolNotStartedError`), which pairs like any other.
- **`developer/message` (new durable type).** `{turn, step, headerSeq?, message:{role:
  "developer", source:{kind:"tool-registry"}, content:[{type:"tool-addition"|
  "tool-removal", toolName}]}}`: the agent's tool set changed. It is a surface message and
  renders as a context row naming the tools.
- **Message sources.** `{kind:"plugin", plugin:X}` became `{kind:X}` (`goal`,
  `runtime-context`, `compact-checkpoint`, …). Injected context is still "anything but
  `user`", so nothing changed in how those render.
- **`turn/end`** gains `reason.kind: "forked"`. The transcript draws only the kinds it has
  words for; others no longer cost an empty row.
- **Subagents.** `subagents/list` is removed (a plain-text 404). The list comes from the
  `subagentCatalog` projection; on a host without that projection the app still calls
  `subagents/list`.
- **Jobs.** `session/control` no longer carries `jobs` or `jobs` frames. The app opens
  `job/list` with `{request:{sessionId}}` for the open session; a host that refuses it
  keeps feeding the card from `session/control`. With `job/list` present the card can
  stop a job (`job/kill`, `{request:{sessionId, jobId}}` → `{outcome: requested |
  already-finished}`) and follow one (`job/follow`, `{request:{jobId, sessionId?, from?}}`
  → `opened{job, from}`, `output{chunks[{at, text, channel?, gapBefore?}], next, lossy?}`,
  `status{job}`). `JobView` gains `progress` and `owner`.
- **Files.** `readAll` and `readRelated` are gone. `readBytes` takes
  `{workspaceFileScopeId, path, options:{range?, baseFile?}}`: no `range` reads the whole
  file under the host's cap, and `baseFile` resolves a relative `path` from that file's
  directory. It answers as multipart (above). A 0.1.6 host refuses `options` with
  `gateway/arguments-invalid`, and the client repeats the read as `readAll`, `readRelated`
  or `readBytes{range}` and decodes base64. `workspaceFiles/changes` watches one target
  per stream (`{workspaceFileScopeId, path}`) and opens with `{kind:"ready"}`; the app
  opens one per preview tab and falls back to the path-less form when refused.
- **Archive.** `workspace/archiveSession` refuses a session with running work as
  `workspace/session-active {sessionId, activity:[{kind, items?}]}`. The app names the
  work and, if the person agrees, archives again with `stopActivity: true`. The flag is
  omitted otherwise, which a 0.1.6 host requires.
- **Pins.** `workspace/pinSession` / `unpinSession` (`{request:{sessionId}}` →
  `{pinnedSessionIds}`), plus `pinnedSessionIds` on the `workspace/follow` baseline and a
  `{type:"pinned"}` frame. A baseline without the key means the host has no pinning, and
  the drawer offers none.
- **Approvals.** `approval/request` may carry `displayReason: {en, zh, …}`, a localized
  presentation of `reason` (Auto review denials, sandbox escalation). The card shows the
  reader's language, then English, then `reason`.
- **Presets.** The roster is `{presets:[{id, isDefault, name?, description?, broken?}]}`:
  `trust`, `authorable` and `modeSelectionEnabled` are gone, and `agentPresets/copy`,
  `deletePreset` and the `settings/*AgentPresetDirectory` pair were removed.
- **Also changed, nothing to do.** `session/fork`'s `atSeq` is now an exact inclusive cut
  (`session/fork-unavailable` for a seq that does not exist); `session/selectModel` may
  answer `session/model-unavailable`; session-list projection hints carry
  `kind: cached | sequenced`; the mux accepts a socket only once the host is ready, so a
  socket opened too early is dropped once and the connection loop reconnects; the token
  exchange redirects to `./` instead of `/`, and the client does not follow it anyway.

## 0.13.0 additions (Harness 0.2.1)

The baseline is `0.2.1-alpha.1`, commit
`5badb15009ae1756c3afe0ae0cef1faafc290ccc`, matching `DshCore`. The source-derived
fixture is `core/src/test/resources/protocol/5badb15.json`; `4878cda.json` remains
for the earlier contract. See [validation status](VALIDATION-0.13.0.md) for run results.

- Routes resolve relative to the configured proxy root, including token exchange, RPC, uploads, downloads and the mux. Host identity includes scheme and root path.
- `schedule/catalog`, `list`, `history`, `update`, `delete` use `{request: ...}` except the argument-free catalog. Timing selectors retain explicit IANA zones and ISO weekdays. Updates echo a complete storage record in `expected`; catalog-only fields are removed. Creation stages a chat draft. (0.2.2 replaces `update`/`delete` with `schedule/edit` and changes the catalog/list shapes — see [0.18.0](#0180-contract-changes-harness-022-rc1).)
- `pluginManager/listBundles`, `listPlugins`, `registries`, `inspect`, `installBundle`, `waitForInstall`, `cancelInstall`, `setBundleEnabled`, `setPluginEnabled`, `removeBundle` use the host method parameter names. Bundle toggles use `name`, entry toggles use `id`. Installation defaults to disabled in the manager UI. Actual installed version and application outcome are shown separately. Script approvals name the listed packages explicitly. An absent recovery receipt is unknown, not success. Install IDs persist across process restart; install and recovery requests have no ordinary RPC read timeout.
- A question request may carry `wait: {callId, timed?}`. Timed requests attach `userQuestions/attachWait` using `agentId` and `callId`, then count the opening `remainingMs` locally. Focus pauses; edits and Take time hold. Closing hides the card. Expiry rejects with `UserQuestionError/ASK_TIMED_OUT` and releases the claim. The projection decides continuation and settlement. `userQuestions/answer` submits later answers; inbox provenance marks queued replies. Requests without `wait` retain the legacy blocking flow.
- Composer references retain UTF-16 spans, type, target and canonical mention text locally. Submission still uses ordinary text content. File candidates use the file-reference grammar; session candidates supply their canonical mention. Editing through a reference dissolves its metadata. Composer text and references, and question answer drafts, persist in local preferences across app restarts. They are scoped by host and session; questions additionally use call ID. Attachment bytes and upload state are not part of this persisted draft record.
- YAML frontmatter is decoded with safe constructors and explicit size, nesting and alias bounds. Invalid headers remain visible. Partial JSON argument extraction is display-only and cannot create an executable tool request.

## Agent Teams (experimental, harness 0.2.1-rc.2)

Shipped as the optional bundle `@deepseek-ai/dsh-experimental-agent-team-profile`, offered switched
off in the plugin manager (`OPTIONAL_BUNDLES` in `packages/boot/app-boot/src/profile.ts`). It adds the
Team service (`agent-team`), nine model tools (`tool-agent-team`) and the web panel
(`client-ui-agent-team`), and disables the ordinary `subagent`, `subagent_fork` and global child
controls. Sources: `packages/experimental/agent-team/src/{projection,types,task-view,roster}.ts`.

**There is no Team RPC.** The service registers one session projection and nothing on the remote
API; teammates, messages and tasks are created and changed only by the agents' tools. The official
web panel is read-only (roster, task board, open a teammate), and so is the app's.

`agentTeam` is a wire projection (`teamProjectionDefinition`), so it arrives like any other key:
in the `session/follow` snapshot and in `session/control` `projection` frames. Every session
carries one once the bundle is on (each root is the implicit Lead of a team whose id is its session
id); a host without the bundle publishes no such key, and the app shows nothing. The value:

```json
{"members":[{"id":"<leadSessionId>","name":"lead","role":"lead","phase":"active"},
            {"id":"<childSessionId>","name":"reviewer","role":"teammate","phase":"provisioning|active|failed","error?":"…"}],
 "tasks":[{"id":"task-1","revision":2,"subject":"…","description":"…","status":"pending|in_progress|completed",
           "blockedBy":["task-0"],"writeScopes":["src/web"],"ownerName?":"reviewer","ready":false,
           "writeScopeWarnings":["write scopes overlap with task-3"]}],
 "failure?":"<why a persisted team record was rejected>"}
```

- The Lead is always the first member, named `lead`. Teammate names are permanent and never reused;
  a teammate whose creation failed stays on the roster as `failed` with its `error`.
- `phase` is durable lifecycle only. Whether a member is working right now is its own session's
  running state (`api-session/status`), exactly as for any subagent.
- Deleted tasks are omitted. `ready` is the host's: pending and every `blockedBy` task completed (a
  deleted blocker never completes). `ownerName` is `lead` or a teammate name; there is no owner id.
- `writeScopeWarnings` are advisory English sentences of the form `write scopes overlap with <taskId>`;
  the app recognises that form to say it in the reader's language and shows anything else as sent.
- `failure` is terminal for the projection: the host keeps publishing the last valid roster and
  tasks beside it.
- The view carries no description, model or message history. A teammate is a continuable child of
  the Lead (`roster.ts` starts it through `subagents.startActivation` with `label: description`), so
  it is listed in the Lead's `subagentCatalog` with its job as the label. The app reads the job
  from there and opens the teammate's conversation the way it opens any continuable child:
  `session/follow` with the subagent address `{parentSessionId, childSessionId, mode:"continuable"}`,
  follow-ups through `subagents/prompt` and Stop through `subagents/interruptByParent`
  (`subagents/interruptByUser` from 0.2.2-rc.2). A follow-up sent this way is an ordinary child
  prompt, not a Team peer message, as on the web.

From harness 0.2.2-rc.2 the feature is `packages/team/agent-team`, a mode any root session can be
switched into, and the projection is `{enabled, tasks, failure?}`:

- `enabled: false` is an ordinary session, and the app shows no Team chip for it.
- There is no `members` list and no `lead` name. The roster is the Lead plus the named entries of
  its `subagentCatalog`; whether one is working is its own session's running state, as before.
- A task has `ownerId` (a session id; the Lead's own id for the Lead) and `ownerName` (the owner's
  agent path, `reviewer` or `reviewer/checker`). The app matches a task to a member by `ownerId`,
  and falls back to the name for the older shape.
- `team/mode {enabled}` in the session log records the switch. It draws nothing in the transcript.
- `agentTeams/setEnabled` switches the mode from a client. The app does not call it; the view stays
  read-only.

The app shows the Team chip only on a Lead session (a child's own `agentTeam` describes an empty
team it would lead, and the web panel reads the Lead's instead). Live updates come with the
projection frames; there is nothing to poll.

## Plugin markets (`pluginMarket/*`, harness 0.2.x+)

Served by the harness's optional custom plugin markets bundle (`packages/boot/plugin-market`). The
harness fetches, validates and caches every index; the phone never fetches market indexes directly.
A host without the bundle answers `capability-unavailable`, hiding the Discover tab.

- `pluginMarket/listIndexes {}` — returns the configured index sources.
- `pluginMarket/search` — queries one page of plugins from `url` with search query, category,
  labels, `offset`, `limit`, optional `fetchedAt`, and `refresh`. Responses are parsed and capped
  by `core/market/MarketParse.kt`; malformed answers produce `plugin-market/malformed`.
- `pluginMarket/setIndexes {urls: string[]}` — replaces the configured index list in display order.

Installing a discovered plugin goes through `pluginManager/inspect` and
`pluginManager/installBundle` with the same confirmation flow as manual installs.

## Desktop UI add-on bridge (`dsh-ui-sync`, protocol v1)

When the harness composes the `dsh-ui-sync` companion plugin (detected by the `ui-sync` namespace
in `settings/describe`), DSH Mobile loads the harness web client in a transparent WebView overlay
over the chat (`core/uisync/UiSyncProtocol.kt`, `app/.../ui/addons/`).

- **Activation:** `window.__DSH_UI_SYNC_HOST__ = 'phone';` is injected before any page script.
- **Transport:** JSON strings `{ "v": 1, "type": ..., ... }` posted via
  `window.DshUiSyncNative.postMessage(json)`. Page messages are capped at 512 KiB; hit-rect and
  dialog lists are capped at 256 entries; feature lists at 64. Unknown types and versions are
  dropped leniently.
- **Page → app (`ui-sync/*`):** `ready` (`version`, `protocol`, `mode == "phone"`, `viewport`,
  `dpr`, `settings`, `features[]`), `items`, `hit-rects` (CSS pixels relative to viewport),
  `session`, `focus` (`editable`, `itemId`; editable only counts when owned by a lifted item),
  `dialogs` (`items[]`), `ack` (`requestId`, `ok`, `error`, `result.handled`), and `error`.
- **App → page (`host/*`):** `hello`, `insets` (physical CSS pixels, clamped ≥ 0), `theme`
  (`dark`/`light`), `follow-session`, `set-target` (`both`/`phone`/`desktop`/`off`), `back`,
  `motion` (`reduce`), `blur`, and `direction` (`rtl`/`ltr`, companion 0.2.1+).
- **Features announced in `ui-sync/ready.features`:** `a11y`, `focus`, `back`, `motion`,
  `follow-wait`, `item-store`, `direction`.
- **Placements:** `overlay`, `input-left`, `input-right`, `header-actions` (null for
  desktop-only slots).
- **Relay support:** requires `dsh-relay` `0.5.0+` for the authenticated WebView session handoff.
