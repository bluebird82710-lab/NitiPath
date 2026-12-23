package com.example.notifications

import android.content.Context

object NotificationPrefs {
    private const val PREFS_NAME = "nitipath_notifications"
    private const val KEY_PIB_ENABLED = "pib_alerts_enabled"
    private const val KEY_NEWS_ENABLED = "news_alerts_enabled"
    private const val KEY_NOTIFIED_IDS = "notified_article_ids"
    private const val KEY_BASELINE_SEEDED = "baseline_seeded"
    private const val KEY_PERMISSION_PROMPTED = "permission_prompted"
    private const val MAX_STORED_IDS = 120

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPibEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PIB_ENABLED, true)

    fun setPibEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PIB_ENABLED, enabled).apply()
    }

    fun isNewsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NEWS_ENABLED, true)

    fun setNewsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_NEWS_ENABLED, enabled).apply()
    }

    fun isAnyAlertEnabled(context: Context): Boolean =
        isPibEnabled(context) || isNewsEnabled(context)

    fun hasBaselineBeenSeeded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BASELINE_SEEDED, false)

    fun markBaselineSeeded(context: Context) {
        prefs(context).edit().putBoolean(KEY_BASELINE_SEEDED, true).apply()
    }

    fun wasPermissionPrompted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PERMISSION_PROMPTED, false)

    fun markPermissionPrompted(context: Context) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_PROMPTED, true).apply()
    }

    fun getNotifiedIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_NOTIFIED_IDS, emptySet())?.toSet() ?: emptySet()

    fun addNotifiedIds(context: Context, newIds: Collection<String>) {
        if (newIds.isEmpty()) return
        val existing = getNotifiedIds(context).toMutableList()
        for (id in newIds) {
            if (!existing.contains(id)) existing.add(id)
        }
        val trimmed = if (existing.size > MAX_STORED_IDS) {
            existing.takeLast(MAX_STORED_IDS).toSet()
        } else {
            existing.toSet()
        }
        prefs(context).edit().putStringSet(KEY_NOTIFIED_IDS, trimmed).apply()
    }
}
