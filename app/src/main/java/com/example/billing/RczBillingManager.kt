package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

sealed interface BillingOutcome {
    data class Success(val billingCycle: String, val purchaseToken: String?) : BillingOutcome
    data class Pending(val message: String) : BillingOutcome
    data object Cancelled : BillingOutcome
    data class Error(val message: String, val responseCode: Int? = null) : BillingOutcome
}

class RczBillingManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _outcomes = MutableSharedFlow<BillingOutcome>(extraBufferCapacity = 4)
    val outcomes: SharedFlow<BillingOutcome> = _outcomes.asSharedFlow()

    @Volatile
    private var pendingBillingCycle: String = "annual"

    @Volatile
    private var activeLanguageCode: String = "ar"

    @Volatile
    private var reconnectAttempt = 0

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        scope.launch {
            handlePurchasesResult(billingResult, purchases)
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    suspend fun launchSubscriptionPurchase(
        activity: Activity,
        billingCycle: String,
        uid: String?,
        languageCode: String = "ar",
    ) {
        val safeCycle = if (billingCycle == "monthly") "monthly" else "annual"
        pendingBillingCycle = safeCycle
        activeLanguageCode = if (languageCode == "en") "en" else "ar"
        val isEn = activeLanguageCode == "en"

        val connectResult = ensureConnected()
        if (connectResult.responseCode != BillingResponseCode.OK) {
            _outcomes.emit(
                BillingOutcome.Error(
                    message = mapBillingError(connectResult, isEn),
                    responseCode = connectResult.responseCode,
                ),
            )
            return
        }

        val existingPurchases = queryActiveSubscriptions()
        val purchasedSub = existingPurchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        if (purchasedSub != null) {
            acknowledgeIfNeeded(purchasedSub)
            _outcomes.emit(BillingOutcome.Success(safeCycle, purchasedSub.purchaseToken))
            return
        }

        val productId = if (safeCycle == "monthly") PRODUCT_MONTHLY else PRODUCT_ANNUAL
        val (detailsResult, productDetails) = querySubscriptionProductDetails(productId)
        if (detailsResult.responseCode != BillingResponseCode.OK || productDetails == null) {
            _outcomes.emit(
                BillingOutcome.Error(
                    message = if (detailsResult.responseCode == BillingResponseCode.OK) {
                        if (isEn) {
                            "Subscription plan ($productId) is not yet published in Google Play Console."
                        } else {
                            "باقة الاشتراك ($productId) غير منشورة حالياً على Google Play Console لهذا التطبيق."
                        }
                    } else {
                        mapBillingError(detailsResult, isEn)
                    },
                    responseCode = detailsResult.responseCode,
                ),
            )
            return
        }

        val selectedOfferToken = productDetails.subscriptionOfferDetails
            ?.firstOrNull()
            ?.offerToken

        if (selectedOfferToken.isNullOrBlank()) {
            _outcomes.emit(
                BillingOutcome.Error(
                    if (isEn) "No active pricing offer found for this subscription."
                    else "لا يوجد عرض تسعير متاح حالياً لباقة الاشتراك.",
                ),
            )
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(selectedOfferToken)
            .build()

        val flowParamsBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
        if (!uid.isNullOrBlank()) {
            flowParamsBuilder.setObfuscatedAccountId(uid.take(64))
        }

        val launchResult = withContext(Dispatchers.Main.immediate) {
            billingClient.launchBillingFlow(activity, flowParamsBuilder.build())
        }
        if (launchResult.responseCode != BillingResponseCode.OK) {
            if (launchResult.responseCode == BillingResponseCode.USER_CANCELED) {
                _outcomes.emit(BillingOutcome.Cancelled)
            } else {
                _outcomes.emit(
                    BillingOutcome.Error(
                        message = mapBillingError(launchResult, isEn),
                        responseCode = launchResult.responseCode,
                    ),
                )
            }
        }
    }

    private suspend fun ensureConnected(): BillingResult {
        if (billingClient.isReady) {
            return BillingResult.newBuilder().setResponseCode(BillingResponseCode.OK).build()
        }
        return suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            lateinit var stateListener: BillingClientStateListener
            stateListener = object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingResponseCode.OK) {
                        reconnectAttempt = 0
                    }
                    if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(billingResult)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    val attempt = reconnectAttempt++
                    if (attempt < 2) {
                        scope.launch {
                            delay(500L * (attempt + 1))
                            if (!billingClient.isReady) {
                                billingClient.startConnection(stateListener)
                            }
                        }
                    } else if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(
                            BillingResult.newBuilder()
                                .setResponseCode(BillingResponseCode.SERVICE_DISCONNECTED)
                                .setDebugMessage("Play Billing service disconnected")
                                .build(),
                        )
                    }
                }
            }
            billingClient.startConnection(stateListener)
        }
    }

    private suspend fun queryActiveSubscriptions(): List<Purchase> =
        suspendCancellableCoroutine { cont ->
            val params = QueryPurchasesParams.newBuilder()
                .setProductType(ProductType.SUBS)
                .build()
            billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
                if (cont.isActive) {
                    if (billingResult.responseCode == BillingResponseCode.OK) {
                        cont.resume(purchases)
                    } else {
                        cont.resume(emptyList())
                    }
                }
            }
        }

    private suspend fun querySubscriptionProductDetails(
        productId: String,
    ): Pair<BillingResult, ProductDetails?> = suspendCancellableCoroutine { cont ->
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(ProductType.SUBS)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()
        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (cont.isActive) {
                val matched = queryResult.productDetailsList.firstOrNull { it.productId == productId }
                    ?: queryResult.productDetailsList.firstOrNull()
                cont.resume(billingResult to matched)
            }
        }
    }

    private suspend fun handlePurchasesResult(
        billingResult: BillingResult,
        purchases: List<Purchase>?,
    ) {
        val isEn = activeLanguageCode == "en"
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                val validPurchase = purchases
                    ?.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                if (validPurchase != null) {
                    acknowledgeIfNeeded(validPurchase)
                    _outcomes.emit(BillingOutcome.Success(pendingBillingCycle, validPurchase.purchaseToken))
                } else {
                    val hasPending = purchases?.any { it.purchaseState == Purchase.PurchaseState.PENDING } == true
                    if (hasPending) {
                        _outcomes.emit(
                            BillingOutcome.Pending(
                                if (isEn) "Payment is pending confirmation from Google Play."
                                else "عملية الدفع قيد التأكيد من متجر Google Play.",
                            ),
                        )
                    } else {
                        _outcomes.emit(
                            BillingOutcome.Error(
                                if (isEn) "No completed purchase receipt found."
                                else "لم يتم العثور على إيصال شراء مكتمل.",
                            ),
                        )
                    }
                }
            }
            BillingResponseCode.USER_CANCELED -> _outcomes.emit(BillingOutcome.Cancelled)
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _outcomes.emit(BillingOutcome.Success(pendingBillingCycle, null))
            }
            else -> {
                _outcomes.emit(
                    BillingOutcome.Error(
                        message = mapBillingError(billingResult, isEn),
                        responseCode = billingResult.responseCode,
                    ),
                )
            }
        }
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        suspendCancellableCoroutine { cont ->
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params) { result ->
                if (result.responseCode != BillingResponseCode.OK) {
                    Log.w(TAG, "acknowledgePurchase warning: ${result.responseCode} ${result.debugMessage}")
                }
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private fun mapBillingError(result: BillingResult, isEn: Boolean): String = when (result.responseCode) {
        BillingResponseCode.BILLING_UNAVAILABLE ->
            if (isEn) "Google Play Billing is unavailable on this device or account."
            else "متجر Google Play للفوترة غير متاح على هذا الجهاز أو الحساب."
        BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingResponseCode.NETWORK_ERROR,
        -> if (isEn) "Unable to reach Google Play; check your internet connection."
        else "تعذر الاتصال بخدمة Google Play؛ تحقق من اتصالك بالإنترنت."
        BillingResponseCode.ITEM_UNAVAILABLE ->
            if (isEn) "Subscription plan is currently unavailable on Google Play."
            else "باقة الاشتراك غير متوفرة حالياً في متجر Google Play."
        else ->
            if (isEn) "Google Play checkout failed (code ${result.responseCode})."
            else "تعذر إتمام الدفع عبر Google Play (رمز ${result.responseCode})."
    }

    fun destroy() {
        runCatching {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        }
        scope.cancel()
    }

    companion object {
        private const val TAG = "RczBillingManager"
        const val PRODUCT_MONTHLY = "rcz_premium_monthly"
        const val PRODUCT_ANNUAL = "rcz_premium_annual"
    }
}
