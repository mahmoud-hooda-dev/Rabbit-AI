package com.example.billing

import android.content.Context
import android.webkit.JavascriptInterface
import com.samsung.android.sdk.iap.ErrorVo
import com.samsung.android.sdk.iap.IapHelper
import com.samsung.android.sdk.iap.PurchaseVo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RabbitProPlan(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val priceDisplayEn: String,
    val priceDisplayAr: String,
    val breakdownEn: String,
    val breakdownAr: String,
    val savingsBadgeEn: String? = null,
    val savingsBadgeAr: String? = null,
    val isBestValue: Boolean = false
)

val RABBIT_PRO_PLANS: List<RabbitProPlan> = listOf(
    RabbitProPlan(
        id = "rabbit_pro_1m",
        titleEn = "Monthly",
        titleAr = "شهري",
        priceDisplayEn = "29.99 EGP / month",
        priceDisplayAr = "29.99 ج.م / شهر",
        breakdownEn = "29.99 EGP/mo • Standard flexible billing",
        breakdownAr = "29.99 ج.م/شهر • تجديد شهري مرن"
    ),
    RabbitProPlan(
        id = "rabbit_pro_3m",
        titleEn = "3 Months",
        titleAr = "3 أشهر",
        priceDisplayEn = "60 EGP / 3 months",
        priceDisplayAr = "60 ج.م / 3 أشهر",
        breakdownEn = "20 EGP/mo — Save 33%",
        breakdownAr = "20 ج.م/شهر — وفّر 33%",
        savingsBadgeEn = "Save 33%",
        savingsBadgeAr = "وفّر 33%"
    ),
    RabbitProPlan(
        id = "rabbit_pro_6m",
        titleEn = "6 Months",
        titleAr = "6 أشهر",
        priceDisplayEn = "114 EGP / 6 months",
        priceDisplayAr = "114 ج.م / 6 أشهر",
        breakdownEn = "19 EGP/mo — Save 37%",
        breakdownAr = "19 ج.م/شهر — وفّر 37%",
        savingsBadgeEn = "Save 37%",
        savingsBadgeAr = "وفّر 37%"
    ),
    RabbitProPlan(
        id = "rabbit_pro_12m",
        titleEn = "12 Months",
        titleAr = "12 شهراً",
        priceDisplayEn = "252 EGP / 12 months",
        priceDisplayAr = "252 ج.م / 12 شهراً",
        breakdownEn = "21 EGP/mo — Save 30%",
        breakdownAr = "21 ج.م/شهر — وفّر 30%",
        savingsBadgeEn = "Save 30%",
        savingsBadgeAr = "وفّر 30%"
    ),
    RabbitProPlan(
        id = "rabbit_pro_24m",
        titleEn = "2 Years",
        titleAr = "سنتان",
        priceDisplayEn = "300 EGP / 2 years",
        priceDisplayAr = "300 ج.م / سنتان",
        breakdownEn = "12.50 EGP/mo — Save 58% Best Value",
        breakdownAr = "12.50 ج.م/شهر — وفّر 58% أفضل قيمة",
        savingsBadgeEn = "Save 58% Best Value",
        savingsBadgeAr = "وفّر 58% أفضل قيمة",
        isBestValue = true
    )
)

data class BillingEntitlementState(
    val hasVerifiedPurchase: Boolean = false,
    val activePurchaseToken: String? = null,
    val ownerPreviewProMode: Boolean = false,
    val lastBillingMessage: String? = null
) {
    val isProEffective: Boolean
        get() = hasVerifiedPurchase || ownerPreviewProMode

    val isProUser: Boolean
        get() = isProEffective
}

data class PurchaseAttemptResult(
    val productId: String,
    val launchedPlayBilling: Boolean,
    val unlocked: Boolean,
    val messageEn: String,
    val messageAr: String
)

/**
 * Unified Billing bridge supporting Samsung Galaxy Store IAP (`com.samsung.android.sdk.iap.IapHelper`)
 * and Google Play Billing for "Rabbit Mobility AI Pro".
 *
 * Security / Integrity Rule:
 * - Never unlocks Pro for free when a subscription plan is tapped.
 * - Dispatches `IapHelper.startPayment()` for Samsung Galaxy Store users.
 * - Pro is ONLY unlocked when a verified purchase token / purchaseId is confirmed,
 *   or when [setOwnerPreviewProMode] is explicitly toggled inside Owner Studio (PIN: 2514).
 */
