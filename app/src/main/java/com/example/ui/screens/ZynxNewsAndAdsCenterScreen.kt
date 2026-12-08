package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ads.DismissibleScreenAdBanner
import com.example.data.remote.FeedFilterTab
import com.example.data.remote.ZynxAdBanner
import com.example.data.remote.ZynxComment
import com.example.data.remote.ZynxNewsPost
import com.example.data.remote.ZynxRemoteFeed
import com.example.data.remote.ZynxRemoteFeedService
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.components.ByMahmoudHeroSpotlight
import com.example.ui.components.springTouchBounce
import com.example.ui.theme.ColorOs17LiquidWaveBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics

/**
 * Dedicated "News & Community" screen backed by lightweight REST JSON endpoint.
 * Users browse official "✓ Mahmoud • Owner" posts, tap the Like ❤️ button (updating live count),
 * and write/submit real Comments 💬 under every post.
 */
@Composable
fun ZynxNewsAndAdsCenterScreen(
    viewModel: RabbitViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val isArabic by viewModel.isArabic.collectAsState()
    val remoteFeed by viewModel.remoteFeed.collectAsState()
    val isChecking by viewModel.isCheckingFeedUpdates.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val haptics = rememberLiquidHaptics()

    var selectedFilter by remember { mutableStateOf(FeedFilterTab.ALL) }

    LaunchedEffect(Unit) {
        viewModel.refreshRemoteFeedAndCheckUpdates(promptIfUpToDate = false)
    }

    val textPrimary = if (isDark) Color.White else LightTextPrimary
    val textSecondary = if (isDark) Color(0xFF94A3B8) else LightTextSecondary
    val cardBg = if (isDark) Color(0xEB070E22) else LightSurface
    val cardBorder = if (isDark) Color(0x3D00F0FF) else LightBorder

    val handleOpenUrl: (String) -> Unit = { url ->
        if (url.startsWith("zynxos://pro-plans", ignoreCase = true)) {
            viewModel.setTab(RabbitNavTab.PRO_SUBSCRIPTION)
        } else {
            try {
                val safeUri = Uri.parse(if (url.startsWith("http")) url else "https://rabbitmobility.com")
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, safeUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {}
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("news_community_screen")
        ) {
            ColorOs17LiquidWaveBackground(isDark = isDark, intensity = 0.9f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "الأخبار والمجتمع" else "News & Community",
                                color = textPrimary,
                                fontFamily = OrbitronFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = if (isArabic) {
                                    "المنشورات الرسمية لـ Mahmoud والتفاعل الحي"
                                } else {
                                    "Official announcements from Mahmoud & community discussions"
                                },
                                color = textSecondary,
                                fontSize = 11.5.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2800F0FF))
                                .border(1.dp, ZynxCyanGlow.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "LIVE FEED",
                                color = ZynxCyanGlow,
                                fontFamily = OrbitronFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Filter Tabs ("All", "Official News", "Promotions & Ads")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF0B142A) else Color(0xFFE2E8F0))
                            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                            .padding(4.dp)
                            .testTag("news_feed_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FeedFilterTab.entries.forEach { tab ->
                            val selected = selectedFilter == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxElectricBlue))
                                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable {
                                        haptics.lightTick()
                                        selectedFilter = tab
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("feed_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isArabic) tab.labelAr else tab.labelEn,
                                    color = if (selected) Color(0xFF040814) else textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Official News Feed Section (with Likes & Real Comments)
                    if (selectedFilter == FeedFilterTab.ALL || selectedFilter == FeedFilterTab.OFFICIAL_NEWS) {
                        remoteFeed.newsPosts.forEach { post ->
                            InteractiveNewsPostCard(
                                post = post,
                                isDark = isDark,
                                isArabic = isArabic,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                onToggleLike = {
                                    haptics.click()
                                    viewModel.toggleLikePost(post.id)
                                },
                                onAddComment = { commentText ->
                                    haptics.successRipple()
                                    viewModel.addCommentToPost(post.id, commentText)
                                }
                            )
                        }
                    }

                    // Promotions & Clickable Online Ad Banners Section
                    if (selectedFilter == FeedFilterTab.ALL || selectedFilter == FeedFilterTab.PROMOTIONS_AND_ADS) {
                        remoteFeed.adBanners.forEach { ad ->
                            PromoAdBannerCard(
                                ad = ad,
                                isDark = isDark,
                                onClick = {
                                    haptics.click()
                                    handleOpenUrl(ad.targetUrl)
                                }
                            )
                        }
                    }

                    // Non-intrusive dismissible AdMob banner at bottom of News & Community
                    DismissibleScreenAdBanner(
                        isProUser = billingState.isProEffective,
                        isDark = isDark,
                        testTag = "news_center_ad_banner"
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun InteractiveNewsPostCard(
    post: ZynxNewsPost,
    isDark: Boolean,
    isArabic: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    onToggleLike: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var showComments by remember { mutableStateOf(false) }
    var commentInput by remember { mutableStateOf("") }
    val haptics = rememberLiquidHaptics()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_post_${post.id}"),
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Author row: ✓ Mahmoud • Owner verified badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x2800F0FF))
                            .border(1.dp, ZynxCyanGlow.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified Owner",
                            tint = ZynxCyanGlow,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.author,
                                color = ZynxCyanGlow,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = post.category,
                            color = textSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF132244) else Color(0xFFE0F2FE))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = post.timestampLabel,
                        color = if (isDark) Color(0xFF93C5FD) else Color(0xFF0369A1),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Headline
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NewReleases,
                    contentDescription = null,
                    tint = Color(0xFF8B5CF6),
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = post.title,
                    color = textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Body
            Text(
                text = post.body,
                color = textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            HorizontalDivider(color = cardBorder.copy(alpha = 0.45f))

            // Action row: Like ❤️ and Comments 💬
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Like Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (post.isLikedByMe) Color(0x33EF4444) else Color(0x18FFFFFF))
                        .clickable { onToggleLike() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("news_like_button_${post.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (post.isLikedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (post.isLikedByMe) Color(0xFFEF4444) else Color(0xFF94A3B8),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${post.likesCount}",
                        color = if (post.isLikedByMe) Color(0xFFEF4444) else textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Comments Toggle Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showComments) Color(0x3300F0FF) else Color(0x18FFFFFF))
                        .clickable {
                            haptics.lightTick()
                            showComments = !showComments
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("news_comments_toggle_${post.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Comment,
                        contentDescription = "Comments",
                        tint = if (showComments) ZynxCyanGlow else Color(0xFF94A3B8),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${post.comments.size} ${if (isArabic) "تعليق" else "Comments"}",
                        color = if (showComments) ZynxCyanGlow else textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Real Comments Section
            AnimatedVisibility(visible = showComments) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // List of comments
                    if (post.comments.isNotEmpty()) {
                        post.comments.forEach { comment ->
                            CommentBubble(
                                comment = comment,
                                isDark = isDark,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }
                    } else {
                        Text(
                            text = if (isArabic) "لا توجد تعليقات بعد. كن أول من يعلق!" else "No comments yet. Be the first to reply!",
                            color = Color(0xFF64748B),
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    // Input Field to submit a real comment
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            placeholder = {
                                Text(
                                    text = if (isArabic) "اكتب تعليقاً..." else "Write a comment...",
                                    color = Color(0xFF64748B),
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("news_comment_input_${post.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ZynxCyanGlow,
                                unfocusedBorderColor = cardBorder,
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary
                            )
                        )

                        IconButton(
                            onClick = {
                                if (commentInput.isNotBlank()) {
                                    onAddComment(commentInput)
                                    commentInput = ""
                                }
                            },
                            enabled = commentInput.isNotBlank(),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (commentInput.isNotBlank()) ZynxCyanGlow else Color(0x2238BDF8))
                                .testTag("news_submit_comment_button_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send Comment",
                                tint = if (commentInput.isNotBlank()) Color(0xFF040814) else Color(0xFF64748B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentBubble(
    comment: ZynxComment,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (comment.isOwner) Color(0x2400F0FF) else if (isDark) Color(0xFF0A1224) else Color(0xFFEFF4FB))
            .border(
                1.dp,
                if (comment.isOwner) ZynxCyanGlow.copy(alpha = 0.4f) else Color(0x22FFFFFF),
                RoundedCornerShape(12.dp)
            )
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = comment.author,
                        color = if (comment.isOwner) ZynxCyanGlow else textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (comment.isOwner) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = ZynxCyanGlow,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Text(
                    text = comment.timestampLabel,
                    color = textSecondary.copy(alpha = 0.7f),
                    fontSize = 9.5.sp
                )
            }

            Text(
                text = comment.text,
                color = textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun PromoAdBannerCard(
    ad: ZynxAdBanner,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springTouchBounce()
            .clickable { onClick() }
            .testTag("promo_ad_${ad.id}"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0A1430),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(listOf(ZynxVioletGlow, ZynxCyanGlow))
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (ad.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = ad.imageUrl,
                    contentDescription = ad.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.35f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF8B5CF6))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = ad.badge,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Text(
                        text = "AD • PROMOTION",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = ad.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = ad.subtitle,
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxElectricBlue)))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${ad.ctaLabel} ↗",
                            color = Color(0xFF040814),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
