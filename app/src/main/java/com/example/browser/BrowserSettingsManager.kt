package com.example.browser

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages persisted browser UX & gesture settings for WebCade.
 */
class BrowserSettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("webcade_browser_settings_pref", Context.MODE_PRIVATE)

    private val _isPullToRefreshEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_PULL_TO_REFRESH_ENABLED, true)
    )
    val isPullToRefreshEnabled: StateFlow<Boolean> = _isPullToRefreshEnabled.asStateFlow()

    fun setPullToRefreshEnabled(enabled: Boolean) {
        _isPullToRefreshEnabled.value = enabled
        prefs.edit().putBoolean(KEY_PULL_TO_REFRESH_ENABLED, enabled).apply()
    }

    fun togglePullToRefresh(): Boolean {
        val next = !_isPullToRefreshEnabled.value
        setPullToRefreshEnabled(next)
        return next
    }

    companion object {
        private const val KEY_PULL_TO_REFRESH_ENABLED = "pull_to_refresh_enabled"
    }
}