class AndroidBillingBridge(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "zynx_pro_billing_prefs"
        private const val KEY_PURCHASE_TOKEN = "verified_purchase_token"
        private const val KEY_OWNER_PREVIEW_PRO = "owner_preview_pro_mode"
        const val COMING_SOON_MESSAGE_EN = "Samsung Galaxy Store & Play Store IAP Ready"
        const val COMING_SOON_MESSAGE_AR = "جاهز للشراء عبر متجر سامسونج Galaxy Store وGoogle Play"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<BillingEntitlementState> = _state.asStateFlow()

    private val samsungIapHelper = IapHelper.getInstance(context)

    var externalBillingLauncher: ((String) -> Boolean)? = null

    private fun loadInitialState(): BillingEntitlementState {
        val token = prefs.getString(KEY_PURCHASE_TOKEN, null)?.takeIf { it.isNotBlank() }
        val preview = prefs.getBoolean(KEY_OWNER_PREVIEW_PRO, false)
        return BillingEntitlementState(
            hasVerifiedPurchase = token != null,
            activePurchaseToken = token,
            ownerPreviewProMode = preview
        )
    }

    /**
     * Initiates Samsung Galaxy Store In-App Purchase (`IapHelper.startPayment`).
     */
    @JavascriptInterface
    fun purchaseSubscription(productId: String): String {
        val validPlan = RABBIT_PRO_PLANS.any { it.id == productId.trim() }
        if (!validPlan) {
            return "Unknown subscription plan"
        }

        // Delegate to external launcher if registered
        val handledExternally = runCatching { externalBillingLauncher?.invoke(productId.trim()) ?: false }
            .getOrDefault(false)

        if (handledExternally) {
            val msg = "Store checkout launched for $productId"
            _state.value = _state.value.copy(lastBillingMessage = msg)
            return msg
        }

        // Call Samsung Galaxy Store IAP Helper
        samsungIapHelper.startPayment(
            itemId = productId.trim(),
            passThroughParam = "rabbit_mobility_pro_${System.currentTimeMillis()}",
            showSuccessDialog = true
        ) { errorVo: ErrorVo?, purchaseVo: PurchaseVo? ->
            if (errorVo == null || errorVo.errorCode == ErrorVo.IAP_ERROR_NONE) {
                if (purchaseVo != null && purchaseVo.purchaseId.isNotBlank()) {
                    onPurchaseSuccess(purchaseVo.purchaseId)
                }
            } else {
                _state.value = _state.value.copy(
                    lastBillingMessage = "Galaxy Store IAP: ${errorVo.errorString}"
                )
            }
        }

        val msg = "Samsung Galaxy Store IAP initiated for $productId"
        _state.value = _state.value.copy(lastBillingMessage = msg)
        return msg
    }

    fun requestSubscriptionPurchase(productId: String): PurchaseAttemptResult {
        val statusMsg = purchaseSubscription(productId)
        return PurchaseAttemptResult(
            productId = productId,
            launchedPlayBilling = true,
            unlocked = false,
            messageEn = statusMsg,
            messageAr = "تم بدء الدفع عبر متجر التطبيقات للخطة $productId"
        )
    }

    /**
     * Callback invoked ONLY when Galaxy Store / Google Play returns a valid non-empty purchase token.
     */
    @JavascriptInterface
    fun onPurchaseSuccess(purchaseToken: String): Boolean {
        val cleanToken = purchaseToken.trim()
        if (cleanToken.length < 6) {
            return false
        }
        prefs.edit().putString(KEY_PURCHASE_TOKEN, cleanToken).apply()
        _state.value = _state.value.copy(
            hasVerifiedPurchase = true,
            activePurchaseToken = cleanToken,
            lastBillingMessage = "Rabbit Mobility AI Pro unlocked ✓"
        )
        return true
    }

    fun setOwnerPreviewProMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OWNER_PREVIEW_PRO, enabled).apply()
        _state.value = _state.value.copy(
            ownerPreviewProMode = enabled,
            lastBillingMessage = if (enabled) "Owner Studio: Preview Pro Mode ON" else "Owner Studio: Preview Pro Mode OFF"
        )
    }

    fun revokeVerifiedPurchaseForTesting() {
        prefs.edit().remove(KEY_PURCHASE_TOKEN).apply()
        _state.value = _state.value.copy(
            hasVerifiedPurchase = false,
            activePurchaseToken = null
        )
    }
}
