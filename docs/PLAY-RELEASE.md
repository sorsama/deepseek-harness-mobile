# Releasing on Google Play

This is the owner's guide to getting DSH Mobile onto Google Play and keeping it there. The GitHub
release (`.github/workflows/release.yml`) is unchanged and still ships the full app. The Play build
is a second distribution of the same code, uploaded by `.github/workflows/play.yml`.

## What the Play build leaves out, and why

The `play` flavor has no in-app updater and no built-in on-device harness. Two rules in Google
Play's Device and Network Abuse policy force that:

- **No updating outside Play.** An app distributed on Google Play may not modify, replace or update
  itself by any method other than Google Play's own update mechanism. The updater downloads and
  installs a new APK from GitHub, so it cannot ship on Play.
- **No downloading executable code.** An app may not download executable code (for example dex,
  JAR or native libraries) from a source other than Google Play. The built-in harness downloads a
  Debian and Node bundle and runs it through proot, so it cannot ship on Play either.

Everything else is the same: pairing, chat, sessions, approvals, the Termux "this phone" mode and a
harness on your own computer. On Play, users connect to a harness on a computer (LAN or relay) or
one they run through Termux. `tools/play/check-play-apk.sh` fails CI if a Play APK ever carries
either feature, and `play.yml` checks the bundle for the proot libraries before it uploads.

The Play build also has the optional tip jar (Play Billing), which the GitHub build does not.

## Store listing: name and wording

- The app name on Play must be **DSH Mobile**.
- Put this line in the short description, and again near the top of the full description:
  **Unofficial client for DeepSeek Harness. Not affiliated with DeepSeek.**
- Do not use the DeepSeek logo or whale anywhere: icon, feature graphic, screenshots, description.
  DeepSeek's Terms of Use (section 6.2) do not allow using their name and marks to suggest an
  official product, and Play's impersonation policy rejects listings that look like another
  developer's app. A listing that says plainly what it is and who it is not passes both.

## One-time setup checklist

1. **Developer account.** Register at play.google.com/console and pay the one-time fee. Verify your
   identity and contact details.
2. **Closed test first.** A new personal developer account must run a closed test with at least 12
   testers who stay opted in for 14 days in a row before Play lets you apply for production access.
   Start this early, since it is the slowest step. (Organization accounts do not have this rule.
   Check the Play Console for the current numbers, since Google changes them.)
