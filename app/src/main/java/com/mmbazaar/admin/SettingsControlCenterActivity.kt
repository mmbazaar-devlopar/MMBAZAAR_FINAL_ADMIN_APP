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
import kotlinx.coroutines.flow.collect
import org.json.JSONObject
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileDraft
import com.mmbazaar.admin.feature.ownbusiness.settings.presentation.OwnBusinessProfileSettingsController
import com.mmbazaar.admin.feature.ownbusiness.settings.presentation.OwnBusinessProfileSettingsState
import java.time.Instant
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry
import com.mmbazaar.admin.feature.settings.SettingsCategoryLocalizer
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
    private var ownProfileController: OwnBusinessProfileSettingsController? = null
    private var ownProfileState = OwnBusinessProfileSettingsState()
    private var ownProfileRequested = false
    private var ownProfileDraftValues: OwnBusinessProfileDraft? = null

    override fun preferencesScopeKey(): String =
        intent?.getStringExtra(EXTRA_SCOPE)?.trim()?.lowercase()
            ?.takeIf { it in setOf("parent", "own", "supplier", "reseller") }
            ?: "parent"

    override fun onCreate(savedInstanceState: Bundle?) {
        applyScopedLocaleOverrideBeforeCreate(preferencesScopeKey())
        super.onCreate(savedInstanceState)
        scope = Scope.parse(intent.getStringExtra(EXTRA_SCOPE))
        if (scope == Scope.OWN) {
            ownProfileController = (application as AdminApplication).ownBusinessProfileSettingsRepository?.let { repository ->
                OwnBusinessProfileSettingsController(activityScope, repository)
            }
            ownProfileController?.let { controller ->
                activityScope.launch {
                    controller.state.collect { state ->
                        ownProfileState = state
                        if (state.notice != null) ownProfileDraftValues = null
                        selectedCategory?.takeIf { it.categoryId == "own.profile" }?.let(::renderCategoryDetail)
                    }
                }
            }
        }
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
        root.addView(header(getString(R.string.settings_control_center_title), scope.label) { finish() })
        val scroll = ScrollView(this).apply { isFillViewport = true }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(title(getString(R.string.settings_title), 25f, true))
        content.addView(label(
            getString(R.string.settings_scope_description, scope.label),
            13f, palette.textSecondary
        ), spaced())

        if (scope == Scope.PARENT) addBusinessScopeShortcuts()

        val categories = SettingsCategoryRegistry.forScope(scope)
        val available = categories.count { it.availability == Availability.AVAILABLE }
        val policy = categories.count { it.availability == Availability.NEEDS_POLICY }
        val pending = categories.count { it.availability == Availability.NOT_IMPLEMENTED }
        content.addView(infoCard(
            getString(R.string.settings_capability_status),
            getString(R.string.settings_capability_summary, available, policy, pending)
        ), spaced())

        search = EditText(this).apply {
            hint = getString(R.string.settings_search_hint)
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
        content.addView(title(getString(R.string.settings_categories), 18f, true), spaced())
        val categoryContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(categoryContainer, spaced())
        categoryHost = categoryContainer
        renderCategories()

        content.addView(title(getString(R.string.settings_recently_changed), 18f, true), spaced())
        content.addView(infoCard(
            getString(R.string.settings_scope_history_title),
            getString(R.string.settings_scope_history_description)
        ), spaced())
        content.addView(title(getString(R.string.settings_pending_approvals), 18f, true), spaced())
        content.addView(infoCard(
            getString(R.string.settings_no_approval_queue_title),
            getString(R.string.settings_no_approval_queue_description)
        ), spaced())
        setContentView(root)
    }

    private lateinit var categoryHost: LinearLayout

    private fun renderCategories() {
        if (!::categoryHost.isInitialized) return
        categoryHost.removeAllViews()
        val query = if (::search.isInitialized) search.text.toString().trim() else ""
        val items = SettingsCategoryRegistry.forScope(scope).map {
            SettingsCategoryLocalizer.localize(this, it)
        }.filter { category ->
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
            categoryHost.addView(infoCard(getString(R.string.settings_no_category), getString(R.string.settings_change_search)), spaced())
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
                getString(R.string.settings_category_meta, category.owningFeature, statusLabel(category.availability), category.definitions.size),
                11f, statusColor(category.availability)
            ), spaced())
            categoryHost.addView(card, spaced())
        }
    }

    private fun renderCategoryDetail(category: Category) {
        selectedCategory = category
        content.removeAllViews()
        content.addView(button(getString(R.string.settings_back_to_categories)) { renderRoot() }, spaced())
        content.addView(title(category.title, 24f, true), spaced())
        content.addView(label(getString(R.string.settings_category_scope_format, scope.label, category.owningFeature), 12f, palette.textSecondary), spaced())
        content.addView(infoCard(statusLabel(category.availability), category.statusReason), spaced())
        content.addView(title(getString(R.string.settings_typed_contracts), 18f, true), spaced())

        category.definitions.forEach { setting ->
            content.addView(settingCard(setting), spaced())
        }
        if (category.categoryId == "parent.brand_presence") {
            renderBrandPresenceControls()
        } else if (category.categoryId == "${scope.key}.locale") {
            renderScopedPreferenceControls()
        } else if (category.categoryId == "parent.security") {
            renderSecuritySessionControls()
        } else if (category.categoryId == "own.profile") {
            renderOwnBusinessProfileControls()
        } else if (category.availability == Availability.AVAILABLE && category.linkedRouteId != null) {
            content.addView(button(getString(R.string.settings_open_owning_feature)) { openLinkedRoute(category.linkedRouteId) }, spaced())
        } else {
            content.addView(infoCard(
                getString(R.string.settings_no_editable_controls_title),
                getString(R.string.settings_no_editable_controls_description)
            ), spaced())
        }
        content.addView(infoCard(
            getString(R.string.settings_change_lifecycle_title),
            getString(R.string.settings_change_lifecycle_description)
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
        PreferenceContract("language", getString(R.string.settings_language_title),
            getString(R.string.settings_language_description), "bn",
            listOf(getString(R.string.settings_language_bengali) to "bn", getString(R.string.settings_language_english) to "en")),
        PreferenceContract("timezone", getString(R.string.settings_timezone_title),
            getString(R.string.settings_timezone_description), "Asia/Dhaka",
            listOf("Asia/Dhaka" to "Asia/Dhaka", "UTC" to "UTC")),
        PreferenceContract("theme", getString(R.string.settings_theme_title),
            getString(R.string.settings_theme_description), "system",
            listOf(getString(R.string.settings_theme_system) to "system", getString(R.string.settings_theme_light) to "light", getString(R.string.settings_theme_dark) to "dark"))
    )

    private fun renderScopedPreferenceControls() {
        content.addView(infoCard(
            getString(R.string.settings_independent_preferences_title),
            getString(R.string.settings_independent_preferences_description)
        ), spaced())
        scopedSettingsNotice?.let { content.addView(infoCard(getString(R.string.settings_save_result), it), spaced()) }
        when {
            scopedSettingsLoading -> content.addView(infoCard(getString(R.string.settings_preferences), getString(R.string.settings_loading_preferences)), spaced())
            scopedSettingsError != null -> {
                content.addView(infoCard(getString(R.string.settings_preferences_unavailable), scopedSettingsError.orEmpty()), spaced())
                content.addView(button(getString(R.string.settings_reload_preferences)) { loadScopedSettings() }, spaced())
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
                            valueLabel + if (saved == null) getString(R.string.settings_default_not_saved) else getString(R.string.settings_version_suffix, saved.version),
                            13f,palette.textPrimary
                        ),spaced())
                        addView(button(getString(R.string.settings_change_preference)) {
                            chooseScopedPreference(contract, saved)
                        },spaced())
                    }
                    content.addView(card,spaced())
                }
                content.addView(title(getString(R.string.settings_immutable_history),18f,true),spaced())
                if (snapshot?.history.isNullOrEmpty()) {
                    content.addView(infoCard(getString(R.string.settings_no_preference_changes), getString(R.string.settings_no_preference_changes_description)),spaced())
                } else {
                    snapshot!!.history.forEach { event ->
                        content.addView(infoCard(
                            event.settingId,
                            getString(R.string.settings_history_event_format, event.previousValue ?: getString(R.string.common_not_supplied), event.nextValue, event.previousVersion, event.nextVersion, event.actorId, event.createdAt)
                        ),spaced())
                    }
                }
                content.addView(button(getString(R.string.settings_refresh_history)) { loadScopedSettings() },spaced())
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
            .setNegativeButton(getString(R.string.common_cancel),null)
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
                scopedSettingsError = failure.message ?: getString(R.string.settings_load_failed)
            } finally {
                scopedSettingsLoading = false
                selectedCategory?.takeIf { it.categoryId == "${scope.key}.locale" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun saveScopedPreference(settingId: String, value: String, expectedVersion: Long) {
        if (!AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_SETTINGS)) {
            scopedSettingsNotice = getString(R.string.settings_permission_denied)
            selectedCategory?.let(::renderCategoryDetail)
            return
        }
        scopedSettingsNotice = getString(R.string.settings_saving_preference)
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
                scopedSettingsNotice = getString(R.string.settings_preference_saved)
                scopedSettingsError = null
                if (presentationChanged && !isFinishing && !isDestroyed) recreate()
            } catch (failure: Exception) {
                scopedSettingsNotice = failure.message ?: getString(R.string.settings_preference_save_failed)
            } finally {
                selectedCategory?.takeIf { it.categoryId == "${scope.key}.locale" }?.let(::renderCategoryDetail)
            }
        }
    }



    private fun renderOwnBusinessProfileControls() {
        if (scope != Scope.OWN) {
            content.addView(infoCard(getString(R.string.own_profile_unavailable), getString(R.string.own_profile_scope_notice)), spaced())
            return
        }
        val controller = ownProfileController
        if (controller == null) {
            content.addView(infoCard(getString(R.string.own_profile_unavailable), getString(R.string.settings_load_failed)), spaced())
            return
        }
        if (!ownProfileRequested) {
            ownProfileRequested = true
            controller.load()
        }
        content.addView(infoCard(
            getString(R.string.own_profile_current),
            getString(R.string.own_profile_scope_notice)
        ), spaced())
        ownProfileState.notice?.let {
            content.addView(infoCard(getString(R.string.settings_save_result), ownProfileMessage(it)), spaced())
        }
        ownProfileState.error?.let {
            content.addView(infoCard(getString(R.string.settings_preferences_unavailable), ownProfileMessage(it)), spaced())
            content.addView(button(getString(R.string.own_profile_reload)) {
                ownProfileDraftValues = null
                controller.load()
            }, spaced())
        }
        if (ownProfileState.loading) {
            content.addView(infoCard(getString(R.string.own_profile_current), getString(R.string.own_profile_loading)), spaced())
            return
        }
        if (ownProfileState.error != null && ownProfileState.profile == null) return

        val profile = ownProfileState.profile
        if (profile != null) {
            content.addView(infoCard(
                profile.displayName,
                buildString {
                    if (profile.legalName.isNotBlank()) append(getString(R.string.own_profile_legal_name) + ": " + profile.legalName + "\n")
                    if (profile.supportEmail.isNotBlank()) append(getString(R.string.own_profile_support_email) + ": " + profile.supportEmail + "\n")
                    if (profile.supportPhone.isNotBlank()) append(getString(R.string.own_profile_support_phone) + ": " + profile.supportPhone + "\n")
                    if (profile.businessAddress.isNotBlank()) append(getString(R.string.own_profile_address) + ": " + profile.businessAddress + "\n")
                    if (profile.websiteUrl.isNotBlank()) append(getString(R.string.own_profile_website) + ": " + profile.websiteUrl + "\n")
                    append(getString(R.string.own_profile_version, profile.version, profile.updatedAt.ifBlank { getString(R.string.common_not_supplied) }))
                }
            ), spaced())
        }

        content.addView(title(getString(R.string.own_profile_edit_title), 17f, true), spaced())
        val draft = ownProfileDraftValues
        val displayName = ownProfileInput(getString(R.string.own_profile_display_name_hint), draft?.displayName ?: profile?.displayName.orEmpty())
        val legalName = ownProfileInput(getString(R.string.own_profile_legal_name_hint), draft?.legalName ?: profile?.legalName.orEmpty())
        val supportEmail = ownProfileInput(
            getString(R.string.own_profile_support_email_hint), draft?.supportEmail ?: profile?.supportEmail.orEmpty(),
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )
        val supportPhone = ownProfileInput(
            getString(R.string.own_profile_support_phone_hint), draft?.supportPhone ?: profile?.supportPhone.orEmpty(),
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        )
        val address = ownProfileInput(getString(R.string.own_profile_address_hint), draft?.businessAddress ?: profile?.businessAddress.orEmpty(), multiline = true)
        val website = ownProfileInput(
            getString(R.string.own_profile_website_hint), draft?.websiteUrl ?: profile?.websiteUrl.orEmpty(),
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        )
        val reason = ownProfileInput(getString(R.string.own_profile_reason_hint), draft?.reason.orEmpty(), multiline = true)
        listOf(displayName, legalName, supportEmail, supportPhone, address, website, reason).forEach {
            content.addView(it, spaced())
        }
        content.addView(button(
            if (ownProfileState.saving) getString(R.string.own_profile_saving) else getString(R.string.own_profile_save)
        ) {
            if (!ownProfileState.saving) {
                saveOwnBusinessProfile(
                    displayName.text.toString(),
                    legalName.text.toString(),
                    supportEmail.text.toString(),
                    supportPhone.text.toString(),
                    address.text.toString(),
                    website.text.toString(),
                    reason.text.toString()
                )
            }
        }.apply { isEnabled = !ownProfileState.saving }, spaced())
        content.addView(button(getString(R.string.own_profile_refresh)) { ownProfileDraftValues = null; controller.load() }, spaced())

        content.addView(title(getString(R.string.own_profile_history), 17f, true), spaced())
        if (ownProfileState.history.isEmpty()) {
            content.addView(infoCard(getString(R.string.own_profile_history), getString(R.string.own_profile_no_history)), spaced())
        } else {
            ownProfileState.history.forEach { event ->
                content.addView(infoCard(
                    getString(R.string.own_profile_history_event, event.nextVersion, event.createdAt, event.reason, event.actorId.takeLast(8)),
                    ownProfileChangedFields(event)
                ), spaced())
            }
        }
    }

    private fun ownProfileInput(
        hintText: String,
        value: String,
        multiline: Boolean = false,
        inputType: Int = android.text.InputType.TYPE_CLASS_TEXT
    ) = EditText(this).apply {
        hint = hintText
        setText(value)
        this.inputType = inputType
        if (multiline) {
            setSingleLine(false)
            minLines = 2
            gravity = Gravity.TOP
        } else {
            setSingleLine(true)
        }
        contentDescription = hintText
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = rounded(palette.surface, 10).apply { setStroke(dp(1), palette.border) }
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textSecondary)
    }

    private fun saveOwnBusinessProfile(
        displayNameValue: String,
        legalNameValue: String,
        supportEmailValue: String,
        supportPhoneValue: String,
        addressValue: String,
        websiteValue: String,
        reasonValue: String
    ) {
        if (!AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_SETTINGS)) {
            Toast.makeText(this, getString(R.string.own_profile_save_denied), Toast.LENGTH_LONG).show()
            return
        }
        val display = displayNameValue.trim()
        val legal = legalNameValue.trim()
        val email = supportEmailValue.trim()
        val phone = supportPhoneValue.trim()
        val address = addressValue.trim()
        val website = websiteValue.trim()
        val reason = reasonValue.trim()
        val validationError = when {
            display.length !in 2..120 -> getString(R.string.own_profile_display_required)
            legal.length > 160 || address.length > 500 -> getString(R.string.own_profile_fields_length)
            email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                getString(R.string.own_profile_email_invalid)
            phone.isNotBlank() && !Regex("^[0-9+() .-]{7,24}$").matches(phone) ->
                getString(R.string.own_profile_phone_invalid)
            website.isNotBlank() && runCatching { Uri.parse(website) }
                .getOrNull()?.let { it.scheme == "https" && !it.host.isNullOrBlank() } != true ->
                getString(R.string.own_profile_website_invalid)
            reason.length !in 3..500 -> getString(R.string.own_profile_reason_required)
            else -> null
        }
        if (validationError != null) {
            Toast.makeText(this, validationError, Toast.LENGTH_LONG).show()
            return
        }
        val draft = OwnBusinessProfileDraft(
            displayName = display,
            legalName = legal,
            supportEmail = email,
            supportPhone = phone,
            businessAddress = address,
            websiteUrl = website,
            reason = reason
        )
        ownProfileDraftValues = draft
        ownProfileController?.save(draft)
    }


    private fun ownProfileChangedFields(event: com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileChange): String {
        val previous = runCatching { JSONObject(event.previousValue ?: "{}") }.getOrDefault(JSONObject())
        val next = runCatching { JSONObject(event.nextValue) }.getOrDefault(JSONObject())
        val fields = listOf(
            "display_name" to getString(R.string.settings_definition_own_profile_identity_name),
            "legal_name" to getString(R.string.settings_definition_own_profile_legal_name_name),
            "support_email" to getString(R.string.settings_definition_own_profile_support_email_name),
            "support_phone" to getString(R.string.settings_definition_own_profile_support_phone_name),
            "business_address" to getString(R.string.settings_definition_own_profile_address_name),
            "website_url" to getString(R.string.settings_definition_own_profile_website_name)
        ).filter { (key, _) -> previous.optString(key) != next.optString(key) }
            .map { it.second }
        return if (fields.isEmpty()) getString(R.string.own_profile_no_field_changes)
        else getString(R.string.own_profile_changed_fields, fields.joinToString())
    }

    private fun ownProfileMessage(value: String): String = when (value) {
        "Own Business profile settings saved." -> getString(R.string.own_profile_saved)
        "Own Business profile settings saved; audit history refresh is pending." -> getString(R.string.own_profile_saved_pending)
        "Own Business profile changed elsewhere. Reload before saving." -> getString(R.string.own_profile_conflict)
        "Own Business profile version is stale; reload before saving" -> getString(R.string.own_profile_conflict)
        "Own Business profile settings could not be loaded." -> getString(R.string.own_profile_load_error)
        "Own Business profile settings could not be saved." -> getString(R.string.own_profile_save_error)
        "Support email is invalid" -> getString(R.string.own_profile_email_error)
        "Support phone is invalid" -> getString(R.string.own_profile_phone_error)
        "Website must be a valid HTTPS URL" -> getString(R.string.own_profile_website_error)
        "Own Business profile fields are outside allowed limits" -> getString(R.string.own_profile_fields_error)
        "Own Business profile request is invalid" -> getString(R.string.own_profile_request_error)
        "Own Business settings permission required" -> getString(R.string.own_profile_save_denied)
        else -> value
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
            sessionInfoLoading -> content.addView(infoCard(getString(R.string.security_current_session), getString(R.string.security_session_claims_loading)), spaced())
            sessionInfoError != null -> content.addView(infoCard(getString(R.string.security_current_session_unavailable), sessionInfoError.orEmpty()), spaced())
            sessionInfo == null -> content.addView(infoCard(
                getString(R.string.security_current_session_unavailable),
                getString(R.string.security_session_metadata_unavailable)
            ), spaced())
            else -> {
                val info = requireNotNull(sessionInfo)
                val shortId = if (info.sessionId.length > 16) {
                    info.sessionId.take(8) + "…" + info.sessionId.takeLast(4)
                } else info.sessionId
                content.addView(infoCard(
                    getString(R.string.security_authenticated_session),
                    getString(R.string.security_session_metadata_format, shortId, formatEpoch(info.issuedAtEpochSeconds), formatEpoch(info.expiresAtEpochSeconds), info.assuranceLevel.ifBlank { getString(R.string.common_not_supplied) }, info.authenticationMethods.joinToString().ifBlank { getString(R.string.common_not_supplied) })
                ), spaced())
            }
        }
        if (sessionActionNotice != null) {
            content.addView(infoCard(getString(R.string.security_action), sessionActionNotice.orEmpty()), spaced())
        }
        renderMfaStatusControls()
        renderSecurityEvents()
        content.addView(button(getString(R.string.security_refresh_session_metadata)) {
            sessionInfoLoaded = false
            sessionInfoError = null
            loadCurrentSessionInfo()
            selectedCategory?.let(::renderCategoryDetail)
        }, spaced())
        content.addView(button(
            if (sessionActionLoading) getString(R.string.security_revoking_sessions) else getString(R.string.security_sign_out_other_sessions)
        ) {
            if (!sessionActionLoading) confirmRevokeOtherSessions()
        }.apply { isEnabled = !sessionActionLoading }, spaced())
        content.addView(infoCard(
            getString(R.string.security_provider_session_behavior_title),
            getString(R.string.security_provider_session_behavior_description)
        ), spaced())
        content.addView(infoCard(
            getString(R.string.security_device_inventory_title),
            getString(R.string.security_device_inventory_description)
        ), spaced())
    }



    private fun renderSecurityEvents() {
        content.addView(title(getString(R.string.security_audit_events), 18f, true), spaced())
        when {
            securityEventsLoading -> content.addView(infoCard(getString(R.string.security_audit), getString(R.string.security_events_loading)), spaced())
            securityEventsError != null -> content.addView(infoCard(getString(R.string.security_audit_unavailable), securityEventsError.orEmpty()), spaced())
            securityEvents.isEmpty() -> content.addView(infoCard(getString(R.string.security_no_events), getString(R.string.security_no_events_description)), spaced())
            else -> securityEvents.forEach { event ->
                val masked = if (event.sessionId.length > 16) {
                    event.sessionId.take(8) + "…" + event.sessionId.takeLast(4)
                } else event.sessionId
                content.addView(infoCard(
                    event.eventType.replace('_', ' ').uppercase(),
                    getString(R.string.security_event_format, event.createdAt, masked, event.actorId, event.detail)
                ), spaced())
            }
        }
        content.addView(button(getString(R.string.security_refresh_audit)) {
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
                securityEventsError = failure.message ?: getString(R.string.security_audit_load_failed)
            } finally {
                securityEventsLoading = false
                securityEventsLoaded = true
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun renderMfaStatusControls() {
        content.addView(title(getString(R.string.security_mfa_factor_status), 18f, true), spaced())
        when {
            mfaStatusLoading -> content.addView(infoCard(getString(R.string.security_mfa_status), getString(R.string.security_auth_factors_loading)), spaced())
            mfaStatusError != null -> content.addView(infoCard(getString(R.string.security_mfa_status_unavailable), mfaStatusError.orEmpty()), spaced())
            mfaStatus == null -> content.addView(infoCard(getString(R.string.security_mfa_status_unavailable), getString(R.string.security_mfa_user_status_unavailable)), spaced())
            else -> {
                val status = requireNotNull(mfaStatus)
                content.addView(infoCard(
                    getString(R.string.security_authenticator_assurance),
                    getString(R.string.security_mfa_assurance_format, status.currentAssuranceLevel.ifBlank { getString(R.string.common_unknown) }, status.verifiedFactors.size, status.unverifiedFactors.size)
                ), spaced())
                if (status.factors.isEmpty()) {
                    content.addView(infoCard(getString(R.string.security_no_mfa_factors), getString(R.string.security_no_mfa_factors_description)), spaced())
                } else {
                    status.factors.forEach { factor ->
                        content.addView(infoCard(
                            "${factor.factorType.uppercase()} • ${factor.status}",
                            getString(R.string.security_mfa_factor_format, factor.friendlyName.ifBlank { getString(R.string.security_unnamed_factor) }, factor.createdAt.ifBlank { getString(R.string.common_not_supplied) }, factor.factorId.take(8))
                        ), spaced())
                    }
                }
            }
        }
        content.addView(button(getString(R.string.security_refresh_mfa_status)) {
            mfaStatusLoaded = false
            mfaStatusError = null
            loadCurrentMfaStatus()
            selectedCategory?.let(::renderCategoryDetail)
        }, spaced())
        content.addView(infoCard(
            getString(R.string.security_mfa_readiness_title),
            getString(R.string.security_mfa_readiness_description)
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
                mfaStatusError = failure.message ?: getString(R.string.security_mfa_load_failed)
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
                sessionInfoError = failure.message ?: getString(R.string.security_session_metadata_load_failed)
            } finally {
                sessionInfoLoading = false
                sessionInfoLoaded = true
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun confirmRevokeOtherSessions() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.security_revoke_sessions_title))
            .setMessage(getString(R.string.security_revoke_sessions_message))
            .setNegativeButton(getString(R.string.common_cancel), null)
            .setPositiveButton(getString(R.string.security_revoke_other_sessions)) { _, _ -> revokeOtherSessions() }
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
                    getString(R.string.security_sessions_revoked)
                } else {
                    getString(R.string.security_sessions_not_revoked)
                }
                sessionInfo = (application as AdminApplication).authRuntime
                    ?.sessionCoordinator?.currentSessionInfo()
            } catch (failure: Exception) {
                sessionActionNotice = failure.message ?: getString(R.string.security_revoke_sessions_failed)
            } finally {
                sessionActionLoading = false
                selectedCategory?.takeIf { it.categoryId == "parent.security" }?.let(::renderCategoryDetail)
            }
        }
    }

    private fun formatEpoch(value: Long): String = if (value <= 0L) getString(R.string.common_unavailable) else runCatching {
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
            addView(header(getString(R.string.settings_detail_title), scope.label) { renderRoot() })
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
            getString(R.string.settings_definition_metadata, setting.valueType, setting.sensitivity, statusLabel(setting.availability)),
            10f, statusColor(setting.availability)
        ), spaced())
        addView(label(getString(R.string.settings_owner_format, setting.owningFeature), 10f, palette.textSecondary), spaced())
        addView(label(setting.validationSummary, 10f, palette.textTertiary), spaced())
    }

    private fun addBusinessScopeShortcuts() {
        content.addView(title(getString(R.string.settings_business_scopes), 18f, true), spaced())
        listOf(Scope.OWN, Scope.SUPPLIER, Scope.RESELLER).forEach { target ->
            val routeId = settingsRoute(target)
            if (AdminRouteRegistry.canOpen(routeId, target.owner, authenticatedPrincipal())) {
                content.addView(button(getString(R.string.settings_open_business_scope, target.label)) {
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
            Scope.OWN -> {
                startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java)
                    .putExtra(OwnBusinessWorkspaceActivity.EXTRA_OPEN_SCREEN, routeId))
            }
            Scope.SUPPLIER -> return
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
        Availability.AVAILABLE -> getString(R.string.common_available)
        Availability.NEEDS_POLICY -> getString(R.string.settings_needs_policy)
        Availability.NOT_IMPLEMENTED -> getString(R.string.settings_not_implemented)
        Availability.UNAVAILABLE -> getString(R.string.common_unavailable)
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
