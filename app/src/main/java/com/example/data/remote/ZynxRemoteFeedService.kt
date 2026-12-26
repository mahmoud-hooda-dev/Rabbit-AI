package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class FeedFilterTab(val labelEn: String, val labelAr: String) {
    ALL("All", "الكل"),
    OFFICIAL_NEWS("Official News", "الأخبار الرسمية"),
    PROMOTIONS_AND_ADS("Promotions & Ads", "العروض والإعلانات")
}

data class ZynxComment(
    val id: String,
    val author: String,
    val text: String,
    val timestampLabel: String = "Just now",
    val isOwner: Boolean = false
)

data class ZynxNewsPost(
    val id: String,
    val title: String,
    val body: String,
    val author: String = "Mahmoud • Owner",
    val category: String = "Official News",
    val timestampLabel: String = "Just now",
    val likesCount: Int = 24,
    val isLikedByMe: Boolean = false,
    val comments: List<ZynxComment> = defaultCommentsFor(id)
)

data class ZynxAdBanner(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String = "Sponsored • Online Ad",
    val imageUrl: String = "",
    val ctaLabel: String = "Learn More",
    val targetUrl: String = "https://rabbitmobility.com"
)

data class ZynxRemoteFeed(
    val latestVersion: String = "3.0.0",
    val bannerImageUrl: String = "",
    val changelog: String = "ZynxOS 3 introduces ColorOS 17 liquid-glass ribbons, solid navigation surfaces, and Rabbit 4 Helium, Carbon, Hydrogen, 3.5 Flash & Rabbit Pro Max.",
    val updateUrl: String = "https://play.google.com/store",
    val newsPosts: List<ZynxNewsPost> = defaultNewsPosts(),
    val adBanners: List<ZynxAdBanner> = defaultAdBanners(),
    val isFromNetwork: Boolean = false,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

fun defaultCommentsFor(postId: String): List<ZynxComment> = when (postId) {
    "news_zynxos3_launch" -> listOf(
        ZynxComment(
            id = "c_1",
            author = "Ahmed (Fleet Manager)",
            text = "The ColorOS 17 liquid-glass styling and solid menu bar look incredible! Very fluid.",
            timestampLabel = "2h ago",
            isOwner = false
        ),
        ZynxComment(
            id = "c_2",
            author = "Mahmoud • Owner",
            text = "Thank you! All OTA APK updates are now streamed live directly with real package installation.",
            timestampLabel = "1h ago",
            isOwner = true
        )
    )
    "news_pro_models" -> listOf(
        ZynxComment(
            id = "c_3",
            author = "Nour (Engineering Lead)",
            text = "Rabbit 4 Carbon code architecture and Rabbit Pro Max multimodal analysis are blazing fast.",
            timestampLabel = "3h ago",
            isOwner = false
        )
    )
    else -> emptyList()
}

fun defaultNewsPosts(): List<ZynxNewsPost> = listOf(
    ZynxNewsPost(
        id = "news_zynxos3_launch",
        title = "Welcome to ZynxOS 3 | By Mahmoud",
        body = "We rebuilt the shell with deep navy ColorOS 17 liquid-glass waves, solid zero-bleed navigation drawers, Orbitron typography, and real OneOS-style GitHub OTA APK delivery.",
        author = "Mahmoud • Owner",
        category = "Release Notes",
        timestampLabel = "v3.0.0 Launch",
        likesCount = 48,
        isLikedByMe = false
    ),
    ZynxNewsPost(
        id = "news_pro_models",
        title = "Rabbit 4 Helium, Carbon, Hydrogen & Rabbit Pro Max Are Live",
        body = "Switch between Rabbit 4 Helium (instant), Rabbit 4 Carbon (complex questions), Rabbit 4 Hydrogen, Rabbit 3.5 Flash, and Rabbit Pro Max — all free for a limited time.",
        author = "Mahmoud • Owner",
        category = "AI Engine",
        timestampLabel = "Updated Today",
        likesCount = 35,
        isLikedByMe = true
    )
)

fun defaultAdBanners(): List<ZynxAdBanner> = listOf(
    ZynxAdBanner(
        id = "ad_pro_launch",
        title = "Rabbit Mobility AI Pro — Best Value 300 EGP / 2 Years",
        subtitle = "Save 58% (only 12.50 EGP/mo) and enjoy Liquid Glass FX, early updates & an ad-free Rabbit AI workspace.",
        badge = "Promotions & Ads",
        imageUrl = "",
        ctaLabel = "Explore Pro Plans",
        targetUrl = "zynxos://pro-plans"
    ),
    ZynxAdBanner(
        id = "ad_cairo_hubs",
        title = "Zero-Emission Commutes Across Cairo & Giza Hubs",
        subtitle = "Ride with 40–60% faster micro-transit in Zamalek, New Cairo AUC Gate 4, Maadi & Sheikh Zayed.",
        badge = "Partner Spotlight",
        imageUrl = "",
        ctaLabel = "Visit Cairo Hubs",
        targetUrl = "https://rabbitmobility.com"
    )
)

/**
 * Pure HTTP JSON feed client (`HttpURLConnection`, zero Firebase) for the
 * "News & Community" server, user likes & comments, and dynamic update banner.
 */
object ZynxRemoteFeedService {
    const val CURRENT_VERSION = "3.0.0"

    // Configurable News Server REST JSON endpoint supporting Supabase / GitHub Gist / HTTP
    const val NEWS_SERVER_URL =
        "https://gist.githubusercontent.com/mahmouddodda2011mm/zynxos-feed/raw/zynxos3_feed.json"
    const val REMOTE_FEED_URL = NEWS_SERVER_URL

    private const val PREFS_NAME = "zynx_remote_feed_prefs"
    private const val KEY_CACHED_JSON = "cached_feed_json"

    fun fallbackFeed(): ZynxRemoteFeed = ZynxRemoteFeed(
        latestVersion = CURRENT_VERSION,
        bannerImageUrl = "",
        changelog = "ZynxOS 3.0.0 • ColorOS 17 Liquid-Glass Shell, Solid Menus, and Rabbit Mobility AI Pro.",
        newsPosts = defaultNewsPosts(),
        adBanners = defaultAdBanners(),
        isFromNetwork = false
    )

    fun loadCachedOrFallback(context: Context): ZynxRemoteFeed {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_CACHED_JSON, null)
        return if (!cached.isNullOrBlank()) {
            parseFeedJson(cached, isFromNetwork = false) ?: fallbackFeed()
        } else {
            fallbackFeed()
        }
    }

    fun saveFeedToCache(context: Context, feed: ZynxRemoteFeed) {
        val jsonStr = buildFullGistJson(feed)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CACHED_JSON, jsonStr)
            .apply()
    }

    suspend fun fetchRemoteFeed(
        context: Context,
        feedUrl: String = NEWS_SERVER_URL
    ): ZynxRemoteFeed = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 7_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "RabbitAI-NewsCommunity/$CURRENT_VERSION Android")
            }
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val parsed = parseFeedJson(raw, isFromNetwork = true)
                if (parsed != null) {
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_CACHED_JSON, raw)
                        .apply()
                    return@withContext parsed
                }
            }
        } catch (_: Exception) {
            // Graceful offline / preview fallback
        } finally {
            conn?.disconnect()
        }
        loadCachedOrFallback(context)
    }

    suspend fun syncLikeOrCommentToServer(
        serverUrl: String = NEWS_SERVER_URL,
        payloadJson: String
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(serverUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "RabbitAI-NewsCommunity/$CURRENT_VERSION")
            }
            conn.outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        }.getOrDefault(false)
    }

    fun parseFeedJson(rawJson: String, isFromNetwork: Boolean = true): ZynxRemoteFeed? {
        return try {
            val root = JSONObject(rawJson)
            val latestVer = root.optString("latestVersion", CURRENT_VERSION)
                .removePrefix("v")
                .removePrefix("V")
                .ifBlank { CURRENT_VERSION }
            val bannerUrl = root.optString("bannerImageUrl", "").trim()
            val changelog = root.optString("changelog", fallbackFeed().changelog).trim()
            val updateUrl = root.optString("updateUrl", "https://play.google.com/store").trim()

            val newsArray = root.optJSONArray("newsPosts")
            val parsedNews = mutableListOf<ZynxNewsPost>()
            if (newsArray != null) {
                for (i in 0 until newsArray.length()) {
                    val obj = newsArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val body = obj.optString("body").trim()
                    if (title.isNotBlank() && body.isNotBlank()) {
                        val postId = obj.optString("id", "news_$i")
                        val likes = obj.optInt("likesCount", 10 + i * 3)
                        val isLiked = obj.optBoolean("isLikedByMe", false)

                        val commentsList = mutableListOf<ZynxComment>()
                        val commentsArr = obj.optJSONArray("comments")
                        if (commentsArr != null) {
                            for (cIdx in 0 until commentsArr.length()) {
                                val cObj = commentsArr.optJSONObject(cIdx) ?: continue
                                val cText = cObj.optString("text").trim()
                                if (cText.isNotBlank()) {
                                    commentsList.add(
                                        ZynxComment(
                                            id = cObj.optString("id", "c_${postId}_$cIdx"),
                                            author = cObj.optString("author", "User"),
                                            text = cText,
                                            timestampLabel = cObj.optString("timestampLabel", "Recently"),
                                            isOwner = cObj.optBoolean("isOwner", false)
                                        )
                                    )
                                }
                            }
                        } else {
                            commentsList.addAll(defaultCommentsFor(postId))
                        }

                        parsedNews.add(
                            ZynxNewsPost(
                                id = postId,
                                title = title,
                                body = body,
                                author = obj.optString("author", "Mahmoud • Owner").ifBlank { "Mahmoud • Owner" },
                                category = obj.optString("category", "Official News"),
                                timestampLabel = obj.optString("timestampLabel", "Live"),
                                likesCount = likes,
                                isLikedByMe = isLiked,
                                comments = commentsList
                            )
                        )
                    }
                }
            }

            val adsArray = root.optJSONArray("adBanners")
            val parsedAds = mutableListOf<ZynxAdBanner>()
            if (adsArray != null) {
                for (i in 0 until adsArray.length()) {
                    val obj = adsArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isNotBlank()) {
                        parsedAds.add(
                            ZynxAdBanner(
                                id = obj.optString("id", "ad_$i"),
                                title = title,
                                subtitle = obj.optString("subtitle", "").trim(),
                                badge = obj.optString("badge", "Promotions & Ads"),
                                imageUrl = obj.optString("imageUrl", "").trim(),
                                ctaLabel = obj.optString("ctaLabel", "Open").ifBlank { "Open" },
                                targetUrl = obj.optString("targetUrl", "https://rabbitmobility.com").trim()
                            )
                        )
                    }
                }
            }

            ZynxRemoteFeed(
                latestVersion = latestVer,
                bannerImageUrl = bannerUrl,
                changelog = changelog,
                updateUrl = updateUrl,
                newsPosts = if (parsedNews.isNotEmpty()) parsedNews else defaultNewsPosts(),
                adBanners = if (parsedAds.isNotEmpty()) parsedAds else defaultAdBanners(),
                isFromNetwork = isFromNetwork
            )
        } catch (_: Exception) {
            null
        }
    }

    fun buildFullGistJson(feed: ZynxRemoteFeed): String {
        val root = JSONObject().apply {
            put("latestVersion", feed.latestVersion.removePrefix("v").removePrefix("V"))
            put("bannerImageUrl", feed.bannerImageUrl)
            put("changelog", feed.changelog)
            put("updateUrl", feed.updateUrl)
            put(
                "newsPosts",
                JSONArray().apply {
                    feed.newsPosts.forEach { post ->
                        put(
                            JSONObject().apply {
                                put("id", post.id)
                                put("title", post.title)
                                put("body", post.body)
                                put("author", post.author)
                                put("category", post.category)
                                put("timestampLabel", post.timestampLabel)
                                put("likesCount", post.likesCount)
                                put("isLikedByMe", post.isLikedByMe)
                                put(
                                    "comments",
                                    JSONArray().apply {
                                        post.comments.forEach { c ->
                                            put(
                                                JSONObject().apply {
                                                    put("id", c.id)
                                                    put("author", c.author)
                                                    put("text", c.text)
                                                    put("timestampLabel", c.timestampLabel)
                                                    put("isOwner", c.isOwner)
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )
            put(
                "adBanners",
                JSONArray().apply {
                    feed.adBanners.forEach { ad ->
                        put(
                            JSONObject().apply {
                                put("id", ad.id)
                                put("title", ad.title)
                                put("subtitle", ad.subtitle)
                                put("badge", ad.badge)
                                put("imageUrl", ad.imageUrl)
                                put("ctaLabel", ad.ctaLabel)
                                put("targetUrl", ad.targetUrl)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    fun isNewerVersion(latestVersion: String, currentVersion: String = CURRENT_VERSION): Boolean {
        val latestParts = latestVersion.removePrefix("v").removePrefix("V")
            .split(".").mapNotNull { it.trim().toIntOrNull() }
        val currentParts = currentVersion.removePrefix("v").removePrefix("V")
            .split(".").mapNotNull { it.trim().toIntOrNull() }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun formatMajorOsTitle(version: String): String {
        val major = version.removePrefix("v").removePrefix("V")
            .substringBefore(".").toIntOrNull() ?: 4
        return "New Version Available: ZynxOS $major"
    }
}
