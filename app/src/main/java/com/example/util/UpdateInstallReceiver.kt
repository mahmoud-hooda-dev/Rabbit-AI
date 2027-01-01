package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class PackageInstallStatus {
    data object Idle : PackageInstallStatus()
    data object Installing : PackageInstallStatus()
    data object AwaitingUserAction : PackageInstallStatus()
    data object Success : PackageInstallStatus()
    data class Failed(
        val messageEn: String,
        val messageAr: String
    ) : PackageInstallStatus()
}

/**
 * Receives commit results from Android's [PackageInstaller] session API and launches
 * the system 1-tap update confirmation sheet on [PackageInstaller.STATUS_PENDING_USER_ACTION].
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val rawMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    try {
                        confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        AppBackgroundResetGuard.suppressNextReset(60_000L)
                        context.startActivity(confirmIntent)
                        _status.value = PackageInstallStatus.AwaitingUserAction
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to launch PackageInstaller confirmation intent", e)
                        _status.value = PackageInstallStatus.Failed(
                            messageEn = "Unable to open Android's install prompt. Please tap Install Update again.",
                            messageAr = "تعذر فتح نافذة التثبيت. اضغط على «تثبيت التحديث» مرة أخرى."
                        )
                    }
                } else {
                    _status.value = PackageInstallStatus.Failed(
                        messageEn = "Android did not provide an install confirmation prompt.",
                        messageAr = "لم يقدّم نظام Android نافذة تأكيد التثبيت."
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                Log.i(TAG, "PackageInstaller update succeeded.")
                _status.value = PackageInstallStatus.Success
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                Log.w(TAG, "PackageInstaller update cancelled by user: $rawMessage")
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "Update cancelled. Tap Install Update whenever you're ready.",
                    messageAr = "تم إلغاء التحديث. اضغط «تثبيت التحديث» عندما تكون جاهزاً."
                )
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                Log.e(TAG, "PackageInstaller conflict: $rawMessage")
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "Install failed: app signature conflict with the currently installed version.",
                    messageAr = "فشل التثبيت: تعارض في توقيع التطبيق مع الإصدار المثبت حالياً."
                )
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                Log.e(TAG, "PackageInstaller insufficient storage: $rawMessage")
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "Not enough storage space to install this update.",
                    messageAr = "لا توجد مساحة تخزين كافية لتثبيت هذا التحديث."
                )
            }

            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                Log.e(TAG, "PackageInstaller incompatible APK: $rawMessage")
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "This APK update is incompatible with your device.",
                    messageAr = "ملف التحديث غير متوافق مع جهازك."
                )
            }

            PackageInstaller.STATUS_FAILURE_INVALID -> {
                Log.e(TAG, "PackageInstaller invalid APK: $rawMessage")
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "Downloaded APK appears corrupted. Please download it again.",
                    messageAr = "ملف التحديث تالف. يرجى إعادة التنزيل."
                )
            }

            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                Log.e(TAG, "PackageInstaller blocked: $rawMessage")
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "Installation was blocked by your device security settings.",
                    messageAr = "تم حظر التثبيت بواسطة إعدادات الأمان في جهازك."
                )
            }

            else -> {
                Log.e(TAG, "PackageInstaller failed (status=$status): $rawMessage")
                val suffix = rawMessage.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                _status.value = PackageInstallStatus.Failed(
                    messageEn = "Update install failed$suffix. Please try again.",
                    messageAr = "فشل تثبيت التحديث$suffix. يرجى المحاولة مجدداً."
                )
            }
        }
    }

    companion object {
        private const val TAG = "UpdateInstallReceiver"
        const val ACTION_INSTALL_STATUS = "com.rabbitmobility.rabbitai.ACTION_UPDATE_INSTALL_STATUS"

        private val _status = MutableStateFlow<PackageInstallStatus>(PackageInstallStatus.Idle)
        val status: StateFlow<PackageInstallStatus> = _status.asStateFlow()

        fun setInstalling() {
            _status.value = PackageInstallStatus.Installing
        }

        fun setFailed(messageEn: String, messageAr: String) {
            _status.value = PackageInstallStatus.Failed(messageEn, messageAr)
        }

        fun reset() {
            _status.value = PackageInstallStatus.Idle
        }
    }
}
