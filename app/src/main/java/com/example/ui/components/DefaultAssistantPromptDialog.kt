package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * First-download & settings modal asking the user to make Rabbit AI their Default AI Assistant
 * so long-pressing the physical Side / Power button launches the Siri/Bixby edge-line bar automatically.
 */
@Composable
fun DefaultAssistantPromptDialog(
    isArabic: Boolean,
    sideButtonGuideText: String,
    detectedSideButtonDeviceLabel: String,
    isAlreadyDefaultAssistant: Boolean,
    onSetDefaultAssistant: () -> Unit,
    onOpenSideButtonSettings: () -> Unit,
    onTestWakeup: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val innerChipBg = if (isDark) SurfaceHighlight else LightSurfaceElevated

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        RealLiquidGlassSurface(
            isDark = isDark,
            shape = RoundedCornerShape(28.dp),
            isHighlighted = true,
            shadowElevation = if (isDark) 8.dp else 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("default_assistant_prompt_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0x2200F0FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        RabbitBrandLogo(size = 30.dp, framed = false, animateGlow = true)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "اجعل رابيت المساعد الافتراضي" else "Set Rabbit AI as Default Assistant",
                            color = textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) {
                                "الاستيقاظ الفوري بالضغط المطول على الزر الجانبي"
                            } else {
                                "Side-Button Long Press Wake-Up • $detectedSideButtonDeviceLabel"
                            },
                            color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isArabic) {
                        "اسمح لـ Rabbit AI أن يكون المساعد الرقمي الافتراضي على هاتفك. عند الضغط مطولاً على الزر الجانبي، تظهر موجة مائية حية ويُفتح شريط المساعد الزجاجي مع التسجيل الصوتي تلقائياً."
                    } else {
                        "Allow Rabbit AI as your phone's Default AI Assistant. When you long-press your Side/Power button, a live water wave ripples outward and the frosted voice bar pops up listening automatically."
                    },
                    color = textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDark) Color(0x1838BDF8) else LightSurfaceElevated)
                        .padding(12.dp)
                ) {
                    Text(
                        text = sideButtonGuideText,
                        color = if (isDark) Color(0xFFBAE6FD) else Color(0xFF0369A1),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onSetDefaultAssistant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("set_default_assistant_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00F0FF),
                        contentColor = Color(0xFF131314)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAlreadyDefaultAssistant) {
                            if (isArabic) "المساعد الرقمي الافتراضي مُفعّل ✓ (تغيير)" else "Default Digital Assistant Active ✓ (Settings)"
                        } else {
                            if (isArabic) "إضافة كمساعد رقمي افتراضي" else "Add as Default Digital Assistant"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenSideButtonSettings,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_side_button_settings_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = innerChipBg,
                            contentColor = textPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "التطبيقات الافتراضية" else "Default Apps",
                            color = textPrimary,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = onTestWakeup,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_side_button_wakeup_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = innerChipBg,
                            contentColor = Color(0xFFA855F7)
                        )
                    ) {
                        Text(
                            text = if (isArabic) "تجربة الاستيقاظ" else "Test Wake-Up",
                            color = Color(0xFFA855F7),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("dismiss_assistant_prompt_button")
                ) {
                    Text(
                        text = if (isArabic) "لاحقاً" else "Maybe Later",
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