3. **Create the app.** Play Console, Create app. Name: DSH Mobile. Default language, "App", "Free".
   The package name is fixed by the first upload: `com.zyphite.dshmobile` (separate from the GitHub
   build's `com.labteto.dshmobile`, so existing GitHub installs keep updating uninterrupted).
4. **Play App Signing.** Let Google generate and hold the app signing key (the default for new
   apps). Play re-signs what you upload with it. Because the Play build uses a different package
   name (`com.zyphite.dshmobile`) and signing key from the GitHub release (`com.labteto.dshmobile`),
   a GitHub install and a Play install cannot update each other — they install side-by-side with
   separate local storage, so a user who switches has to pair again in the Play app (and can
   uninstall the GitHub copy afterward). Say so in the Play description or the README so nobody is
   surprised.
5. **Create an upload key.** This is the key `play.yml` signs the bundle with. It is not the app
   signing key, and Google can reset it if you lose it. Make a new one, not the GitHub release key:

   ```
   keytool -genkeypair -v -keystore play-upload.keystore -alias play-upload \
     -keyalg RSA -keysize 4096 -validity 10000
   ```

   Back the file and both passwords up somewhere safe and offline. Then base64 it for the secret:

   ```
   base64 -w0 play-upload.keystore > play-upload.keystore.b64
   ```

   (On Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("play-upload.keystore"))`.)
6. **First upload by hand.** Play only accepts API uploads to an app that already has a first bundle
   in the Console. Build it yourself:

   ```
   DSH_KEYSTORE=/path/to/play-upload.keystore \
   DSH_KEYSTORE_PASSWORD=... DSH_KEY_ALIAS=play-upload DSH_KEY_PASSWORD=... \
   DSH_VERSION_NAME=0.27.1 \
   ./gradlew :app:bundlePlayRelease
   ```

   The bundle is `app/build/outputs/bundle/playRelease/app-play-release.aab`. Upload it in the
   Console to the Internal testing track (or your closed test) and accept the Play App Signing
   terms. Use a real, final version number, because the versionCode comes from it and can never be
   reused.
7. **Service account for the workflow.** In Google Cloud, create a project (or reuse one), enable
   the Google Play Android Developer API, and create a service account with a JSON key. In Play
   Console, Users and permissions, invite the service account's email and give it release
   permission on the app (Release apps to testing tracks, and Release to production if you want
   that track). It can take some time to take effect.
8. **GitHub secrets and variables.** Repository Settings, Secrets and variables, Actions.

   Secrets:

   | Name | Value |
   |---|---|
   | `PLAY_UPLOAD_KEYSTORE` | the base64 text of the upload keystore |
   | `PLAY_UPLOAD_KEYSTORE_PASSWORD` | its store password |
   | `PLAY_UPLOAD_KEY_ALIAS` | the alias (`play-upload` above) |
   | `PLAY_UPLOAD_KEY_PASSWORD` | the key password |
   | `PLAY_SERVICE_ACCOUNT_JSON` | the whole service account JSON file |

   Variables (both optional):

   | Name | Meaning | Default |
   |---|---|---|
   | `PLAY_TRACK` | track that tag pushes upload to | `internal` |
   | `PLAY_RELEASE_STATUS` | status of that release | `draft` |

   Play only accepts `draft` while the app has never been published. Switch the variable to
   `completed` after the first real release.
9. **Tip jar products.** Play Console, Monetize, In-app products. Create three managed
   products, all consumable, active:
   `tip_small`, `tip_medium`, `tip_large`. Set a price for each (pick your own amounts, and Play
   converts them per country). The IDs must match exactly, since the app looks them up by ID.
   Tip products need a payments profile and a merchant account, which you set up under Setup,
   Payments profile. Tips are optional and give nothing in the app in return, and the store
   description should say so.

Until `PLAY_SERVICE_ACCOUNT_JSON` is set, `play.yml` prints a notice and finishes green without
building, so tag pushes do not turn red before Play is ready. If the service account is set but one
of the four upload-key secrets is missing, the run fails and names the secret.

## How a release goes out

- Push a `v*` tag, the same one that triggers the GitHub release. `play.yml` builds the Play bundle
  and uploads it to the track in `PLAY_TRACK` with the status in `PLAY_RELEASE_STATUS`. It never
  attaches the bundle or the keystore to the run or the release, so nobody can download them.
- Pre-release tags (anything with a `-`, like `v0.26.0-rc.1`) are skipped on purpose. The
  versionCode is worked out from the version without the suffix, so uploading a release candidate
  would use up the final release's code.
- To upload by hand from the Actions tab, run "Google Play" and pick the track and status. Leave
  `version` empty to build the newest stable `v*` tag reachable from the branch or tag you ran it
  on, or type a version like `0.27.1`.
- A draft release still has to be rolled out in the Console (Release, pick the track, review, roll
  out). Use `completed` once you trust the pipeline.

## Play Console declarations

Answer these in App content. They must match the manifest (`app/src/main/AndroidManifest.xml`).

- **Foreground service: `FOREGROUND_SERVICE_SPECIAL_USE`.** Used by `ConnectionService`, the
  keep-connected service. When the user turns on "Keep connected in background" in Settings, it
  holds the live connection to their own DeepSeek Harness open while the app is in the background,
  so replies and approval requests still arrive, and shows an ongoing notification the whole time.
  It runs only while that setting is on and a connection is open. No other foreground service type
  describes this, and `dataSync` is capped at 6 hours a day from Android 15. The manifest carries
  the same text in `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`, which Play reads. In the declaration, a short
  demo video of turning the setting on, leaving the app and seeing the notification is the usual
  evidence.
- **Camera (`CAMERA`).** Only to scan the pairing QR code of a relay, and only when the user taps
  Scan. The permission is requested at that moment. The camera is optional (typing the pairing code
  works), and the image is decoded on the phone and not stored or sent.
- **Microphone (`RECORD_AUDIO`).** Only for dictation in the message box, requested the first time
  the microphone button is tapped. The audio goes to the phone's own speech recognizer (the
  platform `SpeechRecognizer`), which on many phones is Google's service and can send audio to an
  online service run by the phone maker. The app records nothing to disk and does not send audio to
  the harness, the relay or any server of its own. See "Dictation" in `docs/SECURITY.md`.
- **Notifications (`POST_NOTIFICATIONS`).** Reply and approval alerts, and the keep-connected
  notification.
- **Termux (`com.termux.permission.RUN_COMMAND`).** Lets "this phone" mode start and stop a harness
  inside Termux if the user installed it. Declare it if Play asks about unusual permissions, and
  note that it does nothing without Termux.
- **Data safety.** The app has no analytics, no advertising and no crash-reporting SDK. It
  collects nothing for the developer. Two optional network details are worth noting honestly:
  (1) Play Billing handles optional tip purchases through Google Play and gives the app no payment
  details (`BILLING` permission is auto-merged only in `play`), and (2) when the user turns on
  **Also show balance in** (off by default), the app sends an anonymous GET to
  `open.er-api.com` (fallback `cdn.jsdelivr.net`) at most once a day with no headers, cookies, or
  account data. Conversations, files and commands go between the phone and the user's own harness,
  on their computer or phone, either directly on the LAN or through a relay they chose. So when you
  fill the form, the usual honest answer is "no data collected or shared by the app" for the
  developer, with data encrypted in transit (the relay uses TLS) and a way to delete data (it is on
  the user's own harness and in the app's local storage, which uninstalling removes). If you run the
  public relay yourself, that is a server you operate, and you should read the relay's own logging
  before you answer, because the answer can change. Check the relay repo's README.
- **Flavor launcher icons.** The `play` flavor overrides the adaptive launcher icon under
  `app/src/play/res/` so Play and GitHub builds are visually distinct when installed side by side.
  Debug builds append `.debug` and use the label **DSH Mobile Debug**.
- **Privacy policy URL.** Play requires one, even for an app that collects nothing, and the
  microphone, camera and billing make it mandatory in practice. Host a short page (the GitHub Pages
  site or a file in the repo is enough) that says what is in the Data safety bullet above, names the
  speech service and the camera use, and gives a contact email. Put that URL in the store listing
  and in App content.
- **Target audience, content rating, ads.** 18+ developer tool, no ads, no user-generated content
  shared with other users.
- **Target API level.** The app targets `targetSdk = 36` (Android 16) to meet Google Play's
  August 2026 requirement for new apps and updates. `gradle.properties` suppresses AGP 8.7.3's
  unsupported-compileSdk warning until AGP itself is upgraded. Re-test on an Android 16 emulator or
  device (edge-to-edge, notifications, keep-connected foreground service, back gesture, and camera
  / microphone prompts) before submitting.

## When something goes wrong

- **"Version code already used".** Each versionCode can go to Play once. Bump the version (a new
  tag) and upload again.
- **Upload rejected for the signing key.** The bundle must be signed with the upload key you
  registered. If you lost it, request an upload key reset in Play Console, App integrity.
- **403 or "caller does not have permission".** The service account is not on the app yet, or the
  invitation has not taken effect. Check Users and permissions.
- **"Only releases with status draft may be created on draft app".** Set `PLAY_RELEASE_STATUS` to
  `draft` until the app has had its first published release.
- **A policy email about the updater or the harness.** The Play build should not contain either.
  Run `tools/play/check-play-apk.sh` on the play APK and tell whoever changed the seam in
  `app/src/play` and `app/src/github`.
