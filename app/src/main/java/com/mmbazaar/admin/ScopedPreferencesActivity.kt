package com.mmbazaar.admin

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.settings.data.ScopedSettingsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Activity boundary for one independently owned MM BAZAAR application preference scope.
 * Locale is attached to this Activity context only; no process-global Locale or TimeZone
 * is mutated, so switching business apps cannot leak presentation preferences.
 */
abstract class ScopedPreferencesActivity : Activity() {
    private val preferenceRefreshScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var appliedPreferences: ScopedAppPreferences? = null

    protected open fun preferencesScopeKey(): String = PARENT_SCOPE

    protected val scopedPalette: AdminDesignTokens.Palette
        get() = ScopedAppPreferencesStore.palette(this, preferencesScopeKey())

    /**
     * Intent extras are assigned after Activity.attachBaseContext. Multi-scope Settings
     * uses this hook before super.onCreate so its own locale can replace the Parent fallback.
     */
    protected fun applyScopedLocaleOverrideBeforeCreate(scopeKey: String) {
        val preferences = ScopedAppPreferencesStore.read(baseContext, scopeKey)
        appliedPreferences = preferences
        val locale = Locale.forLanguageTag(preferences.language)
        val configuration = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        applyOverrideConfiguration(configuration)
    }

    override fun attachBaseContext(newBase: Context) {
        val scopeKey = preferencesScopeKey()
        appliedPreferences = ScopedAppPreferencesStore.read(newBase, scopeKey)
        super.attachBaseContext(ScopedAppPreferencesStore.localizedContext(newBase, scopeKey))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val scopeKey = preferencesScopeKey()
        appliedPreferences = ScopedAppPreferencesStore.read(this, scopeKey)
        setTheme(ScopedAppPreferencesStore.themeResource(this, scopeKey))
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        refreshRemotePreferences()
    }

    private fun refreshRemotePreferences() {
        val repository = (application as? AdminApplication)?.scopedSettingsRepository ?: return
        val scopeKey = preferencesScopeKey()
        preferenceRefreshScope.launch {
            try {
                val snapshot = repository.load(scopeKey)
                val next = ScopedAppPreferencesStore.applyRemote(
                    this@ScopedPreferencesActivity, scopeKey, snapshot
                )
                val applied = appliedPreferences
                val presentationChanged = applied == null ||
                    applied.language != next.language || applied.theme != next.theme
                if (presentationChanged && !isFinishing && !isDestroyed) recreate()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep the last scope-local cached preferences when the network is unavailable.
            }
        }
    }

    override fun onDestroy() {
        preferenceRefreshScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val PARENT_SCOPE = "parent"
        const val OWN_SCOPE = "own"
        const val SUPPLIER_SCOPE = "supplier"
        const val RESELLER_SCOPE = "reseller"
    }
}

internal data class ScopedAppPreferences(
    val language: String = "bn",
    val displayTimezone: String = "Asia/Dhaka",
    val theme: String = "system"
)

internal object ScopedAppPreferencesStore {
    private const val STORE_NAME = "mmbazaar_scoped_app_preferences"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_TIMEZONE = "display_timezone"
    private const val KEY_THEME = "theme"

    fun read(context: Context, scope: String): ScopedAppPreferences {
        require(scope in SCOPES)
        val store = context.getSharedPreferences(STORE_NAME, Context.MODE_PRIVATE)
        return ScopedAppPreferences(
            language = store.getString(key(scope, KEY_LANGUAGE), "bn")
                ?.takeIf { it in LANGUAGES } ?: "bn",
            displayTimezone = store.getString(key(scope, KEY_TIMEZONE), "Asia/Dhaka")
                ?.takeIf { it in TIMEZONES } ?: "Asia/Dhaka",
            theme = store.getString(key(scope, KEY_THEME), "system")
                ?.takeIf { it in THEMES } ?: "system"
        )
    }

    fun applyRemote(
        context: Context,
        scope: String,
        snapshot: ScopedSettingsSnapshot
    ): ScopedAppPreferences {
        require(scope in SCOPES && snapshot.scope == scope)
        val values = snapshot.settings.associate { it.settingId to it.value }
        val previous = read(context, scope)
        val next = ScopedAppPreferences(
            language = values["$scope.locale.language"]?.takeIf { it in LANGUAGES } ?: "bn",
            displayTimezone = values["$scope.locale.timezone"]?.takeIf { it in TIMEZONES } ?: "Asia/Dhaka",
            theme = values["$scope.locale.theme"]?.takeIf { it in THEMES } ?: "system"
        )
        context.getSharedPreferences(STORE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key(scope, KEY_LANGUAGE), next.language)
            .putString(key(scope, KEY_TIMEZONE), next.displayTimezone)
            .putString(key(scope, KEY_THEME), next.theme)
            .apply()
        return next
    }

    fun localizedContext(base: Context, scope: String): Context {
        val preferences = read(base, scope)
        val locale = Locale.forLanguageTag(preferences.language)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }

    fun palette(context: Context, scope: String): AdminDesignTokens.Palette =
        if (isDark(context, scope)) AdminDesignTokens.dark else AdminDesignTokens.light

    fun themeResource(context: Context, scope: String): Int =
        if (isDark(context, scope)) R.style.MMBazaarThemeDark else R.style.MMBazaarThemeLight

    fun formatInstant(
        context: Context,
        scope: String,
        instant: Instant,
        pattern: String = "dd MMM yyyy, HH:mm"
    ): String {
        val preferences = read(context, scope)
        val locale = Locale.forLanguageTag(preferences.language)
        return DateTimeFormatter.ofPattern(pattern, locale)
            .withZone(ZoneId.of(preferences.displayTimezone))
            .format(instant)
    }

    private fun isDark(context: Context, scope: String): Boolean {
        val preference = read(context, scope).theme
        if (preference == "dark") return true
        if (preference == "light") return false
        return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    private fun key(scope: String, field: String) = "$scope.$field"

    private val SCOPES = setOf("parent", "own", "supplier", "reseller")
    private val LANGUAGES = setOf("bn", "en")
    private val TIMEZONES = setOf("Asia/Dhaka", "UTC")
    private val THEMES = setOf("system", "light", "dark")
}
