package com.northfield.pielab.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.pielab.BuildConfig
import com.northfield.pielab.data.local.PieLabPreferencesRepository
import com.northfield.pielab.domain.AppTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object PieLabProducts {
    const val PRO_MONTHLY = "pielab_pro_monthly"
    const val PRO_YEARLY = "pielab_pro_yearly"
    const val PRO_LIFETIME = "pielab_pro_lifetime"
}

data class BillingUiState(
    val tier: AppTier = AppTier.FREE,
    val isPendingPurchase: Boolean = false,
    val isBillingAvailable: Boolean = false,
    val debugProPreview: Boolean = false,
    val productPrices: Map<String, String> =
        mapOf(
            PieLabProducts.PRO_MONTHLY to "$3.99 / month",
            PieLabProducts.PRO_YEARLY to "$24.99 / year",
            PieLabProducts.PRO_LIFETIME to "$49.99",
        ),
    val statusMessage: String? = null,
)

class EntitlementRepository(
    context: Context,
    private val prefsRepo: PieLabPreferencesRepository,
    private val isDebugBuild: Boolean = BuildConfig.DEBUG,
    private val autoConnectBilling: Boolean = true,
) : PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var subsOwned = false
    private var inappOwned = false
    private var debugPreviewOwned = false

    private val billingClient: BillingClient? =
        if (autoConnectBilling) {
            BillingClient.newBuilder(context.applicationContext)
                .setListener(this)
                .enableAutoServiceReconnection()
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .build(),
                )
                .build()
        } else {
            null
        }

    init {
        scope.launch {
            prefsRepo.prefsFlow.collect { prefs ->
                debugPreviewOwned = isDebugBuild && prefs.proPreviewEnabled
                recomputeTier()
            }
        }
        if (billingClient != null) {
            startBillingConnection()
        }
    }

    fun refreshPurchases() {
        val client = billingClient ?: return
        if (!client.isReady) {
            startBillingConnection()
            return
        }
        queryActivePurchases(client)
    }

    fun setDebugProPreview(enabled: Boolean) {
        if (!isDebugBuild) return
        debugPreviewOwned = enabled
        recomputeTier()
        scope.launch {
            prefsRepo.setProPreviewEnabled(enabled)
        }
    }

    fun launchPurchase(
        activity: Activity,
        productId: String,
    ) {
        val client = billingClient
        val details = productDetailsMap[productId]
        if (client == null || !client.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Play Store billing unavailable in this environment.",
                )
            }
            return
        }
        val paramsBuilder =
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
        val offerToken =
            details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                ?: details.oneTimePurchaseOfferDetails?.offerToken
        if (!offerToken.isNullOrBlank()) {
            paramsBuilder.setOfferToken(offerToken)
        }
        val flowParams =
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(paramsBuilder.build()))
                .build()
        client.launchBillingFlow(activity, flowParams)
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                handlePurchaseList(purchases.orEmpty(), isSubs = null)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = null) }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = billingResult.debugMessage.ifBlank { "Purchase failed" })
                }
            }
        }
    }

    internal fun processTestPurchases(
        purchases: List<Purchase>,
        isSubs: Boolean,
    ) {
        handlePurchaseList(purchases, isSubs = isSubs)
    }

    private fun startBillingConnection() {
        val client = billingClient ?: return
        client.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.update { it.copy(isBillingAvailable = true) }
                        queryProductDetails(client)
                        queryActivePurchases(client)
                    } else {
                        _state.update { it.copy(isBillingAvailable = false) }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update { it.copy(isBillingAvailable = false) }
                }
            },
        )
    }

    private fun queryProductDetails(client: BillingClient) {
        val subsParams =
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(PieLabProducts.PRO_MONTHLY)
                            .setProductType(BillingClient.ProductType.SUBS)
                            .build(),
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(PieLabProducts.PRO_YEARLY)
                            .setProductType(BillingClient.ProductType.SUBS)
                            .build(),
                    ),
                )
                .build()
        client.queryProductDetailsAsync(subsParams) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                updateDetailsMap(detailsResult.productDetailsList)
            }
        }

        val inappParams =
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(PieLabProducts.PRO_LIFETIME)
                            .setProductType(BillingClient.ProductType.INAPP)
                            .build(),
                    ),
                )
                .build()
        client.queryProductDetailsAsync(inappParams) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                updateDetailsMap(detailsResult.productDetailsList)
            }
        }
    }

    private fun updateDetailsMap(list: List<ProductDetails>) {
        val prices = _state.value.productPrices.toMutableMap()
        for (item in list) {
            productDetailsMap[item.productId] = item
            val formatted =
                item.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
                    ?: item.oneTimePurchaseOfferDetails?.formattedPrice
            if (!formatted.isNullOrBlank()) {
                prices[item.productId] = formatted
            }
        }
        _state.update { it.copy(productPrices = prices) }
    }

    private fun queryActivePurchases(client: BillingClient) {
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchaseList(purchases, isSubs = true)
            }
        }
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchaseList(purchases, isSubs = false)
            }
        }
    }

    private fun handlePurchaseList(
        purchases: List<Purchase>,
        isSubs: Boolean?,
    ) {
        var hasOwned = false
        var hasPending = false
        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    hasOwned = true
                    if (!purchase.isAcknowledged) {
                        acknowledgePurchase(purchase.purchaseToken)
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                }
            }
        }
        when (isSubs) {
            true -> subsOwned = hasOwned
            false -> inappOwned = hasOwned
            null -> {
                if (hasOwned) subsOwned = true
            }
        }
        _state.update { it.copy(isPendingPurchase = hasPending) }
        recomputeTier()
    }

    private fun acknowledgePurchase(token: String) {
        val client = billingClient ?: return
        val params =
            AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(token)
                .build()
        client.acknowledgePurchase(params) { /* handled asynchronously */ }
    }

    private fun recomputeTier() {
        val unlocked = subsOwned || inappOwned || debugPreviewOwned
        _state.update {
            it.copy(
                tier = if (unlocked) AppTier.PRO else AppTier.FREE,
                debugProPreview = debugPreviewOwned,
            )
        }
    }
}
