package com.labteto.dshmobile.distribution.tips

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * [TipBilling] on the Google Play Billing Library: the only class that touches it. The client is built
 * on the first [connect] and dropped by [end], so nothing holds a service connection while the tip
 * sheet is closed. It keeps the application context, never an activity.
 */
class PlayTipBilling(context: Context) : TipBilling {
    private val appContext = context.applicationContext

    override var onOutcome: ((PurchaseOutcome) -> Unit)? = null

    private var client: BillingClient? = null

    /** The product details of the last lookup: a billing flow needs the object, not just the id. */
    private var details: Map<String, ProductDetails> = emptyMap()

    private val updates = PurchasesUpdatedListener { result, purchases ->
        val outcome = when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> PurchaseOutcome.Ok(purchases.orEmpty().map { it.toTipPurchase() })
            BillingClient.BillingResponseCode.USER_CANCELED -> PurchaseOutcome.Canceled
            else -> PurchaseOutcome.Failed
        }
        onOutcome?.invoke(outcome)
    }

    private fun build(): BillingClient =
        BillingClient.newBuilder(appContext)
            .setListener(updates)
            // Tips are one-time products; a slow payment method (cash, a bank) shows up as PENDING first.
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            // The library reconnects on its own when Play restarts or updates under us.
            .enableAutoServiceReconnection()
            .build()

    override suspend fun connect(): Boolean {
        val current = client ?: build().also { client = it }
        if (current.isReady) return true
        return suspendCancellableCoroutine { cont ->
            current.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (cont.isActive) cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    // Auto reconnection brings it back; a call that arrives meanwhile calls connect() again.
                }
            })
        }
    }

    override suspend fun products(ids: List<String>): List<TipProduct>? {
        val current = readyClient() ?: return null
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                ids.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                },
            )
            .build()
        val result = runCatching { current.queryProductDetails(params) }.getOrNull() ?: return null
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return null
        val found = result.productDetailsList.orEmpty().filter { it.oneTimePurchaseOfferDetails != null }
        details = found.associateBy { it.productId }
        return found.map { TipProduct(it.productId, it.name, it.oneTimePurchaseOfferDetails!!.formattedPrice) }
    }

    override suspend fun launch(host: Any, productId: String): Boolean {
        val activity = host as? Activity ?: return false
        val current = readyClient() ?: return false
        val product = details[productId] ?: return false
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()),
            )
            .build()
        return runCatching { current.launchBillingFlow(activity, flow) }
            .getOrNull()?.responseCode == BillingClient.BillingResponseCode.OK
    }

    override suspend fun purchases(): List<TipPurchase>? {
        val current = readyClient() ?: return null
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        val result = runCatching { current.queryPurchasesAsync(params) }.getOrNull() ?: return null
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return null
        return result.purchasesList.map { it.toTipPurchase() }
    }

    override suspend fun consume(token: String): Boolean {
        val current = readyClient() ?: return false
        val result = runCatching { current.consumePurchase(ConsumeParams.newBuilder().setPurchaseToken(token).build()) }
            .getOrNull() ?: return false
        return result.billingResult.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun end() {
        client?.endConnection()
        client = null
        details = emptyMap()
    }

    private suspend fun readyClient(): BillingClient? = if (connect()) client else null

    private fun Purchase.toTipPurchase() = TipPurchase(
        productIds = products,
        token = purchaseToken,
        state = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> TipPurchaseState.Purchased
            Purchase.PurchaseState.PENDING -> TipPurchaseState.Pending
            else -> TipPurchaseState.Other
        },
    )
}
