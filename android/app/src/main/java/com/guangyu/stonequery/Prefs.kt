package com.guangyu.stonequery

import android.content.Context

object Prefs {
    private const val NAME = "shard_prefs"
    private const val KEY_NOTIFY_ENABLED = "notify_enabled"
    private const val KEY_ONGOING_NOTIFY = "ongoing_notify"
    private const val KEY_HIDE_RECENTS = "hide_recents"

    fun isNotifyEnabled(context: Context): Boolean {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIFY_ENABLED, false)
    }

    fun setNotifyEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIFY_ENABLED, enabled)
            .apply()
    }

    fun isOngoingNotifyEnabled(context: Context): Boolean {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONGOING_NOTIFY, false)
    }

    fun setOngoingNotifyEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONGOING_NOTIFY, enabled)
            .apply()
    }

    fun isHideRecentsEnabled(context: Context): Boolean {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIDE_RECENTS, false)
    }

    fun setHideRecentsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HIDE_RECENTS, enabled)
            .apply()
    }
}
