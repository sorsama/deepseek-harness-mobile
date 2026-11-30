package com.labteto.dshmobile.distribution

import com.labteto.dshmobile.BuildConfig

/**
 * Which distribution of the app this is.
 *
 * The app ships in two flavors (the `distribution` dimension in `app/build.gradle.kts`):
 *
 *  - `github`: what GitHub Releases carry. Everything: the in-app updater, and the built-in harness
 *    (proot plus a downloaded Debian and Node bundle) that runs on the phone.
 *  - `play`: the Google Play build. It may not update itself or download executable code from
 *    anywhere but Google Play, so it has neither of those: no updater, no built-in harness. It still
 *    connects to a harness on a computer (LAN, relay) and to one run through Termux.
 *
 * The split is by source set, not by flags. The code of both features lives in `src/github` and is
 * not compiled into `play` at all. The places `main` touches them are the files in this package,
 * which exist twice with the same names and signatures: the real one in `src/github`, a stand-in in
 * `src/play`. Whatever is declared here in `main` is what both flavors share.
 */
object Distribution {
    /** `"github"` or `"play"`. */
    val name: String get() = BuildConfig.DISTRIBUTION

    val isPlay: Boolean get() = name == "play"
}

/**
 * The work that rides on the app's one periodic job ([com.labteto.dshmobile.connection.KeepAliveWorker]),
 * apart from keeping the connection. `github` checks for a new release (when the person asked for
 * notifications); `play` has nothing to do.
 */
interface BackgroundChecks {
    suspend fun runIfDue()
}
