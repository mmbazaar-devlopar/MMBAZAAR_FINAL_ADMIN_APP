package com.mmbazaar.admin

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.Instant
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry.Availability
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry.Category
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry.Scope
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry.SettingDefinition
import com.mmbazaar.admin.feature.settings.data.ScopedSettingValue
import com.mmbazaar.admin.feature.settings.data.ScopedSettingsSnapshot
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.auth.AdminSessionInfo
import com.mmbazaar.admin.core.auth.AdminMfaStatus
import com.mmbazaar.admin.core.auth.AdminSecurityEvent
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminPrincipal

/** Scope-isolated Settings catalogue; feature-owned pages remain owners of actual configuration. */
class SettingsControlCenterActivity : ScopedPreferencesActivity() {
    private val palette get() = scopedPalette
    private lateinit var scope: Scope
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private var selectedCategory: Category? = null
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sessionInfo: AdminSessionInfo? = null
    private var sessionInfoLoaded = false
    private var sessionInfoLoading = false
    private var sessionInfoError: String? = null
    private var sessionActionLoading = false
    private var sessionActionNotice: String? = null
    private var mfaStatus: AdminMfaStatus? = null
    private var mfaStatusLoaded = false
    private var mfaStatusLoading = false
    private var mfaStatusError: String? = null
    private var securityEvents: List<AdminSecurityEvent> = emptyList()
    private var securityEventsLoaded = false
    private var securityEventsLoading = false
    private var securityEventsError: String? = null
    private var scopedSettingsSnapshot: ScopedSettingsSnapshot? = null
    private var scopedSettingsLoading = false
    private var scopedSettingsError: String? = null
    private var scopedSettingsNotice: String? = null
    private var brandPresenceProfile: com.mmbazaar.admin.feature.settings.data.BrandPresenceProfile? = null
    private var brandPresenceLoading = false
    private var brandPresenceSaving = false
    private var brandPresenceError: String? = null
    private var brandPresenceNotice: String? = null

    override fun preferencesScopeKey(): String =
        intent?.getStringExtra(EXTRA_SCOPE)?.trim()?.lowercase()
            ?.takeIf { it in setOf("parent", "own", "supplier", "reseller") }
            ?: "parent"

    override fun onCreate(savedInstanceState: Bundle?) {
        applyScopedLocaleOverrideBeforeCreate(preferencesScopeKey())
        super.onCreate(savedInstanceState)
        scope = Scope.parse(intent.getStringExtra(EXTRA_SCOPE))
        val principal = authenticatedPrincipal()
        val routeId = settingsRoute(scope)
        if (!AdminRouteRegistry.canOpen(routeId, scope.owner, principal) ||
            AdminRouteRegistry.screenContract(routeId, scope.owner, principal) == null
        ) {
            finish()
            return
        }
        window.statusBarColor = palette.canvas
        window.navigationBarColor = palette.canvas
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (palette == AdminDesignTokens.dark) 0 else
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        renderRoot()
        loadScopedSettings()
    }

