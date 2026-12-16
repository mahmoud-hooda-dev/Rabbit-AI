package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.mobility.RabbitZoneCatalog
import com.example.ui.ChatSession
import com.example.ui.RabbitViewModel
import com.example.ui.screens.SupportFaqCatalog
import com.example.ui.screens.RichAiMarkdownContent
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightSurface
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
import com.example.util.AssistantRoleHelper
import com.example.util.RabbitDeviceActionExecutor
import com.example.util.rememberLiquidHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class OfflineCategorySection(
    val titleEn: String,
    val titleAr: String,
    val icon: ImageVector
) {
    CACHED_CHATS("Saved Chats", "المحادثات المحفوظة", Icons.Default.History),
    DEVICE_ACTIONS("Device Actions", "أوامر الجهاز", Icons.Default.Bolt),
    HUBS_AND_FAQ("Hubs & FAQ", "المحطات والأسئلة", Icons.Default.Place),
    OFFLINE_AUDITS("Saved Audits", "السجلات المحفوظة", Icons.Default.Eco)
}

internal fun filterOfflineSessions(sessions: List<ChatSession>, query: String): List<ChatSession> {
    val clean = query.trim().lowercase()
    if (clean.isBlank()) return sessions
    return sessions.filter { session ->
        session.title.lowercase().contains(clean) ||
            session.messages.any { msg -> msg.text.lowercase().contains(clean) }
    }
}

private data class OfflineQuickCommand(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val command: String,
    val icon: ImageVector,
    val accentColor: Color
)

private val OFFLINE_QUICK_COMMANDS = listOf(
    OfflineQuickCommand(
        id = "open_whatsapp",
        titleEn = "Open WhatsApp",
        titleAr = "فتح واتساب",
        subtitleEn = "Launch installed WhatsApp instantly",
        subtitleAr = "تشغيل تطبيق واتساب مباشرة بدون إنترنت",
        command = "Open WhatsApp",
        icon = Icons.Default.Forum,
        accentColor = Color(0xFF10D876)
    ),
    OfflineQuickCommand(
        id = "toggle_flashlight",
        titleEn = "Toggle Flashlight",
        titleAr = "تشغيل الكشاف",
        subtitleEn = "Hardware torch control via CameraManager",
        subtitleAr = "التحكم المباشر في كشاف الهاتف",
        command = "Turn on flashlight",
        icon = Icons.Default.FlashlightOn,
        accentColor = Color(0xFFFACC15)
    ),
    OfflineQuickCommand(
        id = "open_camera",
        titleEn = "Open Camera",
        titleAr = "فتح الكاميرا",
        subtitleEn = "Launch camera capture immediately",
        subtitleAr = "فتح الكاميرا فوراً",
        command = "Open Camera",
        icon = Icons.Default.CameraAlt,
        accentColor = Color(0xFF38BDF8)
    ),
    OfflineQuickCommand(
        id = "set_timer_5m",
        titleEn = "Set 5 Min Timer",
        titleAr = "مؤقت 5 دقائق",
        subtitleEn = "Start local system countdown timer",
        subtitleAr = "ضبط مؤقت عد تنازلي 5 دقائق",
        command = "Set a timer for 5 minutes",
        icon = Icons.Default.Alarm,
        accentColor = Color(0xFFA855F7)
    ),
    OfflineQuickCommand(
        id = "open_maps",
        titleEn = "Open Google Maps",
        titleAr = "فتح الخرائط",
        subtitleEn = "Open offline/cached maps application",
        subtitleAr = "تشغيل تطبيق خرائط جوجل",
        command = "Open Maps",
        icon = Icons.Default.Map,
        accentColor = Color(0xFF60A5FA)
    ),
    OfflineQuickCommand(
        id = "open_youtube",
        titleEn = "Open YouTube",
        titleAr = "فتح يوتيوب",
        subtitleEn = "Launch installed YouTube client",
        subtitleAr = "تشغيل تطبيق يوتيوب",
        command = "Open YouTube",
        icon = Icons.Default.PlayArrow,
        accentColor = Color(0xFFFB7185)
    )
)

