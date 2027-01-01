package com.example.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.GitHubReleaseInfo
import com.example.util.OneOsGitHubUpdater
import java.util.Locale

/**
 * Clean frosted blur in-app update dialog adapting to Dark Mode (#000000 / #131314)
 * and Light Mode (#ECEEF2 / #E4E7EC) with Rabbit AI cyan-to-purple accent styling.
 */
@Composable
fun AppUpdateDialog(
    release: GitHubReleaseInfo,
    isDark: Boolean,
    isArabic: Boolean,
    downloadProgress: Float?,
    downloadedMb: Float,
    totalMb: Float,
    isAlreadyDownloaded: Boolean,
    awaitingInstallPermission: Boolean,
    errorMessage: String?,
    onUpdateOrInstallClick: () -> Unit,
    onDismiss: () -> Unit,
    userBucket: Int? = null,
    isInstalling: Boolean = false
) {
    val isDownloading = downloadProgress != null && !isAlreadyDownloaded
    val isBusy = isDownloading || isInstalling
    val clampedPercent = ((downloadProgress ?: 0f) * 100f).toInt().coerceIn(0, 100)
    val installedVersion = remember { OneOsGitHubUpdater.installedVersionName() }
    val installedBuildCode = remember { OneOsGitHubUpdater.installedVersionCode() }
    val displayVersion = release.normalizedVersion.ifBlank {
        OneOsGitHubUpdater.normalizeVersion(release.tagName)
    }

    val cyanToPurpleBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow)
        )
    }
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val textMuted = if (isDark) TextMuted else LightTextMuted
    val scrimColor = if (isDark) Color(0x88000000) else Color(0x70ECEEF2)
    val insetCardColor = if (isDark) Color(0xD1131314) else Color(0xD9E4E7EC)
    val subtleStroke = if (isDark) Color(0x1FFFFFFF) else Color(0x1F131314)

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isBusy,
            dismissOnClickOutside = !isBusy
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (dialogWindow != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    blurBehindRadius = 48
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!isBusy) onDismiss()
                }
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            RealLiquidGlassSurface(
                isDark = isDark,
                shape = RoundedCornerShape(28.dp),
                isHighlighted = true,
                blurRadiusPx = 44f,
                shadowElevation = if (isDark) 18.dp else 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Consume taps inside card */ }
                    .testTag("app_update_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDark) Color(0xD1131314) else Color(0xD9E4E7EC))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header badge: Update Available • vX.X.X
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ZynxCyanGlow.copy(alpha = if (isDark) 0.16f else 0.22f),
                                            ZynxVioletGlow.copy(alpha = if (isDark) 0.18f else 0.20f)
                                        )
                                    )
                                )
                                .border(
                                    width = 0.8.dp,
                                    brush = cyanToPurpleBrush,
                                    shape = RoundedCornerShape(50.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("app_update_badge")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(cyanToPurpleBrush)
                            )
                            Text(
                                text = if (isArabic) {
                                    "تحديث متاح • ${OneOsGitHubUpdater.formatDisplayVersion(displayVersion)}"
                                } else {
                                    "Update Available • ${OneOsGitHubUpdater.formatDisplayVersion(displayVersion)}"
                                },
                                color = textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            ZynxCyanGlow.copy(alpha = 0.18f),
                                            ZynxVioletGlow.copy(alpha = 0.22f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isAlreadyDownloaded) {
                                    Icons.Default.InstallMobile
                                } else {
                                    Icons.Default.SystemUpdate
                                },
                                contentDescription = if (isArabic) "تحديث التطبيق" else "App update",
                                tint = if (isDark) ZynxCyanGlow else ZynxElectricBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Title + version comparison pill
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = release.title.ifBlank { "Rabbit AI · ${OneOsGitHubUpdater.formatDisplayVersion(displayVersion)}" },
                            color = textPrimary,
                            fontFamily = OrbitronFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val currentLabel = OneOsGitHubUpdater.formatDisplayVersion(installedVersion)
                            val targetLabel = OneOsGitHubUpdater.formatDisplayVersion(displayVersion)
                            Text(
                                text = if (release.versionCode > 0) {
                                    "$currentLabel ($installedBuildCode) → $targetLabel (Build ${release.versionCode})"
                                } else {
                                    "$currentLabel → $targetLabel"
                                },
                                color = if (isDark) ZynxCyanGlow else ZynxElectricBlue,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (release.apkSizeMb > 0f) {
                                Text(
                                    text = "• ${String.format(Locale.US, "%.1f", release.apkSizeMb)} MB",
                                    color = textMuted,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (release.rolloutPercent in 1..100) {
                            val bucketSuffix = userBucket?.let { " • Bucket #$it" }.orEmpty()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (isDark) Color(0x16FFFFFF) else Color(0x12131314))
                                    .border(0.6.dp, subtleStroke, RoundedCornerShape(50.dp))
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                                    .testTag("app_update_rollout_badge")
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "نسبة الإطلاق ${release.rolloutPercent}%${userBucket?.let { " • رقمك #$it" }.orEmpty()}"
                                    } else {
                                        "Rollout ${release.rolloutPercent}%$bucketSuffix"
                                    },
                                    color = textSecondary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Scrollable release notes
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(insetCardColor)
                            .border(0.6.dp, subtleStroke, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "ملاحظات الإصدار" else "What's New",
                            color = textMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp, max = 210.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = release.changelog.ifBlank {
                                    if (isArabic) "تحسينات في الأداء وإصلاحات للأخطاء."
                                    else "Performance improvements, bug fixes, and the latest Rabbit AI features."
                                },
                                color = textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.5.sp,
                                modifier = Modifier.testTag("app_update_release_notes")
                            )
                        }
                    }

                    // Download progress bar + percentage text
                    AnimatedVisibility(
                        visible = isDownloading,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(insetCardColor)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "جارٍ تنزيل التحديث..." else "Downloading update...",
                                    color = textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$clampedPercent%",
                                    color = if (isDark) ZynxCyanGlow else ZynxElectricBlue,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("app_update_progress_percent")
                                )
                            }

                            // Custom cyan-to-purple gradient linear progress bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(textMuted.copy(alpha = 0.22f))
                                    .testTag("app_update_progress_bar")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((downloadProgress ?: 0f).coerceIn(0.02f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cyanToPurpleBrush)
                                )
                            }

                            Text(
                                text = "${String.format(Locale.US, "%.1f", downloadedMb)} MB / ${String.format(Locale.US, "%.1f", totalMb)} MB",
                                color = textMuted,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // Permission guidance banner
                    AnimatedVisibility(visible = awaitingInstallPermission && !isDownloading) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isDark) ZynxElectricBlue.copy(alpha = 0.16f)
                                    else ZynxElectricBlue.copy(alpha = 0.12f)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = if (isArabic) "إذن التثبيت" else "Install permission",
                                tint = if (isDark) ZynxCyanGlow else ZynxElectricBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isArabic) {
                                    "اسمح بـ «تثبيت التطبيقات غير المعروفة» في الإعدادات ليبدأ التثبيت تلقائياً عند العودة."
                                } else {
                                    "Allow \"Install unknown apps\" in Settings — installation will start automatically when you return."
                                },
                                color = textPrimary,
                                fontSize = 11.5.sp,
                                lineHeight = 15.5.sp
                            )
                        }
                    }

                    // Error feedback banner
                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank() && !isDownloading) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x24EF4444))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = if (isArabic) "خطأ في التحديث" else "Update error",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    // Actions: Primary ("Update Now" / "Install Update") + Secondary ("Later")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Later button
                        Box(
                            modifier = Modifier
                                .weight(0.75f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isDark) Color(0x18FFFFFF) else Color(0x14131314)
                                )
                                .clickable(enabled = !isBusy) { onDismiss() }
                                .padding(horizontal = 12.dp)
                                .testTag("app_update_later_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "لاحقاً" else "Later",
                                color = if (isBusy) textMuted.copy(alpha = 0.5f) else textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        // Primary Update Now / Install Update button
                        val canClickPrimary = !isBusy && (isAlreadyDownloaded || !release.apkDownloadUrl.isNullOrBlank())
                        Box(
                            modifier = Modifier
                                .weight(1.25f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .shadow(
                                    elevation = if (canClickPrimary) 10.dp else 0.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = ZynxElectricBlue.copy(alpha = 0.35f),
                                    spotColor = ZynxVioletGlow.copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (canClickPrimary) cyanToPurpleBrush
                                    else Brush.horizontalGradient(
                                        listOf(
                                            textMuted.copy(alpha = 0.25f),
                                            textMuted.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                                .clickable(enabled = canClickPrimary) { onUpdateOrInstallClick() }
                                .padding(horizontal = 14.dp)
                                .testTag("app_update_primary_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = textPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "$clampedPercent%" else "Downloading $clampedPercent%",
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                } else if (isInstalling) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = textPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "جارٍ تجهيز المثبت..." else "Preparing 1-tap installer...",
                                        color = textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isAlreadyDownloaded) {
                                            Icons.Default.InstallMobile
                                        } else {
                                            Icons.Default.Download
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isAlreadyDownloaded -> if (isArabic) "تثبيت التحديث" else "Install Update"
                                            release.apkDownloadUrl.isNullOrBlank() -> if (isArabic) "لا يوجد ملف APK" else "No APK Asset"
                                            else -> if (isArabic) "تحديث الآن" else "Update Now"
                                        },
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
