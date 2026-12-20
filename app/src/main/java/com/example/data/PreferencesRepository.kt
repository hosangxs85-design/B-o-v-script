package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.secGuardDataStore by preferencesDataStore(name = "secguard_prefs")

data class SecGuardSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val largeText: Boolean = false,
    val autoBlockBlacklist: Boolean = true,
    val blockInternationalCalls: Boolean = false,
    val warnNewApps: Boolean = true,
    val safeBrowserStrictMonitor: Boolean = true,
    val floatingAiBubbleEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val backgroundGuardEnabled: Boolean = false,
    val autoForwardSafeLinks: Boolean = true,
    val autoCheckClipboard: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val autoCleanIntervalDays: Int = 3,
    val lastScanTimestamp: Long = 0L,
    val lastCleanTimestamp: Long = 0L,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val AUTO_BLOCK_BLACKLIST = booleanPreferencesKey("auto_block_blacklist")
        val BLOCK_INTERNATIONAL = booleanPreferencesKey("block_international")
        val WARN_NEW_APPS = booleanPreferencesKey("warn_new_apps")
        val SAFE_BROWSER_STRICT = booleanPreferencesKey("safe_browser_strict")
        val FLOATING_AI_BUBBLE = booleanPreferencesKey("floating_ai_bubble")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val BACKGROUND_GUARD = booleanPreferencesKey("background_guard_enabled")
        val AUTO_FORWARD_SAFE_LINKS = booleanPreferencesKey("auto_forward_safe_links")
        val AUTO_CHECK_CLIPBOARD = booleanPreferencesKey("auto_check_clipboard")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val AUTO_CLEAN_INTERVAL = intPreferencesKey("auto_clean_interval_days")
        val LAST_SCAN_TS = longPreferencesKey("last_scan_ts")
        val LAST_CLEAN_TS = longPreferencesKey("last_clean_ts")
    }

    val settingsFlow: Flow<SecGuardSettings> = context.secGuardDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        SecGuardSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT),
            largeText = prefs[Keys.LARGE_TEXT] ?: false,
            autoBlockBlacklist = prefs[Keys.AUTO_BLOCK_BLACKLIST] ?: true,
            blockInternationalCalls = prefs[Keys.BLOCK_INTERNATIONAL] ?: false,
            warnNewApps = prefs[Keys.WARN_NEW_APPS] ?: true,
            safeBrowserStrictMonitor = prefs[Keys.SAFE_BROWSER_STRICT] ?: true,
            floatingAiBubbleEnabled = prefs[Keys.FLOATING_AI_BUBBLE] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            backgroundGuardEnabled = prefs[Keys.BACKGROUND_GUARD] ?: false,
            autoForwardSafeLinks = prefs[Keys.AUTO_FORWARD_SAFE_LINKS] ?: true,
            autoCheckClipboard = prefs[Keys.AUTO_CHECK_CLIPBOARD] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: true,
            autoCleanIntervalDays = prefs[Keys.AUTO_CLEAN_INTERVAL] ?: 3,
            lastScanTimestamp = prefs[Keys.LAST_SCAN_TS] ?: 0L,
            lastCleanTimestamp = prefs[Keys.LAST_CLEAN_TS] ?: 0L,
        )
    }

    suspend fun getSnapshot(): SecGuardSettings = settingsFlow.first()

    suspend fun setOnboardingCompleted(value: Boolean) {
        context.secGuardDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.secGuardDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLargeText(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.LARGE_TEXT] = enabled }
    }

    suspend fun setAutoBlockBlacklist(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.AUTO_BLOCK_BLACKLIST] = enabled }
    }

    suspend fun setBlockInternationalCalls(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.BLOCK_INTERNATIONAL] = enabled }
    }

    suspend fun setWarnNewApps(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.WARN_NEW_APPS] = enabled }
    }

    suspend fun setSafeBrowserStrictMonitor(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.SAFE_BROWSER_STRICT] = enabled }
    }

    suspend fun setFloatingAiBubbleEnabled(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.FLOATING_AI_BUBBLE] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setBackgroundGuardEnabled(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.BACKGROUND_GUARD] = enabled }
    }

    suspend fun setAutoForwardSafeLinks(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.AUTO_FORWARD_SAFE_LINKS] = enabled }
    }

    suspend fun setAutoCheckClipboard(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.AUTO_CHECK_CLIPBOARD] = enabled }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.secGuardDataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
    }

    suspend fun setAutoCleanIntervalDays(days: Int) {
        context.secGuardDataStore.edit { it[Keys.AUTO_CLEAN_INTERVAL] = days }
    }

    suspend fun updateLastScanTimestamp(ts: Long) {
        context.secGuardDataStore.edit { it[Keys.LAST_SCAN_TS] = ts }
    }

    suspend fun updateLastCleanTimestamp(ts: Long) {
        context.secGuardDataStore.edit { it[Keys.LAST_CLEAN_TS] = ts }
    }
}