@Composable
fun OfflineCategoryWorkspace(
    viewModel: RabbitViewModel,
    onBackToBarrier: () -> Unit,
    onRetryConnection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberLiquidHaptics()
    val isDark = LocalIsDarkTheme.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val isArabic by viewModel.isArabic.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val pastSessions by viewModel.pastSessions.collectAsState()
    val allReports by viewModel.allReports.collectAsState()
    val isSpeaking by viewModel.ttsManager.isSpeakingState.collectAsState()
    val requestedSectionIndex by viewModel.requestedOfflineSectionIndex.collectAsState()

    var selectedSection by remember {
        mutableStateOf(
            OfflineCategorySection.entries.getOrElse(requestedSectionIndex) {
                OfflineCategorySection.CACHED_CHATS
            }
        )
    }
    LaunchedEffect(requestedSectionIndex) {
        selectedSection = OfflineCategorySection.entries.getOrElse(requestedSectionIndex) {
            OfflineCategorySection.CACHED_CHATS
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var inspectingSession by remember { mutableStateOf<ChatSession?>(null) }

    val infinite = rememberInfiniteTransition(label = "OfflineHeaderGradient")
    val headerShift by infinite.animateFloat(
        initialValue = -60f,
        targetValue = 220f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "OfflineGradientShift"
    )

    val filteredSessions by remember(pastSessions, searchQuery) {
        derivedStateOf { filterOfflineSessions(pastSessions, searchQuery) }
    }
    val filteredHubs by remember(searchQuery) {
        derivedStateOf {
            val clean = searchQuery.trim().lowercase()
            if (clean.isBlank()) RabbitZoneCatalog.hubs
            else RabbitZoneCatalog.hubs.filter {
                it.name.lowercase().contains(clean) ||
                    it.district.lowercase().contains(clean) ||
                    it.description.lowercase().contains(clean)
            }
        }
    }
    val filteredFaqs by remember(searchQuery, isArabic) {
        derivedStateOf { SupportFaqCatalog.filter(searchQuery, isArabic) }
    }

    val surfaceColor = if (isDark) SurfaceElevated else LightSurfaceElevated
    val dividerColor = if (isDark) Color(0x18FFFFFF) else Color(0x14000000)
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (isDark) listOf(SurfaceDark, Color(0xFF0A0A0B), SurfaceElevated)
                    else listOf(LightBackground, Color(0xFFE4E7EC), Color(0xFFDCE0E6))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("offline_category_workspace")
    ) {
        // Header: Back + Rabbit AI | Offline Category + Retry Online
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                IconButton(
                    onClick = {
                        haptics.lightTick()
                        onBackToBarrier()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .testTag("offline_category_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back",
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(20.dp)
                    )
                }

                RabbitBrandLogo(
                    size = 24.dp,
                    framed = false,
                    animateGlow = false
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Rabbit AI",
                    color = textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.width(5.dp))

                Text(
                    text = "| Offline Category",
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF00F0FF),
                                Color(0xFF3B82F6),
                                Color(0xFF8B5CF6),
                                Color(0xFFEC4899),
                                Color(0xFF00F0FF)
                            ),
                            start = Offset(headerShift, 0f),
                            end = Offset(headerShift + 180f, 18f)
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isOnline) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x28F59E0B))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("offline_status_pill")
                    ) {
                        Text(
                            text = if (isArabic) "بدون إنترنت" else "Offline",
                            color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x223B82F6))
                        .clickable {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            haptics.click()
                            if (isOnline) {
                                onBackToBarrier()
                            } else {
                                onRetryConnection()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("offline_workspace_retry_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = if (isOnline) "Return Online" else "Retry Online",
                            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isOnline) {
                                if (isArabic) "الوضع المتصل" else "Online Mode"
                            } else {
                                if (isArabic) "اتصال" else "Go Online"
                            },
                            color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Room Cache Banner & Search Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp)
        ) {
            RealLiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                isDark = isDark,
                shape = RoundedCornerShape(18.dp),
                isHighlighted = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = "Offline Mode",
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isArabic) "وضع عدم الاتصال السريع (Room Cache)" else "Instant Offline Workspace (Room DB)",
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic)
                                "${pastSessions.size} محادثة محفوظة • استجابة فورية بدون شبكة"
                            else
                                "${pastSessions.size} cached chat sessions • Instant local retrieval",
                            color = textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (isArabic) "ابحث في المحادثات المحفوظة، المحطات، أو الأسئلة..."
                        else "Search cached chats, Cairo hubs, or FAQs...",
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Offline",
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Search",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }),
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = if (isDark) SurfaceHighlight else LightSurfaceElevated,
                    unfocusedContainerColor = surfaceColor,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal Section Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OfflineCategorySection.entries.forEach { section ->
                    val isSelected = selectedSection == section
                    val sectionTint = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) Color(0x2800F0FF) else surfaceColor
                            )
                            .clickable {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                haptics.lightTick()
                                selectedSection = section
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("offline_tab_${section.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = section.titleEn,
                                tint = if (isSelected) sectionTint else textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) section.titleAr else section.titleEn,
                                color = if (isSelected) sectionTint else textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main Scrollable Workspace Content
        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "OfflineSectionContent",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
        ) { section ->
            when (section) {
                OfflineCategorySection.CACHED_CHATS -> {
                    if (filteredSessions.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "No Cached Chats",
                                    tint = textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (isArabic) "لا توجد محادثات محفوظة مطابقة" else "No Saved Conversations Found",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isArabic)
                                        "كل محادثاتك مع رابيت يتم حفظها تلقائياً في Room لتصفحها هنا في أي وقت بدون إنترنت."
                                    else
                                        "All your Rabbit AI and Side-Button conversations are cached in Room so you can open them here anytime offline.",
                                    color = textSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredSessions, key = { it.id }) { session ->
                                val preview = session.messages.lastOrNull { !it.isUser }?.text
                                    ?: session.messages.lastOrNull()?.text.orEmpty()
                                val dateText = remember(session.timestamp) {
                                    SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()).format(Date(session.timestamp))
                                }

                                RealLiquidGlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            haptics.click()
                                            inspectingSession = session
                                        }
                                        .testTag("offline_chat_card_${session.id}"),
                                    isDark = isDark,
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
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
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                                contentDescription = null,
                                                tint = Color(0xFF00F0FF),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = session.title,
                                                color = textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                haptics.lightTick()
                                                viewModel.deleteSession(session.id)
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Session",
                                                tint = Color(0xFFFB7185),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }

                                    if (preview.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = preview,
                                            color = textSecondary,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${session.messages.size} messages • $dateText",
                                            color = Color(0xFF38BDF8),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (isArabic) "عرض المحادثة ←" else "Read Full Chat →",
                                            color = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    }
                                }
                            }
                        }
                    }
                }

                OfflineCategorySection.DEVICE_ACTIONS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(OFFLINE_QUICK_COMMANDS, key = { it.id }) { cmd ->
                            RealLiquidGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        haptics.click()
                                        val res = RabbitDeviceActionExecutor.tryExecuteQuickCommand(context, cmd.command)
                                        Toast.makeText(
                                            context,
                                            res?.localizedMessage(isArabic) ?: cmd.titleEn,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .testTag("offline_action_${cmd.id}"),
                                isDark = isDark,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cmd.accentColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = cmd.icon,
                                            contentDescription = cmd.titleEn,
                                            tint = cmd.accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) cmd.titleAr else cmd.titleEn,
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isArabic) cmd.subtitleAr else cmd.subtitleEn,
                                            color = textSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Launch",
                                        tint = cmd.accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        item {
                            RealLiquidGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        haptics.click()
                                        AssistantRoleHelper.openDefaultAssistantSettingsPage(context)
                                    },
                                isDark = isDark,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0x248B5CF6)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Assistant Settings",
                                            tint = Color(0xFFC084FC),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) "إعدادات المساعد الافتراضي" else "Default Assistant Settings",
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isArabic) "ضبط الزر الجانبي والاستيقاظ الفوري" else "Configure long-press side button wake-up",
                                            color = textSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Smartphone,
                                        contentDescription = "Open Settings",
                                        tint = Color(0xFFC084FC),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OfflineCategorySection.HUBS_AND_FAQ -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = if (isArabic) "دليل محطات رابيت (متاح بدون نت)" else "Rabbit Cairo & Giza Hubs (Offline Directory)",
                                color = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(filteredHubs, key = { it.id }) { hub ->
                            RealLiquidGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                isDark = isDark,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hub.name,
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = hub.district,
                                        color = Color(0xFF38BDF8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = hub.description,
                                    color = textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Scooters: ${hub.activeEscooters} • E-Bikes: ${hub.activeEbikes} • Speed Cap: ${hub.speedLimitKm} km/h",
                                    color = Color(0xFF10D876),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isArabic) "قواعد أمان السكوتر (بدون نت)" else "Scooter Safety Rules (Offline Guide)",
                                color = Color(0xFF10D876),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val safetyRules = listOf(
                            if (isArabic) "الحد الأقصى للسرعة 25 كم/ساعة • التزم بالمسار الآمن" else "25 km/h Software Speed Cap • Ride on paved lanes",
                            if (isArabic) "اركن عمودياً داخل المحطة الخضراء المعتمدة فقط" else "Park vertically inside green designated hubs only",
                            if (isArabic) "راكب واحد فقط لكل سكوتر وارتداء الخوذة موصى به" else "Single rider only • Helmet recommended on main avenues",
                            if (isArabic) "التقط صورة الركن لتأكيد إغلاق القفل وإيقاف العداد" else "Always capture parking photo to seal billing & lock"
                        )
                        items(safetyRules) { rule ->
                            RealLiquidGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                isDark = isDark,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10D876))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = rule,
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isArabic) "أدلة استكشاف الأعطال والأسئلة الشائعة" else "Offline Troubleshooting Guides & FAQ",
                                color = Color(0xFFA855F7),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val troubleshootingGuides = listOf(
                            Triple(
                                if (isArabic) "عطل مسح الـ QR أو القفل" else "Scratched QR / Jammed Lock",
                                if (isArabic) "أدخل الرقم التعريفي المطبوع أسفل الكود على المقود ثم افتح القفل عبر BLE في الطرفية." else "Enter the 6-digit serial under the QR sticker and trigger BLE handshake from Telematics.",
                                "RB-QR"
                            ),
                            Triple(
                                if (isArabic) "انحراف GPS عند بوابة AUC" else "GPS Drift at AUC / Tall Buildings",
                                if (isArabic) "تحقق من علامة الركن الخضراء، انتظر 8 ثوانٍ لمعايرة القمر الصناعي، ثم التقط صورة الركن." else "Confirm you are inside the green station box, wait 8s for GPS lock, and take the validation photo.",
                                "GPS-FIX"
                            )
                        )
                        items(troubleshootingGuides) { (title, steps, code) ->
                            RealLiquidGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                isDark = isDark,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = title,
                                            color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = code,
                                            color = if (isDark) Color(0xFF10D876) else Color(0xFF047857),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = steps,
                                        color = textSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }

                        items(filteredFaqs, key = { it.id }) { faq ->
                            RealLiquidGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                isDark = isDark,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFA855F7),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isArabic) faq.questionAr else faq.questionEn,
                                            color = textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isArabic) faq.answerAr else faq.answerEn,
                                        color = textSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }

                OfflineCategorySection.OFFLINE_AUDITS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (allReports.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) "لا توجد تقارير صيانة محفوظة بعد" else "No saved diagnostic audits yet.",
                                        color = textSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            items(allReports, key = { it.id }) { report ->
                                RealLiquidGlassSurface(
                                    modifier = Modifier.fillMaxWidth(),
                                    isDark = isDark,
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${report.vehicleSerial} • ${report.issueCategory}",
                                                color = if (isDark) Color(0xFF10D876) else Color(0xFF047857),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = report.serverAuditCode,
                                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                                fontSize = 11.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = report.problemQuery,
                                            color = textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = report.solutionFramework,
                                            color = textSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            maxLines = 4,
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

    // Cached Chat Transcript Reader Dialog (Read Offline or Play with Offline HD Voice!)
    inspectingSession?.let { session ->
        Dialog(
            onDismissRequest = { inspectingSession = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isDark) Color(0xCC000000) else Color(0x88000000))
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                RealLiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .heightIn(max = 640.dp),
                    isDark = isDark,
                    shape = RoundedCornerShape(26.dp),
                    isHighlighted = true
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    color = textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isArabic) "نسخة محفوظة محلياً في Room" else "Instant Room Offline Transcript",
                                    color = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
                                    fontSize = 11.5.sp
                                )
                            }
                            IconButton(onClick = { inspectingSession = null }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = dividerColor)
                        Spacer(modifier = Modifier.height(10.dp))

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(session.messages, key = { it.id }) { msg ->
                                val bubbleColor = if (msg.isUser) {
                                    if (isDark) Color(0x283B82F6) else Color(0x182563EB)
                                } else {
                                    if (isDark) Color(0x1400F0FF) else Color(0x120284C7)
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(bubbleColor)
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (msg.isUser) (if (isArabic) "أنت" else "You") else "Rabbit AI",
                                            color = if (msg.isUser) Color(0xFF60A5FA) else if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (!msg.isUser && msg.text.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0x2200F0FF))
                                                    .clickable {
                                                        if (isSpeaking) viewModel.ttsManager.stop()
                                                        else viewModel.ttsManager.speak(msg.text)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Speak",
                                                        tint = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isSpeaking) "Stop" else "Read Aloud",
                                                        color = if (isDark) Color(0xFF00F0FF) else Color(0xFF0284C7),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val rawContent = msg.diagnosticResult?.fullMarkdownResponse?.ifBlank { msg.text } ?: msg.text
                                    RichAiMarkdownContent(
                                        rawText = rawContent,
                                        isDark = isDark,
                                        primaryTextColor = textPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF2563EB))
                                    .clickable {
                                        viewModel.restoreSession(session)
                                        Toast.makeText(
                                            context,
                                            if (isArabic) "تم تجهيز المحادثة في الشاشة الرئيسية"
                                            else "Session staged for Main Chat",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        inspectingSession = null
                                    }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isArabic) "استعادة في المحادثة الرئيسية" else "Load into Main Chat",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
