package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NewsArticle
import com.example.data.NewsSource

private const val TAG = "NewsNotificationHelper"

object NewsNotificationHelper {
    const val CHANNEL_PIB = "channel_pib_alerts"
    const val CHANNEL_NEWS = "channel_news_alerts"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val TAB_NEWS = "news"
    private const val MAX_ALERTS_PER_SYNC = 2

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val pibChannel = NotificationChannel(
            CHANNEL_PIB,
            "PIB Official Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Important Cabinet decisions, schemes, and official PIB press releases for UPSC."
            enableVibration(true)
        }

        val newsChannel = NotificationChannel(
            CHANNEL_NEWS,
            "Important Current Affairs",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "High-yield national and explained updates from The Hindu and The Indian Express."
        }

        manager.createNotificationChannel(pibChannel)
        manager.createNotificationChannel(newsChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun seedBaseline(context: Context, articles: List<NewsArticle>) {
        if (NotificationPrefs.hasBaselineBeenSeeded(context)) return
        val liveIds = articles.filter { it.liveFeed }.map { it.id }
        if (liveIds.isNotEmpty()) {
            NotificationPrefs.addNotifiedIds(context, liveIds)
            NotificationPrefs.markBaselineSeeded(context)
        }
    }

    fun notifyNewImportantArticles(context: Context, articles: List<NewsArticle>): Int {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return 0

        val pibEnabled = NotificationPrefs.isPibEnabled(context)
        val newsEnabled = NotificationPrefs.isNewsEnabled(context)
        if (!pibEnabled && !newsEnabled) return 0

        val liveArticles = articles.filter { it.liveFeed }
        if (liveArticles.isEmpty()) return 0

        // First-ever live fetch: record existing articles so the student isn't flooded with old items.
        if (!NotificationPrefs.hasBaselineBeenSeeded(context)) {
            seedBaseline(context, liveArticles)
            return 0
        }

        val seen = NotificationPrefs.getNotifiedIds(context)
        val candidates = liveArticles.filter { article ->
            article.id !in seen &&
                article.important &&
                when (article.source) {
                    NewsSource.PIB -> pibEnabled
                    NewsSource.THE_HINDU, NewsSource.INDIAN_EXPRESS -> newsEnabled
                }
        }

        if (candidates.isEmpty()) {
            // Mark any newly seen non-important items too so our seen list stays current.
            NotificationPrefs.addNotifiedIds(context, liveArticles.map { it.id })
            return 0
        }

        // Prioritize official PIB releases first, capped at MAX_ALERTS_PER_SYNC to prevent spam.
        val toNotify = candidates
            .sortedByDescending { it.source == NewsSource.PIB }
            .take(MAX_ALERTS_PER_SYNC)

        var sent = 0
        for (article in toNotify) {
            if (postArticleNotification(context, article)) {
                sent += 1
            }
        }
        NotificationPrefs.addNotifiedIds(context, liveArticles.map { it.id })
        return sent
    }

    private fun postArticleNotification(context: Context, article: NewsArticle): Boolean {
        val isPib = article.source == NewsSource.PIB
        val channelId = if (isPib) CHANNEL_PIB else CHANNEL_NEWS
        val header = if (isPib) {
            "PIB Official Update · ${article.gsPaper}"
        } else {
            "${article.source.displayName} · ${article.gsPaper}"
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_NEWS)
        }
        val requestCode = (article.id.hashCode() and 0x7FFFFFFF)
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_nitipath)
            .setColor(ContextCompat.getColor(context, R.color.nitipath_navy))
            .setContentTitle(header)
            .setContentText(article.title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(article.title)
                    .bigText(article.summary.ifBlank { article.title })
                    .setSummaryText(header)
            )
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(if (isPib) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification blocked by missing permission: ${e.message}")
            false
        }
    }

    fun sendTestAlert(context: Context): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val sample = NewsArticle(
            id = "test_alert_${System.currentTimeMillis()}",
            source = NewsSource.PIB,
            title = "PIB & News Alerts are active for NitiPath",
            summary = "You'll receive important government press releases, schemes, and high-yield UPSC updates from PIB, The Hindu, and Indian Express.",
            publishedLabel = "Just now",
            gsPaper = "GS II/III",
            category = "Alerts",
            articleUrl = "https://pib.gov.in",
            important = true,
            liveFeed = false
        )
        return postArticleNotification(context, sample)
    }
}
