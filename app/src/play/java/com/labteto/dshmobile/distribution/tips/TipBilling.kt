package com.labteto.dshmobile.distribution.tips

/** The three one-time consumable products of the tip jar. Prices come from Google Play, never from here. */
val TIP_PRODUCT_IDS: List<String> = listOf("tip_small", "tip_medium", "tip_large")

/** One tip the person can leave: the Play product with the name and price Play shows in its own language and currency. */
data class TipProduct(val id: String, val name: String, val price: String)

enum class TipPurchaseState { Purchased, Pending, Other }

/** A purchase Play knows about and has not been consumed yet (or has just reported). */
data class TipPurchase(val productIds: List<String>, val token: String, val state: TipPurchaseState)

/** What the billing flow reported back. */
sealed interface PurchaseOutcome {
    data class Ok(val purchases: List<TipPurchase>) : PurchaseOutcome

    /** The person closed the Play sheet. Nothing to say. */
    data object Canceled : PurchaseOutcome

    data object Failed : PurchaseOutcome
}

/**
 * The small part of Google Play Billing the tip jar needs, so that [TipJar] can be tested with a fake
 * and the Play library stays in one class ([PlayTipBilling]). A failure of any call is a plain `false`
 * or `null`: the tip jar never shows a raw billing code.
 */
interface TipBilling {
    /** Called on the main thread with every result of a billing flow that [launch] started. */
    var onOutcome: ((PurchaseOutcome) -> Unit)?

    /** Opens the connection to Play (a no-op when it is open). False when Play cannot be reached. */
    suspend fun connect(): Boolean

    /** The tips Play has under [ids]; null when the lookup failed. Products that do not exist are left out. */
    suspend fun products(ids: List<String>): List<TipProduct>?

    /**
     * Shows Play's purchase sheet for [productId]. [host] is the foreground activity. False when the
     * sheet could not be started; the result of the purchase itself arrives through [onOutcome].
     */
    suspend fun launch(host: Any, productId: String): Boolean

    /** Purchases Play still has for this account that were not consumed; null when the lookup failed. */
    suspend fun purchases(): List<TipPurchase>?

    /** Consumes a purchased tip so the same tip can be left again. True on success. */
    suspend fun consume(token: String): Boolean

    /** Closes the connection. [connect] opens it again. */
    fun end()
}
