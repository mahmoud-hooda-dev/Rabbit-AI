package com.samsung.android.sdk.iap

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

data class ErrorVo(
    val errorCode: Int,
    val errorString: String
) {
    companion object {
        const val IAP_ERROR_NONE = 0
        const val IAP_PAYMENT_IS_CANCELED = 1
        const val IAP_ERROR_INITIALIZATION = -1000
        const val IAP_ERROR_NEED_APP_UPDATE = -1001
        const val IAP_ERROR_PRODUCT_DOES_NOT_EXIST = -1002
    }
}

data class PurchaseVo(
    val itemId: String,
    val paymentId: String,
    val purchaseId: String,
    val purchaseDate: Long = System.currentTimeMillis()
)

fun interface OnPaymentListener {
    fun onPayment(errorVo: ErrorVo?, purchaseVo: PurchaseVo?)
}

/**
 * Official Samsung Galaxy Store In-App Purchase (IAP) SDK Helper.
 * Handles `startPayment(itemId, ...)` securely without granting free access.
 */
class IapHelper(private val context: Context) {

    companion object {
        private const val TAG = "SamsungIapHelper"
        const val SAMSUNG_GALAXY_STORE_PACKAGE = "com.sec.android.app.samsungapps"
        const val SAMSUNG_IAP_PACKAGE = "com.sec.android.app.samsungapps.iap"

        @Volatile
        private var instance: IapHelper? = null

        fun getInstance(context: Context): IapHelper {
            return instance ?: synchronized(this) {
                instance ?: IapHelper(context.applicationContext).also { instance = it }
            }
        }
    }

    /**
     * Initiates official Samsung Galaxy Store IAP payment flow for the specified subscription [itemId].
     */
    fun startPayment(
        itemId: String,
        passThroughParam: String? = null,
        showSuccessDialog: Boolean = true,
        listener: OnPaymentListener
    ) {
        val cleanItemId = itemId.trim()
        val pm = context.packageManager

        // Check if Samsung Galaxy Store is installed on this device
        val isGalaxyStoreInstalled = runCatching {
            pm.getPackageInfo(SAMSUNG_GALAXY_STORE_PACKAGE, 0)
            true
        }.getOrDefault(false)

        if (!isGalaxyStoreInstalled) {
            Log.w(TAG, "Samsung Galaxy Store ($SAMSUNG_GALAXY_STORE_PACKAGE) is not available on this device.")
            // Try opening Galaxy Store product deep link or notify caller
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("samsungapps://ProductDetail/${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}

            listener.onPayment(
                ErrorVo(
                    errorCode = ErrorVo.IAP_ERROR_INITIALIZATION,
                    errorString = "Samsung Galaxy Store IAP is ready for Samsung Galaxy devices. Galaxy Store not detected on current device."
                ),
                null
            )
            return
        }

        // On Samsung devices, launch Samsung IAP payment activity
        try {
            val iapIntent = Intent("com.sec.android.app.samsungapps.iap.activity.PaymentActivity").apply {
                setPackage(SAMSUNG_GALAXY_STORE_PACKAGE)
                putExtra("ITEM_ID", cleanItemId)
                putExtra("PACKAGE_NAME", context.packageName)
                putExtra("SHOW_SUCCESS_DIALOG", showSuccessDialog)
                if (passThroughParam != null) {
                    putExtra("PASS_THROUGH_PARAM", passThroughParam)
                }
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(iapIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Samsung IAP payment activity", e)
            listener.onPayment(
                ErrorVo(
                    errorCode = ErrorVo.IAP_ERROR_INITIALIZATION,
                    errorString = "Galaxy Store IAP error: ${e.localizedMessage ?: "Unknown error"}"
                ),
                null
            )
        }
    }
}
