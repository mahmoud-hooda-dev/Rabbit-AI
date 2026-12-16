package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Lock
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EdgelessGradientFade
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ensureReadableFontColor
import com.example.ui.theme.parseCustomFontColor
import com.example.util.AiVoiceProfile
import com.example.util.rememberLiquidHaptics

data class GeminiModelOption(
    val id: String,
    val name: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val tag: String,
    val requiresPro: Boolean = false
)

val USER_STUDIO_MODELS = listOf(
    GeminiModelOption(
        id = "gemini-4-carbon",
        name = "Gemini 4 Carbon",
        subtitleEn = "Pro Flagship reasoning, full architecture synthesis & zero throttle",
        subtitleAr = "احترافي • أقصى قوة تحليل وهندسة برمجية بلا حدود",
        tag = "PRO • Carbon",
        requiresPro = true
    ),
    GeminiModelOption(
        id = "gemini-4-hydrogen",
        name = "Gemini 4 Hydrogen",
        subtitleEn = "Pro Next-gen flagship speed, multimodal vision & ultra-smart reasoning",
        subtitleAr = "احترافي • سرعة الجيل الرابع مع تحليل الصور والكاميرا",
        tag = "PRO • Hydrogen",
        requiresPro = true
    ),
    GeminiModelOption(
        id = "gemini-4-oxygen",
        name = "Gemini 4 Oxygen",
        subtitleEn = "Pro Real-time conversational clarity, multilingual & voice synthesis",
        subtitleAr = "احترافي • ذكاء محادثة فائق ودقة صوتية ولغوية عالية",
        tag = "PRO • Oxygen",
        requiresPro = true
    ),
    GeminiModelOption(
        id = "gemini-3.8-flash",
        name = "Gemini 3.8 Flash",
        subtitleEn = "Free Recommended frontier performance & lightning response",
        subtitleAr = "مجاني وموصى به • أداء رائد واستجابة فورية سريعة",
        tag = "Free • Recommended ⚡",
        requiresPro = false
    ),
    GeminiModelOption(
        id = "gemini-3.5-flash-lite",
        name = "Gemini 3.5 Flash Lite",
        subtitleEn = "Free Ultra-lightweight instant responses & high efficiency",
        subtitleAr = "مجاني • خفيف للغاية لاستجابات لحظية سريعة",
        tag = "Free • Ultra Fast 🚀",
        requiresPro = false
    )
)

data class ThemeColorOption(
    val hex: String,
    val nameEn: String,
    val nameAr: String,
    val color: Color
)

val USER_STUDIO_THEME_COLORS = listOf(
    ThemeColorOption("DEFAULT", "Auto (Default)", "افتراضي تلقائي", Color(0xFF10D876)),
    ThemeColorOption("#10D876", "Electric Mint", "نعناع رابيت", Color(0xFF10D876)),
    ThemeColorOption("#38BDF8", "Cyber Cyan", "أزرق سايبر", Color(0xFF38BDF8)),
    ThemeColorOption("#A3E635", "Energetic Lime", "ليموني نشط", Color(0xFFA3E635)),
    ThemeColorOption("#C084FC", "Radiant Violet", "بنفسجي نيون", Color(0xFFC084FC)),
    ThemeColorOption("#FBBF24", "Neon Gold", "ذهبي نيون", Color(0xFFFBBF24)),
    ThemeColorOption("#FB7185", "Sunset Rose", "وردي متألق", Color(0xFFFB7185))
)

data class FontSizeOption(
    val scale: Float,
    val labelEn: String,
    val labelAr: String,
    val previewSp: Int
)

val USER_STUDIO_FONT_SIZES = listOf(
    FontSizeOption(0.88f, "Small", "صغير", 12),
    FontSizeOption(1.00f, "Standard", "افتراضي", 14),
    FontSizeOption(1.15f, "Large", "كبير", 16),
    FontSizeOption(1.30f, "Extra Large", "كبير جداً", 18)
)

/**
 * Compact mobile section card shell (12.dp padding, 8.dp internal vertical spacing).
 */