    private fun renderRoot() {
        selectedCategory = null
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.canvas)
        }
        root.addView(header("Settings & Control Center", scope.label) { finish() })
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(title("Settings", 25f, true))
        content.addView(label(
            "Scope: ${scope.label}. এই তালিকায় শুধু এই scope-এর feature-owned settings contract দেখানো হয়। অন্য business-এর configuration এখানে মেশানো হয় না।",
            13f, palette.textSecondary
        ), spaced())

        if (scope == Scope.PARENT) addBusinessScopeShortcuts()

        val categories = SettingsCategoryRegistry.forScope(scope)
        val available = categories.count { it.availability == Availability.AVAILABLE }
        val policy = categories.count { it.availability == Availability.NEEDS_POLICY }
        val pending = categories.count { it.availability == Availability.NOT_IMPLEMENTED }
        content.addView(infoCard(
            "Capability status",
            "Available: $available • Needs policy: $policy • Not implemented: $pending\nকোনো unsupported setting active বা configured হিসেবে দেখানো হচ্ছে না।"
        ), spaced())

        search = EditText(this).apply {
            hint = "Settings category বা feature খুঁজুন"
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    renderCategories()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        content.addView(search, spaced())
        content.addView(title("Categories", 18f, true), spaced())
        val categoryContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(categoryContainer, spaced())
        categoryHost = categoryContainer
        renderCategories()

        content.addView(title("Recently changed", 18f, true), spaced())
        content.addView(infoCard(
            "Scope-owned settings history",
            "প্রতিটি app scope-এর immutable preference change history সংশ্লিষ্ট Preferences category-তে আলাদাভাবে সংরক্ষিত ও দেখানো হয়।"
        ), spaced())
        content.addView(title("Pending approvals", 18f, true), spaced())
        content.addView(infoCard(
            "No settings approval queue configured",
            "Approval workflow বা dual-control policy অনুমোদিত/নিবন্ধিত না থাকায় কোনো fake approval action দেখানো হচ্ছে না।"
        ), spaced())
        setContentView(root)
    }

    private lateinit var categoryHost: LinearLayout

    private fun renderCategories() {
        if (!::categoryHost.isInitialized) return
        categoryHost.removeAllViews()
        val query = if (::search.isInitialized) search.text.toString().trim() else ""
        val items = SettingsCategoryRegistry.forScope(scope).filter { category ->
            query.isBlank() ||
                category.title.contains(query, true) ||
                category.description.contains(query, true) ||
                category.owningFeature.contains(query, true) ||
                category.definitions.any {
                    it.displayName.contains(query, true) ||
                        it.settingId.contains(query, true) ||
                        it.description.contains(query, true)
                }
        }
        if (items.isEmpty()) {
            categoryHost.addView(infoCard("কোনো category পাওয়া যায়নি", "Search query পরিবর্তন করুন।"), spaced())
            return
        }
        items.forEach { category ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = rounded(palette.surface, 14).apply { setStroke(dp(1), palette.border) }
                isClickable = true
                isFocusable = true
                setOnClickListener { renderCategoryDetail(category) }
            }
            card.addView(title(category.title, 15f, true))
            card.addView(label(category.description, 12f, palette.textSecondary), spaced())
            card.addView(label(
                "${category.owningFeature} • ${statusLabel(category.availability)} • ${category.definitions.size} setting contract",
                11f, statusColor(category.availability)
            ), spaced())
            categoryHost.addView(card, spaced())
        }
    }

    private fun renderCategoryDetail(category: Category) {
        selectedCategory = category
        content.removeAllViews()
        content.addView(button("← Settings categories") { renderRoot() }, spaced())
        content.addView(title(category.title, 24f, true), spaced())
        content.addView(label("${scope.label} / ${category.owningFeature}", 12f, palette.textSecondary), spaced())
        content.addView(infoCard(statusLabel(category.availability), category.statusReason), spaced())
        content.addView(title("Typed setting contracts", 18f, true), spaced())

        category.definitions.forEach { setting ->
            content.addView(settingCard(setting), spaced())
        }
        if (category.categoryId == "parent.brand_presence") {
            renderBrandPresenceControls()
        } else if (category.categoryId == "${scope.key}.locale") {
            renderScopedPreferenceControls()
        } else if (category.categoryId == "parent.security") {
            renderSecuritySessionControls()
        } else if (category.availability == Availability.AVAILABLE && category.linkedRouteId != null) {
            content.addView(button("Owning feature page খুলুন") { openLinkedRoute(category.linkedRouteId) }, spaced())
        } else {
            content.addView(infoCard(
                "No editable controls exposed",
                "Feature-owned schema, validation, permission and save contract সক্রিয় না হওয়া পর্যন্ত এখানে কোনো toggle, input বা no-op Save action দেখানো হবে না।"
            ), spaced())
        }
        content.addView(infoCard(
            "Change lifecycle",
            "Save/approval/history/rollback action কেবল তখনই যোগ হবে যখন সংশ্লিষ্ট feature তার typed setting contract, server authorization ও audit behavior প্রকাশ করবে।"
        ), spaced())
        setDetailContent()
    }



    private data class PreferenceContract(
        val suffix: String,
        val title: String,
        val description: String,
        val defaultValue: String,
        val values: List<Pair<String, String>>
    )

    private fun preferenceContracts() = listOf(
        PreferenceContract("language", "Preferred language",
            "এই app scope-এর interface locale preference; resource-based copy migration চলমান।", "bn",
            listOf("বাংলা" to "bn", "English" to "en")),
        PreferenceContract("timezone", "Display timezone",
            "এই app scope-এর date/time display preference.", "Asia/Dhaka",
            listOf("Asia/Dhaka" to "Asia/Dhaka", "UTC" to "UTC")),
        PreferenceContract("theme", "Appearance preference",
            "এই app scope-এর preferred appearance mode.", "system",
            listOf("System default" to "system", "Light" to "light", "Dark" to "dark"))
    )

    private fun renderScopedPreferenceControls() {
        content.addView(infoCard(
            "Independent scope preferences",
            "প্রতিটি scope-এর preference আলাদা server record ও version history-তে থাকে। Language ও theme এই app scope-এর Activity context এবং presentation palette-এ প্রয়োগ হয়; timezone scope-aware date formatter ব্যবহার করে। কিছু feature screen-এর hard-coded copy এখনো সম্পূর্ণ resource-localized নয়। এখানে কোনো pricing, stock, order, payment বা financial policy পরিবর্তন হয় না।"
        ), spaced())
        scopedSettingsNotice?.let { content.addView(infoCard("Save result", it), spaced()) }
        when {
            scopedSettingsLoading -> content.addView(infoCard("Preferences", "Scope settings লোড হচ্ছে…"), spaced())
            scopedSettingsError != null -> {
                content.addView(infoCard("Preferences unavailable", scopedSettingsError.orEmpty()), spaced())
                content.addView(button("Reload preferences") { loadScopedSettings() }, spaced())
                return
            }
            else -> {
                val snapshot = scopedSettingsSnapshot
                val byId = snapshot?.settings.orEmpty().associateBy { it.settingId }
                preferenceContracts().forEach { contract ->
                    val settingId = "${scope.key}.locale.${contract.suffix}"
                    val saved = byId[settingId]
                    val selected = saved?.value ?: contract.defaultValue
                    val valueLabel = contract.values.firstOrNull { it.second == selected }?.first ?: selected
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(14),dp(12),dp(14),dp(12))
                        background = rounded(palette.surface,13).apply { setStroke(dp(1),palette.border) }
                        addView(title(contract.title,14f,true))
                        addView(label(contract.description,11f,palette.textSecondary),spaced())
                        addView(label(
                            valueLabel + if (saved == null) " • Default, not saved" else " • Version ${saved.version}",
                            13f,palette.textPrimary
                        ),spaced())
                        addView(button("Change preference") {
                            chooseScopedPreference(contract, saved)
                        },spaced())
                    }
                    content.addView(card,spaced())
                }
                content.addView(title("Immutable change history",18f,true),spaced())
                if (snapshot?.history.isNullOrEmpty()) {
                    content.addView(infoCard("No preference changes", "এই scope-এ এখনো কোনো preference change event নেই।"),spaced())
                } else {
                    snapshot!!.history.forEach { event ->
                        content.addView(infoCard(
                            event.settingId,
                            "${event.previousValue ?: "Not set"} → ${event.nextValue}\nVersion ${event.previousVersion} → ${event.nextVersion}\nActor: ${event.actorId}\n${event.createdAt}"
                        ),spaced())
                    }
                }
                content.addView(button("Refresh settings & history") { loadScopedSettings() },spaced())
            }
        }
    }

    private fun chooseScopedPreference(contract: PreferenceContract, current: ScopedSettingValue?) {
        val selected = contract.values.indexOfFirst {
            it.second == (current?.value ?: contract.defaultValue)
        }.coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(contract.title)
            .setSingleChoiceItems(contract.values.map { it.first }.toTypedArray(),selected) { dialog, index ->
                dialog.dismiss()
                val next = contract.values[index].second
                if (next != (current?.value ?: contract.defaultValue)) {
                    saveScopedPreference("${scope.key}.locale.${contract.suffix}",next,current?.version ?: 0L)
                }
            }
            .setNegativeButton("Cancel",null)
            .show()
    }

    private fun loadScopedSettings() {
        if (scopedSettingsLoading) return
        scopedSettingsLoading = true
        scopedSettingsError = null
        selectedCategory?.takeIf { it.categoryId == "${scope.key}.locale" }?.let(::renderCategoryDetail)
        activityScope.launch {
            try {
                scopedSettingsSnapshot = requireNotNull((application as AdminApplication).scopedSettingsRepository)
                    .load(scope.key)
                scopedSettingsError = null
            } catch (failure: Exception) {
                scopedSettingsError = failure.message ?: "Scope settings could not be loaded."
            } finally {
                scopedSettingsLoading = false
                selectedCategory?.takeIf { it.categoryId == "${scope.key}.locale" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun saveScopedPreference(settingId: String, value: String, expectedVersion: Long) {
        if (!AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_SETTINGS)) {
            scopedSettingsNotice = "এই preference পরিবর্তনের permission নেই।"
            selectedCategory?.let(::renderCategoryDetail)
            return
        }
        scopedSettingsNotice = "Saving preference…"
        selectedCategory?.let(::renderCategoryDetail)
        activityScope.launch {
            try {
                val repository = requireNotNull((application as AdminApplication).scopedSettingsRepository)
                val previousPreferences = ScopedAppPreferencesStore.read(this@SettingsControlCenterActivity, scope.key)
                repository.save(scope.key,settingId,value,expectedVersion)
                scopedSettingsSnapshot = repository.load(scope.key)
                val nextPreferences = ScopedAppPreferencesStore.applyRemote(
                    this@SettingsControlCenterActivity, scope.key, requireNotNull(scopedSettingsSnapshot)
                )
                val presentationChanged = previousPreferences.language != nextPreferences.language ||
                    previousPreferences.theme != nextPreferences.theme
                scopedSettingsNotice = "Preference saved. Scope history updated."
                scopedSettingsError = null
                if (presentationChanged && !isFinishing && !isDestroyed) recreate()
            } catch (failure: Exception) {
                scopedSettingsNotice = failure.message ?: "Preference save failed."
            } finally {
                selectedCategory?.takeIf { it.categoryId == "${scope.key}.locale" }?.let(::renderCategoryDetail)
            }
        }
    }


    private fun renderBrandPresenceControls() {
        if (scope != Scope.PARENT) {
            content.addView(infoCard(getString(R.string.brand_parent_only_title), getString(R.string.brand_parent_only_message)), spaced())
            return
        }
        if (brandPresenceProfile == null && !brandPresenceLoading && brandPresenceError == null) {
            loadBrandPresence()
        }
        brandPresenceNotice?.let { content.addView(infoCard(getString(R.string.brand_save_status), it), spaced()) }
        when {
            brandPresenceLoading -> content.addView(infoCard(getString(R.string.brand_channels), getString(R.string.brand_loading)), spaced())
            brandPresenceError != null -> {
                content.addView(infoCard(getString(R.string.brand_links_unavailable), brandPresenceError.orEmpty()), spaced())
                content.addView(button(getString(R.string.brand_reload_links)) { loadBrandPresence() }, spaced())
            }
            brandPresenceProfile != null -> {
                val profile = requireNotNull(brandPresenceProfile)
                content.addView(infoCard(
                    getString(R.string.brand_digital_presence),
                    getString(R.string.brand_digital_presence_description)
                ), spaced())
                brandChannelCard(getString(R.string.brand_website), getString(R.string.brand_website_description), profile.websiteUrl)
                brandChannelCard(getString(R.string.brand_tiktok), getString(R.string.brand_tiktok_description), profile.tiktokUrl)
                brandChannelCard(getString(R.string.brand_facebook), getString(R.string.brand_facebook_description), profile.facebookUrl)
                brandChannelCard(getString(R.string.brand_youtube), getString(R.string.brand_youtube_description), profile.youtubeUrl)
                content.addView(infoCard(
                    getString(R.string.brand_share_preview),
                    getString(R.string.brand_share_preview_format, profile.websiteUrl, profile.tiktokUrl, profile.facebookUrl, profile.youtubeUrl)
                ), spaced())
                content.addView(button(getString(R.string.brand_share_all_links)) { shareBrandPresence(profile) }, spaced())
                content.addView(infoCard(
                    getString(R.string.brand_saved_profile_version),
                    getString(R.string.brand_saved_profile_format, profile.version, profile.updatedAt.ifBlank { getString(R.string.common_not_supplied) }, profile.updatedBy ?: getString(R.string.brand_initial_owner))
                ), spaced())
                content.addView(button(if (brandPresenceSaving) getString(R.string.common_saving) else getString(R.string.brand_edit_links)) {
                    if (!brandPresenceSaving) showBrandPresenceEditor(profile)
                }.apply { isEnabled = !brandPresenceSaving }, spaced())
                content.addView(button(getString(R.string.brand_refresh_links)) { loadBrandPresence() }, spaced())
            }
        }
    }

    private fun brandChannelCard(titleText: String, description: String, url: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(palette.surface, 14).apply { setStroke(dp(1), palette.border) }
            addView(title(titleText, 15f, true))
            addView(label(description, 11f, palette.textSecondary), spaced())
            addView(label(url, 12f, palette.textPrimary), spaced())
            addView(button(getString(R.string.brand_open_channel, titleText)) { openBrandChannel(url) }, spaced())
            addView(button(getString(R.string.brand_copy_channel_link, titleText)) { copyBrandLink(titleText, url) }, spaced())
        }
        content.addView(card, spaced())
    }

    private fun copyBrandLink(channel: String, value: String) {
        val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) return
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.brand_clip_label, channel), value))
        Toast.makeText(this, getString(R.string.brand_link_copied, channel), Toast.LENGTH_SHORT).show()
    }

    private fun shareBrandPresence(profile: com.mmbazaar.admin.feature.settings.data.BrandPresenceProfile) {
        val message = listOf(
            getString(R.string.brand_official_channels),
            getString(R.string.brand_share_website, profile.websiteUrl),
            getString(R.string.brand_share_tiktok, profile.tiktokUrl),
            getString(R.string.brand_share_facebook, profile.facebookUrl),
            getString(R.string.brand_share_youtube, profile.youtubeUrl)
        ).joinToString("\n")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.brand_official_channels))
            putExtra(Intent.EXTRA_TEXT, message)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.brand_share_chooser_title)))
    }
    private fun openBrandChannel(value: String) {
        val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            brandPresenceNotice = getString(R.string.brand_open_unavailable)
            selectedCategory?.let(::renderCategoryDetail)
        }
    }

    private fun showBrandPresenceEditor(current: com.mmbazaar.admin.feature.settings.data.BrandPresenceProfile) {
        val fields = listOf(
            getString(R.string.brand_website_url_hint) to current.websiteUrl,
            getString(R.string.brand_tiktok_url_hint) to current.tiktokUrl,
            getString(R.string.brand_facebook_url_hint) to current.facebookUrl,
            getString(R.string.brand_youtube_url_hint) to current.youtubeUrl
        )
        val inputs = fields.map { (hintText, value) ->
            EditText(this).apply {
                hint = hintText
                setSingleLine(true)
                inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_URI
                setText(value)
                contentDescription = hintText
            }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            inputs.forEach { addView(it, spaced()) }
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.brand_edit_dialog_title))
            .setMessage(getString(R.string.brand_edit_dialog_message))
            .setView(form)
            .setNegativeButton(getString(R.string.common_cancel), null)
            .setPositiveButton(getString(R.string.brand_save_links)) { _, _ ->
                val next = current.copy(
                    websiteUrl = inputs[0].text.toString().trim(),
                    tiktokUrl = inputs[1].text.toString().trim(),
                    facebookUrl = inputs[2].text.toString().trim(),
                    youtubeUrl = inputs[3].text.toString().trim()
                )
                saveBrandPresence(next, current.version)
            }
            .show()
    }

    private fun loadBrandPresence() {
        if (brandPresenceLoading || scope != Scope.PARENT) return
        brandPresenceLoading = true
        brandPresenceError = null
        selectedCategory?.takeIf { it.categoryId == "parent.brand_presence" }?.let(::renderCategoryDetail)
        activityScope.launch {
            try {
                brandPresenceProfile = requireNotNull((application as AdminApplication).scopedSettingsRepository)
                    .loadBrandPresence()
                brandPresenceError = null
            } catch (failure: Exception) {
                brandPresenceError = failure.message ?: getString(R.string.brand_load_failed)
            } finally {
                brandPresenceLoading = false
                selectedCategory?.takeIf { it.categoryId == "parent.brand_presence" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun saveBrandPresence(
        next: com.mmbazaar.admin.feature.settings.data.BrandPresenceProfile,
        expectedVersion: Long
    ) {
        if (!AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_SETTINGS)) {
            brandPresenceNotice = getString(R.string.brand_permission_denied)
            selectedCategory?.let(::renderCategoryDetail)
            return
        }
        brandPresenceSaving = true
        brandPresenceNotice = getString(R.string.brand_saving_links)
        selectedCategory?.let(::renderCategoryDetail)
        activityScope.launch {
            try {
                val repository = requireNotNull((application as AdminApplication).scopedSettingsRepository)
                brandPresenceProfile = repository.saveBrandPresence(next, expectedVersion)
                brandPresenceNotice = getString(R.string.brand_save_success)
                brandPresenceError = null
            } catch (failure: Exception) {
                brandPresenceNotice = failure.message ?: getString(R.string.brand_save_failed)
            } finally {
                brandPresenceSaving = false
                selectedCategory?.takeIf { it.categoryId == "parent.brand_presence" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun renderSecuritySessionControls() {
        if (!sessionInfoLoaded && !sessionInfoLoading) loadCurrentSessionInfo()
        if (!mfaStatusLoaded && !mfaStatusLoading) loadCurrentMfaStatus()
        if (!securityEventsLoaded && !securityEventsLoading) loadSecurityEvents()
        when {
            sessionInfoLoading -> content.addView(infoCard("Current session", "Session claims লোড হচ্ছে…"), spaced())
            sessionInfoError != null -> content.addView(infoCard("Current session unavailable", sessionInfoError.orEmpty()), spaced())
            sessionInfo == null -> content.addView(infoCard(
                "Current session unavailable",
                "বর্তমান authenticated session-এর safe metadata পড়া যায়নি। Token বা refresh credential UI-তে প্রকাশ করা হয় না।"
            ), spaced())
            else -> {
                val info = requireNotNull(sessionInfo)
                val shortId = if (info.sessionId.length > 16) {
                    info.sessionId.take(8) + "…" + info.sessionId.takeLast(4)
                } else info.sessionId
                content.addView(infoCard(
                    "Current authenticated session",
                    "Session ID: $shortId\nIssued: ${formatEpoch(info.issuedAtEpochSeconds)}\nJWT expires: ${formatEpoch(info.expiresAtEpochSeconds)}\nAssurance level: ${info.assuranceLevel.ifBlank { "Not supplied" }}\nAuthentication methods: ${info.authenticationMethods.joinToString().ifBlank { "Not supplied" }}"
                ), spaced())
            }
        }
        if (sessionActionNotice != null) {
            content.addView(infoCard("Security action", sessionActionNotice.orEmpty()), spaced())
        }
        renderMfaStatusControls()
        renderSecurityEvents()
        content.addView(button("Session metadata refresh") {
            sessionInfoLoaded = false
            sessionInfoError = null
            loadCurrentSessionInfo()
            selectedCategory?.let(::renderCategoryDetail)
        }, spaced())
        content.addView(button(
            if (sessionActionLoading) "Other sessions revoke হচ্ছে…" else "অন্য সব session/device sign out করুন"
        ) {
            if (!sessionActionLoading) confirmRevokeOtherSessions()
        }.apply { isEnabled = !sessionActionLoading }, spaced())
        content.addView(infoCard(
            "Provider session behavior",
            "এই action Supabase Auth-এর scope=others ব্যবহার করে। অন্য session-এর refresh token revoke হবে; বর্তমান device-এর session থাকবে। আগে issue হওয়া access JWT তার expiry পর্যন্ত statelessভাবে valid থাকতে পারে।"
        ), spaced())
        content.addView(infoCard(
            "Device inventory limitation",
            "Supabase Auth-এর supported client API সব active device/session-এর per-device list দেয় না। তাই কোনো অনুমানভিত্তিক device row, IP, location বা revoke-per-device action দেখানো হচ্ছে না।"
        ), spaced())
    }



    private fun renderSecurityEvents() {
        content.addView(title("Security audit events", 18f, true), spaced())
        when {
            securityEventsLoading -> content.addView(infoCard("Security audit", "Security events লোড হচ্ছে…"), spaced())
            securityEventsError != null -> content.addView(infoCard("Security audit unavailable", securityEventsError.orEmpty()), spaced())
            securityEvents.isEmpty() -> content.addView(infoCard("No security events", "এই Parent Admin security ledger-এ এখনো কোনো event নেই।"), spaced())
            else -> securityEvents.forEach { event ->
                val masked = if (event.sessionId.length > 16) {
                    event.sessionId.take(8) + "…" + event.sessionId.takeLast(4)
                } else event.sessionId
                content.addView(infoCard(
                    event.eventType.replace('_', ' ').uppercase(),
                    "${event.createdAt}\nSession: $masked\nActor: ${event.actorId}\n${event.detail}"
                ), spaced())
            }
        }
        content.addView(button("Security audit refresh") {
            securityEventsLoaded = false
            securityEventsError = null
            loadSecurityEvents()
            selectedCategory?.let(::renderCategoryDetail)
        }, spaced())
    }

    private fun loadSecurityEvents() {
        securityEventsLoading = true
        activityScope.launch {
            try {
                securityEvents = (application as AdminApplication).authRuntime
                    ?.sessionCoordinator?.recentSecurityEvents(50).orEmpty()
                securityEventsError = null
            } catch (failure: Exception) {
                securityEventsError = failure.message ?: "Security audit history লোড করা যায়নি।"
            } finally {
                securityEventsLoading = false
                securityEventsLoaded = true
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun renderMfaStatusControls() {
        content.addView(title("MFA factor status", 18f, true), spaced())
        when {
            mfaStatusLoading -> content.addView(infoCard("MFA status", "Auth factor list লোড হচ্ছে…"), spaced())
            mfaStatusError != null -> content.addView(infoCard("MFA status unavailable", mfaStatusError.orEmpty()), spaced())
            mfaStatus == null -> content.addView(infoCard("MFA status unavailable", "Current user's factor status পাওয়া যায়নি।"), spaced())
            else -> {
                val status = requireNotNull(mfaStatus)
                content.addView(infoCard(
                    "Authenticator assurance",
                    "Current AAL: ${status.currentAssuranceLevel.ifBlank { "Unknown" }}\nVerified factors: ${status.verifiedFactors.size}\nUnverified factors: ${status.unverifiedFactors.size}"
                ), spaced())
                if (status.factors.isEmpty()) {
                    content.addView(infoCard("No MFA factors", "এই account-এর জন্য Supabase Auth কোনো MFA factor ফেরত দেয়নি।"), spaced())
                } else {
                    status.factors.forEach { factor ->
                        content.addView(infoCard(
                            "${factor.factorType.uppercase()} • ${factor.status}",
                            "${factor.friendlyName.ifBlank { "Unnamed factor" }}\nCreated: ${factor.createdAt.ifBlank { "Not supplied" }}\nFactor ID: ${factor.factorId.take(8)}…"
                        ), spaced())
                    }
                }
            }
        }
        content.addView(button("MFA factor status refresh") {
            mfaStatusLoaded = false
            mfaStatusError = null
            loadCurrentMfaStatus()
            selectedCategory?.let(::renderCategoryDetail)
        }, spaced())
        content.addView(infoCard(
            "MFA enforcement readiness",
            "এই screen factor status read-only দেখায়। বর্তমান sign-in flow এখনো AAL1 থেকে TOTP challenge/verify gate-এ pause করে না। Recovery-factor/lockout policy অনুমোদিত না হওয়া পর্যন্ত enrollment, unenroll বা mandatory MFA control সক্রিয় করা হয়নি।"
        ), spaced())
    }

    private fun loadCurrentMfaStatus() {
        mfaStatusLoading = true
        activityScope.launch {
            try {
                mfaStatus = (application as AdminApplication).authRuntime
                    ?.sessionCoordinator?.currentMfaStatus()
                mfaStatusError = null
            } catch (failure: Exception) {
                mfaStatusError = failure.message ?: "MFA factor status লোড করা যায়নি।"
            } finally {
                mfaStatusLoading = false
                mfaStatusLoaded = true
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun loadCurrentSessionInfo() {
        sessionInfoLoading = true
        activityScope.launch {
            try {
                sessionInfo = (application as AdminApplication).authRuntime
                    ?.sessionCoordinator?.currentSessionInfo()
                securityEventsLoaded = false
                loadSecurityEvents()
                sessionInfoError = null
            } catch (failure: Exception) {
                sessionInfoError = failure.message ?: "Session metadata লোড করা যায়নি।"
            } finally {
                sessionInfoLoading = false
                sessionInfoLoaded = true
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun confirmRevokeOtherSessions() {
        AlertDialog.Builder(this)
            .setTitle("অন্য সব session revoke করবেন?")
            .setMessage("অন্য device/browser-এর Supabase Auth refresh session revoke হবে। এই device-এর বর্তমান session অক্ষত থাকবে। পুরোনো access token expiry পর্যন্ত valid থাকতে পারে।")
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Revoke other sessions") { _, _ -> revokeOtherSessions() }
            .show()
    }

    private fun revokeOtherSessions() {
        sessionActionLoading = true
        sessionActionNotice = null
        selectedCategory?.let(::renderCategoryDetail)
        activityScope.launch {
            try {
                val revoked = (application as AdminApplication).authRuntime
                    ?.sessionCoordinator?.signOutOtherSessions() == true
                sessionActionNotice = if (revoked) {
                    "Supabase Auth অন্য সব session revoke করেছে। এই device signed in আছে।"
                } else {
                    "অন্য session revoke করা যায়নি; current authenticated session পাওয়া যায়নি।"
                }
                sessionInfo = (application as AdminApplication).authRuntime
                    ?.sessionCoordinator?.currentSessionInfo()
            } catch (failure: Exception) {
                sessionActionNotice = failure.message ?: "Other-session revocation ব্যর্থ হয়েছে।"
            } finally {
                sessionActionLoading = false
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun formatEpoch(value: Long): String = if (value <= 0L) "Unavailable" else runCatching {
        ScopedAppPreferencesStore.formatInstant(
            this, scope.key, Instant.ofEpochSecond(value), "dd MMM yyyy, hh:mm a"
        )
    }.getOrDefault(value.toString())

    private fun setDetailContent() {
        (content.parent as? ViewGroup)?.removeView(content)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val detail = content
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.canvas)
            addView(header("Setting detail", scope.label) { renderRoot() })
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        scroll.addView(detail)
        setContentView(root)
    }

    private fun settingCard(setting: SettingDefinition) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(13), dp(11), dp(13), dp(11))
        background = rounded(palette.surface, 12).apply { setStroke(dp(1), palette.border) }
        addView(title(setting.displayName, 14f, true))
        addView(label(setting.settingId, 10f, palette.textTertiary), spaced())
        addView(label(setting.description, 12f, palette.textSecondary), spaced())
        addView(label(
            "Type: ${setting.valueType} • Sensitivity: ${setting.sensitivity} • ${statusLabel(setting.availability)}",
            10f, statusColor(setting.availability)
        ), spaced())
        addView(label("Owner: ${setting.owningFeature}", 10f, palette.textSecondary), spaced())
        addView(label(setting.validationSummary, 10f, palette.textTertiary), spaced())
    }

    private fun addBusinessScopeShortcuts() {
        content.addView(title("Business settings scopes", 18f, true), spaced())
        listOf(Scope.OWN, Scope.SUPPLIER, Scope.RESELLER).forEach { target ->
            val routeId = settingsRoute(target)
            if (AdminRouteRegistry.canOpen(routeId, target.owner, authenticatedPrincipal())) {
                content.addView(button("${target.label} Settings খুলুন") {
                    startActivity(Intent(this, SettingsControlCenterActivity::class.java)
                        .putExtra(EXTRA_SCOPE, target.key))
                }, spaced())
            }
        }
    }

    private fun openLinkedRoute(routeId: String) {
        val principal = authenticatedPrincipal() ?: return
        if (!AdminRouteRegistry.canOpen(routeId, scope.owner, principal)) return
        when (scope) {
            Scope.PARENT -> {
                startActivity(Intent(this, BusinessSectorActivity::class.java)
                    .putExtra(BusinessSectorActivity.EXTRA_PARENT_ROUTE, routeId))
            }
            Scope.RESELLER -> {
                startActivity(Intent(this, ResellerBusinessActivity::class.java)
                    .putExtra(ResellerBusinessActivity.EXTRA_OPEN_SCREEN, routeId))
            }
            Scope.OWN, Scope.SUPPLIER -> return
        }
        finish()
    }

    private fun header(pageTitle: String, identity: String, onBack: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setBackgroundColor(palette.surface)
            addView(button("‹") { onBack() }, LinearLayout.LayoutParams(dp(48), dp(48)))
            val titles = LinearLayout(this@SettingsControlCenterActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(label(identity, 10f, palette.brandGold, true))
                addView(title(pageTitle, 16f, true))
            }
            addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        }

    private fun infoCard(heading: String, body: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = rounded(palette.surface, 13).apply { setStroke(dp(1), palette.border) }
        addView(title(heading, 14f, true))
        addView(label(body, 12f, palette.textSecondary), spaced())
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        minHeight = dp(48)
        setOnClickListener { action() }
    }

    private fun title(value: String, size: Float, bold: Boolean) = label(
        value, size, palette.textPrimary, bold
    )

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun rounded(color: Int, radius: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun statusLabel(value: Availability) = when (value) {
        Availability.AVAILABLE -> "Available"
        Availability.NEEDS_POLICY -> "Needs policy"
        Availability.NOT_IMPLEMENTED -> "Not implemented"
        Availability.UNAVAILABLE -> "Unavailable"
    }

    private fun statusColor(value: Availability) = when (value) {
        Availability.AVAILABLE -> AdminDesignTokens.Status.success
        Availability.NEEDS_POLICY -> AdminDesignTokens.Status.warning
        Availability.NOT_IMPLEMENTED, Availability.UNAVAILABLE -> palette.textTertiary
    }

    private fun settingsRoute(scope: Scope) = when (scope) {
        Scope.PARENT -> "parent.settings.root"
        Scope.OWN -> "own.settings.root"
        Scope.SUPPLIER -> "supplier.settings.root"
        Scope.RESELLER -> "reseller.settings.root"
    }

    private fun authenticatedPrincipal(): AdminPrincipal? =
        ((application as AdminApplication).authRuntime?.sessionCoordinator?.state
            as? AdminSessionState.Authenticated)?.principal

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    @Deprecated("Legacy back dispatch retained for minSdk compatibility")
    override fun onBackPressed() {
        if (selectedCategory != null) renderRoot() else super.onBackPressed()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SCOPE = "extra_settings_scope"
    }
}
