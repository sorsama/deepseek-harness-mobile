package com.labteto.dshmobile.distribution.tips

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class TipPhase { Loading, Ready, Unavailable }

/** The one line under the tips: what just happened. A canceled purchase has no line. */
enum class TipNotice { Thanks, Pending, Unavailable }

data class TipState(
    val phase: TipPhase = TipPhase.Loading,
    val products: List<TipProduct> = emptyList(),
    val notice: TipNotice? = null,
    /** Play's purchase sheet is up (or about to be): the tips do not take another tap meanwhile. */
    val busy: Boolean = false,
)

/**
 * The tip jar's logic: which tips can be left, the purchase, the consume that lets the same tip be left
 * again, and what to say. Tips are the only thing money buys in this app and they unlock nothing.
 *
 * The connection to Play is opened lazily when the first holder [acquire]s the jar (the tip sheet, or
 * [syncInBackground] at app start) and closed when the last one [release]s it. Everything runs on the
 * scope's dispatcher, which is the main thread in the app.
 */
@Singleton
class TipJar(
    private val billing: TipBilling,
    private val scope: CoroutineScope,
) {
    @Inject
    constructor(billing: TipBilling) : this(billing, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))

    private val _state = MutableStateFlow(TipState())
    val state: StateFlow<TipState> = _state.asStateFlow()

    private var holders = 0
    private var loading: Job? = null

    /** Tokens being consumed right now, so a purchase reported twice is consumed once. */
    private val consuming = mutableSetOf<String>()

    /** Starts using the jar (the sheet opened). Pair with [release]. */
    fun acquire() {
        holders++
        if (holders == 1) {
            billing.onOutcome = ::onOutcome
            _state.value = TipState()
            loading = scope.launch { load() }
        }
    }

    /** Stops using the jar; the last release closes the connection to Play. */
    fun release() {
        if (holders == 0) return
        holders--
        if (holders == 0) {
            loading?.cancel()
            loading = null
            billing.onOutcome = null
            billing.end()
        }
    }

    /**
     * At app start: consume tips that were pending when the app last ran and have cleared since, then
     * let go of the connection again. Silent: nobody is looking at the sheet.
     */
    fun syncInBackground() {
        acquire()
        scope.launch {
            try {
                // The load that acquire started does the same work; wait for it so the two never overlap.
                loading?.join()
            } finally {
                release()
            }
        }
    }

    /** Starts the purchase of [productId]; [host] is the foreground activity. */
    fun buy(host: Any, productId: String) {
        val current = _state.value
        if (current.phase != TipPhase.Ready || current.busy) return
        _state.update { it.copy(busy = true, notice = null) }
        scope.launch {
            val started = billing.launch(host, productId)
            if (!started) _state.update { it.copy(busy = false, notice = TipNotice.Unavailable) }
        }
    }

    private suspend fun load() {
        if (!billing.connect()) {
            _state.update { it.copy(phase = TipPhase.Unavailable) }
            return
        }
        val products = billing.products(TIP_PRODUCT_IDS)
        if (products.isNullOrEmpty()) {
            // Not created in Play Console yet, or a build Play does not know: the same calm line.
            _state.update { it.copy(phase = TipPhase.Unavailable) }
            return
        }
        _state.update {
            it.copy(phase = TipPhase.Ready, products = products.sortedBy { p -> TIP_PRODUCT_IDS.indexOf(p.id) })
        }
        // A tip that was pending, or paid for and not yet consumed, is settled now.
        billing.purchases()?.let { handle(it) }
    }

    private fun onOutcome(outcome: PurchaseOutcome) {
        when (outcome) {
            is PurchaseOutcome.Ok -> {
                _state.update { it.copy(busy = false) }
                scope.launch { handle(outcome.purchases) }
            }
            PurchaseOutcome.Canceled -> _state.update { it.copy(busy = false) }
            PurchaseOutcome.Failed -> {
                _state.update { it.copy(busy = false, notice = TipNotice.Unavailable) }
                // An "already owned" tip (paid, never consumed) is also reported as a failure: settle it.
                scope.launch { billing.purchases()?.let { handle(it) } }
            }
        }
    }

    private suspend fun handle(purchases: List<TipPurchase>) {
        val tips = purchases.filter { p -> p.productIds.any { it in TIP_PRODUCT_IDS } }
        if (tips.any { it.state == TipPurchaseState.Pending }) {
            _state.update { it.copy(notice = TipNotice.Pending) }
        }
        for (purchase in tips.filter { it.state == TipPurchaseState.Purchased }) {
            if (!consuming.add(purchase.token)) continue
            try {
                // Consuming also acknowledges, which Play requires within three days or it refunds the tip.
                // A failed consume is tried again at the next sync.
                if (billing.consume(purchase.token)) {
                    _state.update { it.copy(notice = TipNotice.Thanks) }
                }
            } finally {
                consuming.remove(purchase.token)
            }
        }
    }
}
