package com.zlt.s50pro.data

import android.content.Context

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("zlt_s50_pro_prefs", Context.MODE_PRIVATE)

    var username: String
        get() = prefs.getString("zlt_user", "") ?: ""
        set(value) = prefs.edit().putString("zlt_user", value).apply()

    var password: String
        get() = prefs.getString("zlt_pass", "") ?: ""
        set(value) = prefs.edit().putString("zlt_pass", value).apply()

    var sessionId: String
        get() = prefs.getString("zlt_sid", "") ?: ""
        set(value) = prefs.edit().putString("zlt_sid", value).apply()

    var pollMs: Long
        get() = prefs.getLong("zlt_poll_ms", 2000L)
        set(value) = prefs.edit().putLong("zlt_poll_ms", value).apply()
}
