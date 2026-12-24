package com.labteto.dshmobile.connection

import com.labteto.dshmobile.core.rates.BalanceCurrency

/** Read endpoint-specific history first, retaining the pre-prefix key as an upgrade fallback. */
internal fun HostConfig.rememberedSession(saved: Map<String, String>): String? =
    saved[baseUrl] ?: saved["$host:$port"]

/** App-level persisted settings (DataStore). */
data class AppSettings(
    val autoConnectLast: Boolean = true,
    val autoConnectLan: Boolean = false,
    val autoConnectLoopback: Boolean = true,
    /**
     * In "this phone" mode, start the harness in Termux when the app opens and finds it down.
     *
     * Off by default and only ever acted on after the Termux permission has been granted from a
     * tap: an app that fires commands into Termux on launch, before anyone asked it to, is the
     * behaviour the permission exists to prevent.
     */
    val autoStartLoopbackHarness: Boolean = false,
    /** In "this phone" mode, start the built-in harness when the app opens and finds it stopped. Off by default. */
    val autoStartBuiltInHarness: Boolean = false,
    /** Relay mode's counterpart to [autoConnectLan]: connect to a paired relay that mDNS finds. */
    val autoConnectRelay: Boolean = false,
    val keepConnectedInBackground: Boolean = false,
    val notifyTurnComplete: Boolean = true,
    val notifyGoal: Boolean = true,
    val notifyNeedsAction: Boolean = true,
    /**
     * Which way the user chose to reach a harness: `loopback`, `lan` or `relay`.
     *
     * Not a detected value. The paths have different trust models — a harness on this device,
     * an unauthenticated LAN harness, a credentialed relay — and auto-connect never crosses
     * between them, so the app connects only the way that was actually picked. Defaults to `lan`
     * so an install that predates relay support comes back where it was; a fresh install with
     * Termux on the phone is started on `loopback` once, by [HostsStore.setConnectModeIfUnset].
     */
    val connectMode: String = ConnectMode.LAN,
    val themePreference: String = "system", // light | dark | system

    /**
     * Which accent the customizable theme paints with. A key, not a colour: the accent has a dark
     * and a light ramp (see `AccentPalette`), and storing the resolved ARGB would freeze one scheme's
     * value into the other's. Unknown keys fall back to the Ink blue default.
     */
    val themeAccent: String = "ink",
    /**
     * The user's own accent colour as `#RRGGBB`, the colour that was *picked* — the dark and light
     * ramps are derived from it at read time (see `deriveAccentRamp`), never stored. It applies
     * only while [themeAccent] is `custom`, and is kept when a preset is chosen so the Custom
     * swatch still shows it. Absent or unparseable means no custom colour; the theme then falls
     * back to the preset named by [themeAccent], or Ink.
     */
    val themeCustomAccent: String? = null,
    /** True-black canvas for OLED panels. Only consulted in the dark scheme. */
    val amoledBlack: Boolean = false,
    /** Whether festive composer effects are switched on. Off by default. */
    val seasonalThemeEnabled: Boolean = false,
    /** Which festival is used when [seasonalThemeEnabled] is on (`winter|halloween|lunar_new_year`). */
    val seasonalTheme: String = "winter",
    /** App-level text size multiplier key (`compact|default|large|larger`), on top of the system scale. */
    val fontSize: String = "default",
    /** Touch feedback for controls and decisions. */
    val hapticsEnabled: Boolean = true,
    /** How hard the haptic effects hit: `light`, `normal` or `strong`. Unknown keys read as normal. */
    val hapticStrength: String = "normal",
    val localeOverride: String? = null, // null = system
    val knownPorts: List<Int> = listOf(3080),
    /**
     * Whether to ask GitHub for the latest release on start.
     *
     * The only request this app makes to anything other than the harness the user pointed it at,
     * so it is worth being able to switch off — on a restricted network, or by anyone who would
     * rather it stayed local-only.
     */
    val updateCheckEnabled: Boolean = true,
    /**
     * Whether a new release is announced with a notification when the app is not open. Off by
     * default: it makes the update check run in the background too, once a day, which is a request
     * the app would otherwise only make while someone is looking at it.
     */
    val updateNotifyEnabled: Boolean = false,
    /** A release the user has already declined, so it is offered once rather than every launch. */
    val dismissedUpdate: String? = null,
    /**
     * Whether the transcript follows a reply as it is written.
     *
     * Dynamic, not a plain auto-scroll: following is switched off when the reader scrolls away
     * from the newest row and comes back on when they return to it. Off, new rows land below the
     * viewport and the jump pill reports them instead of pulling the page down.
     */
    val followStreamingReply: Boolean = true,
    /** Default delivery for prompts sent while a turn is running: `queue` or `steer`. */
    val defaultDeliveryMode: String = "queue",
    /**
     * How much tool-call detail the transcript shows by default: a [WorkStepDisplay] key
     * (`compact|standard|detailed|verbose`). Per device; the host's settings are not involved.
     * Read it through [WorkStepDisplay.of], which turns anything unknown into the default.
     */
    val workStepDisplay: String = DEFAULT_WORK_STEP_DISPLAY.key,
    /**
     * Whether an open reasoning block is translated on its own, with the provider and language the
     * manual Translate button uses. Off by default: each translation is a request on the reader's own
     * provider. Per device.
     */
    val autoTranslateReasoning: Boolean = false,
    /**
     * "Show plugin add-ons": whether the chat may load the harness web page that draws desktop web
     * plugin items (a pet, extra buttons) over it. Per device. Null until someone sets it, which
     * reads as on for a phone with 6 GB of memory or more and off below (`uiAddonsDefaultOn`): the
     * page is a whole web client, about 250 MB.
     */
    val showUiAddons: Boolean? = null,
    /**
     * Whether the composer offers the microphone, on a phone whose speech service makes it possible.
     * On by default; the control is absent altogether on a phone with no recognition service,
     * whatever this says. Per device.
     */
    val dictationEnabled: Boolean = true,
    /**
     * The language dictation listens for: null follows the app's own language, `device` leaves it to
     * the phone, anything else is one of the app's language codes (see `DictationLanguageChoice`).
     */
    val dictationLanguage: String? = null,
    /** Whether the one-time note on where the speech goes (the phone's speech service, not the harness) was shown. */
    val dictationNoticeSeen: Boolean = false,
    /**
     * Which currency the DeepSeek balance is also estimated in: `off` (the default), `region` (the
     * phone's own) or one of the codes in `BalanceCurrency.choices`. Anything else reads as off. While
     * it is off the app asks nobody for exchange rates. Per device.
     */
    val balanceCurrency: String = BalanceCurrency.OFF,
    /**
     * Pin a quick remote connection bar (Disconnect, Reconnect, address copy) at the top of the
     * Sessions sidebar so the highest-priority remote controls stay visible while scrolling.
     */
    val remoteBarInSidebar: Boolean = true,
    /**
     * Draw the pinned sidebar remote bar as a single compact strip to leave extra room for
     * sessions. Short/landscape drawers use the compact form automatically.
     */
    val remoteBarCompact: Boolean = false,
    /** Ask for confirmation before disconnecting from a harness; off enables instant one-tap disconnect. */
    val confirmDisconnect: Boolean = true,
)