@Composable
private fun UserStudioSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    isDark: Boolean = LocalIsDarkTheme.current,
    borderBrush: Brush? = null,
    modifier: Modifier = Modifier,
    headerBadge: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val shape = RoundedCornerShape(20.dp)

    RealLiquidGlassSurface(
        isDark = isDark,
        shape = shape,
        isHighlighted = borderBrush != null,
        shadowElevation = if (isDark) 4.dp else 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = title,
                            color = textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            color = textSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                if (headerBadge != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    headerBadge()
                }
            }

            content()
        }
    }
}

@Composable
private fun UserStudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    activeColor: Color,
    statusLabelOn: String,
    statusLabelOff: String,
    isDark: Boolean = LocalIsDarkTheme.current,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    val rowBg = if (isDark) SurfaceHighlight else LightSurfaceElevated
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val trackOffBg = if (isDark) Color(0xFF282A2C) else Color(0xFFCBD5E1)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .springTouchBounce(pressedScale = 0.97f)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .clickable { onToggle() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (checked) activeColor.copy(alpha = 0.18f) else Color(0x2864748B))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (checked) statusLabelOn else statusLabelOff,
                        color = if (checked) activeColor else textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = subtitle,
                color = textSecondary,
                fontSize = 10.5.sp,
                lineHeight = 14.5.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (checked) activeColor else trackOffBg)
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserStudioWindow(
    viewModel: RabbitViewModel,
    onClose: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val isArabic by viewModel.isArabic.collectAsState()
    val appConfig by viewModel.appConfig.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val currentTheme by viewModel.themeMode.collectAsState()
    val currentFontColorHex by viewModel.customFontColorHex.collectAsState()
    val currentFontSizeScale by viewModel.fontSizeScale.collectAsState()
    val currentAccentColorHex by viewModel.accentColorHex.collectAsState()
    val currentVoiceProfile by viewModel.selectedVoiceProfile.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isAiStreamingOrLoading by viewModel.isLoading.collectAsState()

    // Staged states: applied on "Apply & Save"
    var stagedModel by remember(appConfig.aiModel) { mutableStateOf(appConfig.aiModel) }
    var stagedTheme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var stagedFontColorHex by remember(currentFontColorHex) { mutableStateOf(currentFontColorHex) }
    var stagedFontSizeScale by remember(currentFontSizeScale) { mutableFloatStateOf(currentFontSizeScale) }
    var stagedAccentColorHex by remember(currentAccentColorHex) { mutableStateOf(currentAccentColorHex) }
    var stagedVoiceProfile by remember(currentVoiceProfile) { mutableStateOf(currentVoiceProfile) }

    var showApplySuccess by remember { mutableStateOf(false) }

    val isDark = LocalIsDarkTheme.current
    val screenBg = if (isDark) SurfaceDark else LightBackground
    val innerChipBg = if (isDark) SurfaceHighlight else LightSurfaceElevated
    val selectedChipBg = if (isDark) Color(0xFF282A2C) else Color.White.copy(alpha = 0.85f)
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary

    val stagedIsDark = when (stagedTheme) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isDark
    }
    val stagedFontColor = remember(stagedFontColorHex, stagedIsDark) {
        if (stagedFontColorHex.equals("DEFAULT", ignoreCase = true) || stagedFontColorHex.isBlank()) {
            if (stagedIsDark) TextPrimary else LightTextPrimary
        } else {
            val parsed = parseCustomFontColor(stagedFontColorHex, if (stagedIsDark) TextPrimary else LightTextPrimary)
            ensureReadableFontColor(parsed, stagedIsDark)
        }
    }
    val stagedAccentColor = remember(stagedAccentColorHex, stagedIsDark) {
        val autoAccent = if (stagedIsDark) Color(0xFF10D876) else Color(0xFF0D9458)
        if (stagedAccentColorHex.equals("DEFAULT", ignoreCase = true) || stagedAccentColorHex.isBlank()) {
            autoAccent
        } else {
            parseCustomFontColor(stagedAccentColorHex, autoAccent)
        }
    }

    BackHandler {
        onClose()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
            .testTag("user_studio_window"),
        color = screenBg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // --- TOP APP BAR ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        RabbitBrandLogo(
                            size = 40.dp,
                            framed = true,
                            animateGlow = true
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isArabic) "ستوديو المستخدم" else "User Studio",
                                    color = textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isDark) Color(0x2210D876) else Color(0x1E0D9458))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "ZynxOS 3",
                                        color = if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = if (isArabic) "تخصيص الذكاء الاصطناعي، الصوت، والمظهر" else "AI models, voice profile, appearance & typography",
                                color = textSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp).springTouchBounce()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = textSecondary
                        )
                    }
                }

                AnimatedVisibility(visible = showApplySuccess) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x2210D876))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Saved",
                                tint = if (isDark) Color(0xFF10D876) else Color(0xFF047857),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "تم تطبيق التعديلات وحفظها بنجاح! 🚀" else "Settings successfully applied & saved! 🚀",
                                color = if (isDark) Color(0xFF10D876) else Color(0xFF047857),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // --- COMPACT SCROLLABLE SECTIONS (10.dp spacing, 12.dp card padding) ---
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 0. DEFAULT AUTO ADAPTIVE SECTION
                    val isAutoActive = stagedFontColorHex.equals("DEFAULT", ignoreCase = true) &&
                        stagedAccentColorHex.equals("DEFAULT", ignoreCase = true)

                    UserStudioSectionCard(
                        icon = Icons.Default.AutoAwesome,
                        title = if (isArabic) "الوضع الافتراضي التلقائي" else "Default Auto Adaptive Profile",
                        subtitle = if (isArabic) {
                            "يضبط الألوان وتباين الخط تلقائياً مع وضع الليل والنهار"
                        } else {
                            "Automatically balances theme contrast and text clarity"
                        },
                        accentColor = Color(0xFF38BDF8),
                        borderBrush = Brush.horizontalGradient(
                            listOf(Color(0xFF10D876), Color(0xFF38BDF8))
                        ),
                        headerBadge = {
                            if (isAutoActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x3310D876))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "مُفعل ✓" else "Active ✓",
                                        color = Color(0xFF10D876),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(innerChipBg)
                                .clickable {
                                    haptics.successRipple()
                                    stagedFontColorHex = "DEFAULT"
                                    stagedAccentColorHex = "DEFAULT"
                                    stagedFontSizeScale = 1.0f
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Reset to Auto Default",
                                    tint = if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isArabic) "استعادة الإعدادات الافتراضية ✨" else "Reset to Auto Default ✨",
                                    color = textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // 0B. CURRENT CHAT PROGRESS OPTION
                    val userPromptCount = chatMessages.count { it.isUser }
                    val aiReplyCount = chatMessages.count { !it.isUser }
                    val isAnyStreaming = isAiStreamingOrLoading || chatMessages.any { it.isStreaming }
                    val studioChatProgress = when {
                        isAnyStreaming -> 0.65f
                        userPromptCount > 0 && aiReplyCount >= userPromptCount -> 1.0f
                        userPromptCount > 0 -> 0.45f
                        else -> 0.0f
                    }
                    UserStudioSectionCard(
                        icon = Icons.Default.Visibility,
                        title = if (isArabic) "تقدم المحادثة الحالية" else "Current Chat Progress",
                        subtitle = if (isArabic) {
                            "متابعة خط سير الرسائل بينك وبين الذكاء الاصطناعي"
                        } else {
                            "Track active User → AI conversation turns & response completion"
                        },
                        accentColor = Color(0xFF10D876),
                        modifier = Modifier.testTag("user_studio_chat_progress_card"),
                        headerBadge = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isAnyStreaming) Color(0x3338BDF8)
                                        else Color(0x3310D876)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${(studioChatProgress * 100).toInt()}%",
                                    color = if (isAnyStreaming) Color(0xFF38BDF8) else Color(0xFF10D876),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(innerChipBg)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "$userPromptCount أسئلة • $aiReplyCount ردود"
                                    } else {
                                        "$userPromptCount User • $aiReplyCount AI replies"
                                    },
                                    color = textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when {
                                        isAnyStreaming -> if (isArabic) "يكتب الآن..." else "Streaming live..."
                                        chatMessages.isNotEmpty() -> if (isArabic) "الرد جاهز" else "Complete"
                                        else -> if (isArabic) "جلسة جديدة" else "Ready to ask"
                                    },
                                    color = if (isAnyStreaming) Color(0xFF38BDF8) else Color(0xFF10D876),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            LinearProgressIndicator(
                                progress = { studioChatProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = Color(0xFF10D876),
                                trackColor = textSecondary.copy(alpha = 0.2f)
                            )
                        }
                    }

                    // 1. CHOOSE GEMINI MODEL
                    UserStudioSectionCard(
                        icon = Icons.Default.Psychology,
                        title = if (isArabic) "1. اختيار نموذج Gemini" else "1. Choose Gemini Model",
                        subtitle = if (isArabic) "اختر محرك الذكاء الاصطناعي المفضل" else "Select your reasoning & vision engine",
                        accentColor = stagedAccentColor
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            USER_STUDIO_MODELS.forEach { modelOpt ->
                                val isLocked = modelOpt.requiresPro && !billingState.isProEffective
                                val isSelected = !isLocked && stagedModel.equals(modelOpt.id, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) selectedChipBg else innerChipBg)
                                        .clickable {
                                            haptics.lightTick()
                                            if (isLocked) {
                                                viewModel.setTab(RabbitNavTab.PRO_SUBSCRIPTION)
                                                onClose()
                                            } else {
                                                stagedModel = modelOpt.id
                                            }
                                        }
                                        .padding(10.dp)
                                        .testTag("user_studio_model_${modelOpt.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = modelOpt.name,
                                                    color = when {
                                                        isSelected -> stagedAccentColor
                                                        else -> textPrimary
                                                    },
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(
                                                            when {
                                                                isSelected -> stagedAccentColor.copy(alpha = 0.2f)
                                                                isLocked -> Color(0x33F59E0B)
                                                                else -> Color(0x2238BDF8)
                                                            }
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = if (isLocked) "PRO 🔒" else modelOpt.tag,
                                                        color = when {
                                                            isSelected -> stagedAccentColor
                                                            isLocked -> Color(0xFFFBBF24)
                                                            else -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                        },
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (isArabic) modelOpt.subtitleAr else modelOpt.subtitleEn,
                                                color = textSecondary,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        if (isLocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Pro Locked",
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) stagedAccentColor
                                                        else (if (isDark) Color(0xFF282A2C) else Color(0xFFD5DAE2))
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. APP THEME MODE (Dark / Light / System)
                    UserStudioSectionCard(
                        icon = Icons.Default.ColorLens,
                        title = if (isArabic) "2. نمط الواجهة" else "2. Appearance Mode",
                        subtitle = if (isArabic) "التبديل بين الوضع الليلي والنهاري وتلقائي النظام" else "Switch between System, Dark, and Light themes",
                        accentColor = stagedAccentColor
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(innerChipBg)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                AppThemeMode.SYSTEM to ("⚙️ System" to "⚙️ النظام"),
                                AppThemeMode.DARK to ("🌙 Dark" to "🌙 ليلي"),
                                AppThemeMode.LIGHT to ("☀️ Light" to "☀️ نهاري")
                            ).forEach { (mode, titles) ->
                                val isSelected = stagedTheme == mode
                                val bgAnim by animateColorAsState(
                                    targetValue = if (isSelected) stagedAccentColor else Color.Transparent,
                                    label = "ModeBg"
                                )
                                val textAnim by animateColorAsState(
                                    targetValue = if (isSelected) Color(0xFF1F1F1F) else textSecondary,
                                    label = "ModeText"
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgAnim)
                                        .clickable {
                                            haptics.lightTick()
                                            stagedTheme = mode
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) titles.second else titles.first,
                                        color = textAnim,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 3. APP THEME COLORS (Accent Swatches)
                    UserStudioSectionCard(
                        icon = Icons.Default.Palette,
                        title = if (isArabic) "3. ألوان التطبيق التمييزية" else "3. Accent Palette",
                        subtitle = if (isArabic) "خصص لون الأزرار والتحديدات التفاعلية" else "Customize primary highlight and button glow colors",
                        accentColor = stagedAccentColor
                    ) {
                        if (stagedTheme == AppThemeMode.LIGHT) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x1810D876))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "☀️ الوضع النهاري: يتم تكييف التباين تلقائياً للوضوح" else "☀️ Light Mode active: Contrast calibrated automatically",
                                    color = if (isDark) Color(0xFF10D876) else Color(0xFF047857),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            USER_STUDIO_THEME_COLORS.forEach { option ->
                                val isSelected = stagedAccentColorHex.equals(option.hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) selectedChipBg else innerChipBg)
                                        .clickable {
                                            haptics.lightTick()
                                            stagedAccentColorHex = option.hex
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(option.color),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isArabic) option.nameAr else option.nameEn,
                                            color = if (isSelected) option.color else textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. FONT SIZE SCALE
                    UserStudioSectionCard(
                        icon = Icons.Default.FormatSize,
                        title = if (isArabic) "4. حجم الخط" else "4. Typography Scale",
                        subtitle = if (isArabic) "تحكم في حجم النصوص داخل المحادثات والقوائم" else "Adjust message and UI readability scale",
                        accentColor = stagedAccentColor
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(innerChipBg)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            USER_STUDIO_FONT_SIZES.forEach { fontOpt ->
                                val isSelected = kotlin.math.abs(stagedFontSizeScale - fontOpt.scale) < 0.05f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) stagedAccentColor else Color.Transparent)
                                        .clickable {
                                            haptics.lightTick()
                                            stagedFontSizeScale = fontOpt.scale
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "Aa",
                                            fontSize = fontOpt.previewSp.sp,
                                            color = if (isSelected) Color(0xFF1F1F1F) else textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isArabic) fontOpt.labelAr else fontOpt.labelEn,
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color(0xFF1F1F1F) else textSecondary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. FONT COLOR PALETTE
                    UserStudioSectionCard(
                        icon = Icons.Default.FormatColorText,
                        title = if (isArabic) "5. لون الخط" else "5. Text Ink Color",
                        subtitle = if (isArabic) "اختر درجة لون النصوص المريحة لعينيك" else "Pick custom chat ink color or keep Auto",
                        accentColor = stagedFontColor
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PRESET_FONT_COLORS.forEach { preset ->
                                val isSelected = stagedFontColorHex.equals(preset.hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) selectedChipBg else innerChipBg)
                                        .clickable {
                                            haptics.lightTick()
                                            stagedFontColorHex = preset.hex
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(preset.color),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = if (preset.hex == "#FFFFFF") Color.Black else Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isArabic) preset.nameAr else preset.nameEn,
                                            color = if (isSelected) ensureReadableFontColor(preset.color, isDark) else textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. AI HUMAN VOICE PROFILE (GEMINI NEURAL)
                    UserStudioSectionCard(
                        icon = Icons.Default.RecordVoiceOver,
                        title = if (isArabic) "6. صوت الذكاء الاصطناعي (Gemini)" else "6. Gemini Neural Voice",
                        subtitle = if (isArabic) "اختر نبرة الصوت العصبي لقراءة الإجابات" else "Select your live Gemini neural voice timbre",
                        accentColor = stagedAccentColor
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            AiVoiceProfile.entries.forEach { profile ->
                                val isSelected = stagedVoiceProfile == profile
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) selectedChipBg else innerChipBg)
                                        .clickable {
                                            haptics.lightTick()
                                            stagedVoiceProfile = profile
                                        }
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) stagedAccentColor
                                                        else (if (isDark) Color(0xFF282A2C) else Color(0xFFD5DAE2))
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = if (isArabic) profile.arabicName else profile.displayName,
                                                        color = textPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(Color(0x2238BDF8))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = profile.preferredGender.replaceFirstChar { it.uppercase() },
                                                            color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (isArabic) profile.descriptionAr else profile.descriptionEn,
                                                    color = textSecondary,
                                                    fontSize = 10.5.sp,
                                                    lineHeight = 14.sp,
                                                    maxLines = 2
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) stagedAccentColor.copy(alpha = 0.2f) else selectedChipBg)
                                                .clickable {
                                                    haptics.lightTick()
                                                    viewModel.previewVoice(profile)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Test voice",
                                                    tint = if (isSelected) stagedAccentColor else (if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isArabic) "تجربة" else "Test",
                                                    color = if (isSelected) stagedAccentColor else textPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7. ZYNXOS 3 HOME SCREEN WIDGET STYLE SELECTOR
                    val currentHomeStyle by viewModel.homeScreenStyle.collectAsState()
                    UserStudioSectionCard(
                        icon = Icons.Default.AutoAwesome,
                        title = if (isArabic) "7. نمط الشاشة الرئيسية (ZynxOS 3)" else "7. Home Screen Widget Style (ZynxOS 3)",
                        subtitle = if (isArabic) "اختر تصميم البطاقات على الشاشة الرئيسية" else "Pick Focused, Modular Widgets Grid, or Telemetry layout",
                        accentColor = Color(0xFF8B5CF6)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.ui.HomeScreenStyle.entries.forEach { styleOption ->
                                val selected = currentHomeStyle == styleOption
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .springTouchBounce()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) Color(0x248B5CF6) else innerChipBg)
                                        .clickable {
                                            haptics.lightTick()
                                            viewModel.setHomeScreenStyle(styleOption)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) styleOption.titleAr else styleOption.titleEn,
                                        color = if (selected) Color(0xFFA855F7) else textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // 8. LIVE INTERACTIVE PREVIEW CARD
                    val previewContainerBg = when (stagedTheme) {
                        AppThemeMode.LIGHT -> Color(0xFFECEEF2)
                        else -> SurfaceHighlight
                    }
                    UserStudioSectionCard(
                        icon = Icons.Default.Visibility,
                        title = if (isArabic) "8. معاينة حية للإعدادات" else "8. Live Style Preview",
                        subtitle = if (isArabic) "عرض مباشر للخط واللون المختار" else "Real-time snapshot of your selected styles",
                        accentColor = stagedAccentColor
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(previewContainerBg)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ZynxOS 3 • User Studio",
                                    color = stagedFontColor,
                                    fontSize = (14 * stagedFontSizeScale).sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(stagedAccentColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = stagedModel.substringAfterLast("-").uppercase(),
                                        color = stagedAccentColor,
                                        fontSize = (11 * stagedFontSizeScale).sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = if (isArabic) {
                                    "هذه المعاينة توضح حجم الخط ولونه، النمط المختار، واللون التمييزي لتطبيق رابيت AI."
                                } else {
                                    "This sample reflects your selected font scale, ink color, theme contrast, and accent palette."
                                },
                                color = stagedFontColor.copy(alpha = 0.9f),
                                fontSize = (13 * stagedFontSizeScale).sp,
                                lineHeight = (18 * stagedFontSizeScale).sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                // --- BOTTOM ACTION BAR (COMPACT FROSTED GLASS) ---
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    shadowElevation = if (isDark) 8.dp else 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onClose,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .springTouchBounce(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = innerChipBg,
                                contentColor = textPrimary
                            )
                        ) {
                            Text(
                                text = if (isArabic) "إغلاق" else "Close",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                haptics.successRipple()
                                viewModel.applyUserStudioSettings(
                                    model = stagedModel,
                                    themeMode = stagedTheme,
                                    fontColorHex = stagedFontColorHex,
                                    fontSizeScale = stagedFontSizeScale,
                                    accentColorHex = stagedAccentColorHex,
                                    voiceProfile = stagedVoiceProfile
                                )
                                showApplySuccess = true
                            },
                            modifier = Modifier
                                .weight(1.75f)
                                .heightIn(min = 48.dp)
                                .springTouchBounce()
                                .testTag("user_studio_apply_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = stagedAccentColor,
                                contentColor = Color.Black
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Apply",
                                    tint = Color.Black,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "تطبيق وحفظ" else "Apply & Save",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.Black,
                                    maxLines = 1,
                                    softWrap = false,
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
