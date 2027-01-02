package com.mmbazaar.admin.feature.settings

import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry

/**
 * Scope-owned settings catalogue. This registry describes settings contracts only;
 * it is deliberately not a generic key/value store and does not grant permissions.
 */
internal object SettingsCategoryRegistry {
    enum class Scope(val key: String, val label: String, val owner: AdminRouteRegistry.AppOwner) {
        PARENT("parent", "PARENT ADMIN", AdminRouteRegistry.AppOwner.PARENT),
        OWN("own", "OWN BUSINESS", AdminRouteRegistry.AppOwner.OWN),
        SUPPLIER("supplier", "SUPPLIER BUSINESS", AdminRouteRegistry.AppOwner.SUPPLIER),
        RESELLER("reseller", "RESELLER BUSINESS", AdminRouteRegistry.AppOwner.RESELLER);

        companion object {
            fun parse(value: String?): Scope =
                values().firstOrNull { it.key == value?.trim()?.lowercase() } ?: PARENT
        }
    }

    enum class Availability { AVAILABLE, NOT_IMPLEMENTED, NEEDS_POLICY, UNAVAILABLE }
    enum class ValueType {
        READ_ONLY, TOGGLE, TEXT, NUMBER, PERCENTAGE, CURRENCY, DATE_TIME,
        SECRET_REFERENCE, POLICY, PERMISSION_MATRIX, ACTION
    }
    enum class Sensitivity { PUBLIC, INTERNAL, SENSITIVE, SECRET }

    data class SettingDefinition(
        val settingId: String,
        val displayName: String,
        val description: String,
        val valueType: ValueType,
        val availability: Availability,
        val requiredPermission: AdminAction,
        val sensitivity: Sensitivity,
        val validationSummary: String,
        val owningFeature: String
    )

    data class Category(
        val categoryId: String,
        val scope: Scope,
        val title: String,
        val description: String,
        val owningFeature: String,
        val availability: Availability,
        val linkedRouteId: String?,
        val definitions: List<SettingDefinition>,
        val statusReason: String
    )

    private fun definition(
        id: String,
        name: String,
        description: String,
        type: ValueType,
        availability: Availability,
        sensitivity: Sensitivity = Sensitivity.INTERNAL,
        validation: String = "Feature-owned validation contract is not registered yet.",
        owner: String
    ) = SettingDefinition(
        settingId = id,
        displayName = name,
        description = description,
        valueType = type,
        availability = availability,
        requiredPermission = AdminAction.MANAGE_SETTINGS,
        sensitivity = sensitivity,
        validationSummary = validation,
        owningFeature = owner
    )

    private fun category(
        id: String,
        scope: Scope,
        title: String,
        description: String,
        owner: String,
        availability: Availability,
        route: String? = null,
        reason: String,
        vararg definitions: SettingDefinition
    ) = Category(id, scope, title, description, owner, availability, route, definitions.toList(), reason)

    val categories: List<Category> = listOf(
        category("parent.account", Scope.PARENT, "Account & Profile",
            "বর্তমান authenticated account-এর পরিচয় ও session action।",
            "Identity", Availability.AVAILABLE, "parent.profile",
            "শুধু বিদ্যমান read-only profile summary উপলব্ধ; profile edit contract নেই।",
            definition("parent.account.identity", "Account identity", "বর্তমান account type ও signed-in identity দেখুন।", ValueType.READ_ONLY, Availability.AVAILABLE, owner = "Identity"),
            definition("parent.account.session", "Session action", "Session coordinator-এর বিদ্যমান sign-out action।", ValueType.ACTION, Availability.AVAILABLE, owner = "Identity")),
        category("parent.people", Scope.PARENT, "Users, Roles & Permissions",
            "Staff account ও permission management-এর বিদ্যমান feature entry।",
            "People Management", Availability.AVAILABLE, "parent.people.permissions",
            "বিদ্যমান People Management screen-এ account ও permission action রয়েছে।",
            definition("parent.people.role_matrix", "Role & permission matrix", "Server-enforced role access পরিচালনা।", ValueType.PERMISSION_MATRIX, Availability.AVAILABLE, owner = "People Management")),
        category("parent.audit", Scope.PARENT, "Audit & Activity",
            "Parent-level activity history ও alert review।",
            "Activity", Availability.AVAILABLE, "parent.activity.alerts",
            "বিদ্যমান activity feed উপলব্ধ; settings-specific change history আলাদা করে এখনো নেই।",
            definition("parent.audit.activity", "Activity history", "Actor ও event অনুযায়ী activity review।", ValueType.READ_ONLY, Availability.AVAILABLE, owner = "Activity")),
        category("parent.overview", Scope.PARENT, "Global Overview",
            "Business source-labelled global operational overview।",
            "Global Overview", Availability.AVAILABLE, "parent.global.overview",
            "Read-oriented global overview আছে; এখানে কোনো business policy edit করা হয় না।",
            definition("parent.overview.summary", "Business overview", "প্রতিটি business-এর আলাদা source-labelled summary।", ValueType.READ_ONLY, Availability.AVAILABLE, owner = "Global Overview")),
        category("parent.security", Scope.PARENT, "Security, Sessions & Devices",
            "Current authenticated session details, other-session revocation, MFA readiness and device visibility.",
            "Identity & Security", Availability.AVAILABLE, null,
            "Current JWT session metadata and revoke-other-sessions are available. Supabase Auth client API does not expose a per-device session listing; MFA administration remains unavailable.",
            definition("parent.security.current_session", "Current session", "Read-only session ID, issue/expiry, assurance level and authentication methods from the current JWT.", ValueType.READ_ONLY, Availability.AVAILABLE, Sensitivity.SENSITIVE, owner = "Identity & Security"),
            definition("parent.security.revoke_others", "Revoke other sessions", "Supabase Auth signOut scope=others; current device remains signed in.", ValueType.ACTION, Availability.AVAILABLE, Sensitivity.SENSITIVE, owner = "Identity & Security"),
            definition("parent.security.devices", "Per-device inventory", "Provider does not expose a supported list API for every active session/device.", ValueType.READ_ONLY, Availability.NOT_IMPLEMENTED, Sensitivity.SENSITIVE, owner = "Identity & Security"),
            definition("parent.security.mfa_status", "MFA factor status", "Read-only verified/unverified factor list and current AAL.", ValueType.READ_ONLY, Availability.AVAILABLE, Sensitivity.SENSITIVE, owner = "Identity & Security"),
            definition("parent.security.audit", "Security action audit", "Immutable app-owned log of session revocation actions with actor and session correlation.", ValueType.READ_ONLY, Availability.AVAILABLE, Sensitivity.SENSITIVE, owner = "Identity & Security"),
            definition("parent.security.mfa_enrollment", "MFA enrollment & recovery", "Enrollment, sign-in challenge, recovery and enforcement need a complete approved recovery policy and sign-in gate.", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Identity & Security")),
        category("parent.integrations", Scope.PARENT, "Integration Registry",
            "Approved provider, webhook, secret reference, connection health ও retry governance।",
            "Integration Platform", Availability.NOT_IMPLEMENTED, null,
            "Provider registry ও secret-manager contract না থাকায় কোনো credential form দেখানো হচ্ছে না।",
            definition("parent.integrations.credentials", "Secret references", "Credential plaintext নয়; secret-manager reference।", ValueType.SECRET_REFERENCE, Availability.NOT_IMPLEMENTED, Sensitivity.SECRET, owner = "Integration Platform"),
            definition("parent.integrations.webhooks", "Webhook registry", "Signature, replay protection ও delivery log।", ValueType.POLICY, Availability.NOT_IMPLEMENTED, Sensitivity.SENSITIVE, owner = "Integration Platform")),
        category("parent.brand_presence", Scope.PARENT, "Brand Presence & Social Channels",
            "MM BAZAAR-এর official website ও social channel-এর verified public destination এক জায়গায় সংরক্ষণ ও খোলা।",
            "Brand Presence", Availability.AVAILABLE, null,
            "Public profile URL-গুলো Parent Admin permission দিয়ে server-side validate ও versioned audit event সহ সংরক্ষিত হয়। এটি provider OAuth/API authorization নয়।",
            definition("parent.brand_presence.public_links", "Official public channel links", "Website, TikTok, Facebook Page ও YouTube Channel-এর HTTPS destination।", ValueType.TEXT, Availability.AVAILABLE, Sensitivity.PUBLIC, "Only the configured MM BAZAAR website and supported official channel URL patterns are accepted.", owner = "Brand Presence")),
        category("parent.governance", Scope.PARENT, "Data Governance & Privacy",
            "Export, retention, consent, data subject request ও privacy incident governance।",
            "Data Governance", Availability.NEEDS_POLICY, null,
            "Legal retention duration, consent purpose ও export approval policy অনুমোদিত নয়।",
            definition("parent.governance.retention", "Retention policy", "Data-class-specific retention duration।", ValueType.NUMBER, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Data Governance"),
            definition("parent.governance.export", "Data export approval", "Scope-limited export permission and approval।", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Data Governance")),
        category("parent.locale", Scope.PARENT, "Language, Locale & Appearance",
            "Language, timezone, number/currency formatting, theme ও accessibility preference।",
            "App Preferences", Availability.AVAILABLE, null,
            "Parent preference records are versioned and applied at Parent Activity presentation boundaries; hard-coded feature copy still needs full resource localization.",
            definition("parent.locale.language", "Language", "Bangla/English locale selection।", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: bn, en.", owner = "App Preferences"),
            definition("parent.locale.timezone", "Timezone", "Display timezone preference।", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: Asia/Dhaka, UTC.", owner = "App Preferences"),
            definition("parent.locale.theme", "Appearance", "Light/dark appearance preference।", ValueType.TOGGLE, Availability.AVAILABLE, validation = "Allowed values: system, light, dark.", owner = "App Preferences")),
        category("parent.operations", Scope.PARENT, "Maintenance, Release & Recovery",
            "Maintenance mode, release channel, backup and recovery visibility।",
            "Platform Operations", Availability.NOT_IMPLEMENTED, null,
            "Operational health, backup/restore ও maintenance backend contract নেই।",
            definition("parent.operations.maintenance", "Maintenance mode", "Controlled availability switch।", ValueType.TOGGLE, Availability.NOT_IMPLEMENTED, Sensitivity.SENSITIVE, owner = "Platform Operations"),
            definition("parent.operations.backup", "Backup & recovery", "Backup status and restore drill metadata।", ValueType.READ_ONLY, Availability.NOT_IMPLEMENTED, Sensitivity.SENSITIVE, owner = "Platform Operations")),
        category("parent.ai", Scope.PARENT, "AI Agent Governance",
            "Allowlisted agent scope, action approval ও emergency revoke।",
            "AI Governance", Availability.NOT_IMPLEMENTED, null,
            "Agent registry ও delegated-action policy contract নেই।",
            definition("parent.ai.allowlist", "Agent allowlist", "Agent scope and permitted action registry।", ValueType.POLICY, Availability.NOT_IMPLEMENTED, Sensitivity.SENSITIVE, owner = "AI Governance")),

        category("own.locale", Scope.OWN, "Own Business App Preferences",
            "শুধু Own Business application-এর language, display timezone ও appearance preference।",
            "Own App Preferences", Availability.AVAILABLE, null,
            "Own preference records Parent, Supplier ও Reseller scope থেকে আলাদা versioned store-এ থাকে।",
            definition("own.locale.language", "Language", "Own Business interface language.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: bn, en.", owner = "Own App Preferences"),
            definition("own.locale.timezone", "Display timezone", "Own Business date/time display timezone.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: Asia/Dhaka, UTC.", owner = "Own App Preferences"),
            definition("own.locale.theme", "Appearance", "Own Business display theme preference.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: system, light, dark.", owner = "Own App Preferences")),
        category("supplier.locale", Scope.SUPPLIER, "Supplier Business App Preferences",
            "শুধু Supplier Business application-এর language, display timezone ও appearance preference।",
            "Supplier App Preferences", Availability.AVAILABLE, null,
            "Supplier preference records Parent, Own ও Reseller scope থেকে আলাদা versioned store-এ থাকে।",
            definition("supplier.locale.language", "Language", "Supplier Business interface language.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: bn, en.", owner = "Supplier App Preferences"),
            definition("supplier.locale.timezone", "Display timezone", "Supplier Business date/time display timezone.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: Asia/Dhaka, UTC.", owner = "Supplier App Preferences"),
            definition("supplier.locale.theme", "Appearance", "Supplier Business display theme preference.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: system, light, dark.", owner = "Supplier App Preferences")),
        category("reseller.locale", Scope.RESELLER, "Reseller Business App Preferences",
            "শুধু Reseller Business application-এর language, display timezone ও appearance preference।",
            "Reseller App Preferences", Availability.AVAILABLE, null,
            "Reseller preference records Parent, Own ও Supplier scope থেকে আলাদা versioned store-এ থাকে।",
            definition("reseller.locale.language", "Language", "Reseller Business interface language.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: bn, en.", owner = "Reseller App Preferences"),
            definition("reseller.locale.timezone", "Display timezone", "Reseller Business date/time display timezone.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: Asia/Dhaka, UTC.", owner = "Reseller App Preferences"),
            definition("reseller.locale.theme", "Appearance", "Reseller Business display theme preference.", ValueType.TEXT, Availability.AVAILABLE, validation = "Allowed values: system, light, dark.", owner = "Reseller App Preferences")),

        category("own.profile", Scope.OWN, "Business Profile",
            "Own Business legal identity, public display name and support contact settings.",
            "Own Business Profile", Availability.AVAILABLE, null,
            "Own Business profile is stored in a dedicated Own-only table with optimistic versioning and immutable audit history. Locale, timezone and appearance remain separate scoped preferences.",
            definition("own.profile.identity", "Display name", "Public-facing Own Business display name.", ValueType.TEXT, Availability.AVAILABLE, validation = "Required, 2–120 characters.", owner = "Own Business Profile"),
            definition("own.profile.legal_name", "Legal business name", "Registered legal name when different from display name.", ValueType.TEXT, Availability.AVAILABLE, validation = "Optional, up to 160 characters.", owner = "Own Business Profile"),
            definition("own.profile.support_email", "Support email", "Customer-facing support email.", ValueType.TEXT, Availability.AVAILABLE, validation = "Optional, valid email address.", owner = "Own Business Profile"),
            definition("own.profile.support_phone", "Support phone", "Customer-facing support phone.", ValueType.TEXT, Availability.AVAILABLE, validation = "Optional, 7–24 digits/phone punctuation.", owner = "Own Business Profile"),
            definition("own.profile.address", "Business address", "Own Business address for authorized business surfaces.", ValueType.TEXT, Availability.AVAILABLE, validation = "Optional, up to 500 characters.", owner = "Own Business Profile"),
            definition("own.profile.website", "Website URL", "HTTPS website URL, separate from Parent-owned brand channels.", ValueType.TEXT, Availability.AVAILABLE, validation = "Optional, valid HTTPS URL.", owner = "Own Business Profile")),
        category("own.catalogue", Scope.OWN, "Product & Catalogue",
            "Own Product Information Management, category attribute templates and product media controls.",
            "Own Catalogue", Availability.AVAILABLE, "own.products.catalogue",
            "Own PIM already provides versioned category attribute templates, required attribute validation, product media quarantine and scanner lifecycle. SKU generation/uniqueness and bulk edit guardrails remain policy-gated.",
            definition("own.catalogue.attributes", "Category attribute templates", "Category-scoped attribute definitions, required attributes and allowed values.", ValueType.TEXT, Availability.AVAILABLE, validation = "Category attribute templates are managed through Own PIM; template versioning and server-side validation remain enabled.", owner = "Own PIM"),
            definition("own.catalogue.media_validation", "Product media validation", "Quarantined product media, scanner state and approved media lifecycle.", ValueType.POLICY, Availability.AVAILABLE, validation = "Media upload is quarantined until scanner policy records an approved state; private storage access remains signed and scoped.", owner = "Own PIM"),
            definition("own.catalogue.sku", "SKU generation and uniqueness policy", "SKU generation and uniqueness rule.", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, validation = "Not editable until SKU generation and uniqueness policy is explicitly approved.", owner = "Own Catalogue"),
            definition("own.catalogue.bulk_edit", "Bulk edit guardrails", "Bulk attribute edit limits, approval thresholds and conflict policy.", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, validation = "Not editable until bulk edit conflict and approval policy is explicitly approved.", owner = "Own Catalogue")),
        category("own.inventory", Scope.OWN, "Inventory & Stock",
            "Warehouse, stock thresholds, valuation and adjustment policy।",
            "Own Inventory", Availability.NOT_IMPLEMENTED, null,
            "Stock adjustment and valuation policies require explicit business approval।",
            definition("own.inventory.warehouse", "Warehouse settings", "Warehouse and stock location configuration।", ValueType.TEXT, Availability.NOT_IMPLEMENTED, owner = "Own Inventory")),
        category("own.pricing", Scope.OWN, "Pricing & Discounts",
            "Own price, discount, tax, rounding and effective-date policy।",
            "Own Pricing", Availability.NEEDS_POLICY, null,
            "Tax, discount, margin and rounding rules cannot be inferred from existing data।",
            definition("own.pricing.discount", "Discount policy", "Approved discount limits and approval path।", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Own Pricing")),
        category("own.payments", Scope.OWN, "Payments & Finance",
            "Payment provider, finance report and settlement configuration।",
            "Own Finance", Availability.NEEDS_POLICY, null,
            "Provider credentials, fee rules and settlement recognition need approved provider/policy contracts।",
            definition("own.payments.providers", "Payment providers", "Private provider references and environment mode।", ValueType.SECRET_REFERENCE, Availability.NOT_IMPLEMENTED, Sensitivity.SECRET, owner = "Own Finance")),
        category("own.workflow", Scope.OWN, "Workflow & Staff",
            "Own order lifecycle, approvals, notification and staff scope।",
            "Own Operations", Availability.NEEDS_POLICY, null,
            "Order transition and approval policy must be explicitly approved before configuration।",
            definition("own.workflow.approval", "Approval rules", "High-impact change approval and segregation of duties।", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Own Operations")),

        category("supplier.profile", Scope.SUPPLIER, "Supplier Profile & Access",
            "Supplier identity, documents, verification and account access।",
            "Supplier Management", Availability.NOT_IMPLEMENTED, null,
            "Supplier profile management exists; Supplier Business settings scope is not implemented।",
            definition("supplier.profile.access", "Supplier access", "Supplier account and access policy।", ValueType.PERMISSION_MATRIX, Availability.NOT_IMPLEMENTED, Sensitivity.SENSITIVE, owner = "Supplier Management")),
        category("supplier.sources", Scope.SUPPLIER, "Product Sources, API & Sync",
            "Supplier source registry, API, mapping and synchronization configuration।",
            "Supplier Catalogue", Availability.NOT_IMPLEMENTED, null,
            "No supplier-owned integration registry/secret contract is exposed in this scope।",
            definition("supplier.sources.api", "Supplier API credentials", "Secret-manager references only।", ValueType.SECRET_REFERENCE, Availability.NOT_IMPLEMENTED, Sensitivity.SECRET, owner = "Supplier Catalogue")),
        category("supplier.pricing", Scope.SUPPLIER, "Supplier Pricing & Overrides",
            "Supplier base price, markup/percentage, override and effective-date rules।",
            "Supplier Pricing", Availability.NEEDS_POLICY, null,
            "Supplier markup, percentage and override formulas require approved commercial policy।",
            definition("supplier.pricing.rules", "Supplier pricing rules", "Versioned effective-dated price policy।", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Supplier Pricing")),
        category("supplier.routing", Scope.SUPPLIER, "Order Routing & Delivery",
            "Supplier order forwarding, courier, delivery charge and fulfilment routing।",
            "Supplier Fulfilment", Availability.NEEDS_POLICY, null,
            "Order routing and delivery charge allocation rules need approved operating policy।",
            definition("supplier.routing.delivery", "Delivery handling", "Provider and charge responsibility policy।", ValueType.POLICY, Availability.NEEDS_POLICY, owner = "Supplier Fulfilment")),
        category("supplier.finance", Scope.SUPPLIER, "Collection, Remittance & Settlement",
            "Supplier receivable/payable, collection, remittance and reconciliation settings।",
            "Supplier Finance", Availability.NEEDS_POLICY, null,
            "Settlement recognition, remittance timing and fee policy must be approved before configuration।",
            definition("supplier.finance.settlement", "Settlement rules", "Provider-specific settlement contract।", ValueType.POLICY, Availability.NEEDS_POLICY, Sensitivity.SENSITIVE, owner = "Supplier Finance")),

        category("reseller.profile", Scope.RESELLER, "Reseller Profiles & Onboarding",
            "Reseller profile, onboarding and verification workflow entry।",
            "Reseller Profiles", Availability.AVAILABLE, "reseller.profiles.list",
            "Existing profile workflow is available; profile policy settings remain feature-owned।",
            definition("reseller.profile.onboarding", "Onboarding workflow", "Existing profile and approval workflow।", ValueType.ACTION, Availability.AVAILABLE, owner = "Reseller Profiles")),
        category("reseller.feeds", Scope.RESELLER, "Approved Product Feeds",
            "Approved Own/Supplier source feed and reseller catalogue mapping।",
            "Reseller Catalogue", Availability.AVAILABLE, "reseller.catalogue.list",
            "Existing approved-feed catalogue page is available; source integration settings remain limited।",
            definition("reseller.feeds.catalogue", "Approved feed catalogue", "Read/manage current reseller catalogue mapping।", ValueType.READ_ONLY, Availability.AVAILABLE, owner = "Reseller Catalogue")),
        category("reseller.pricing", Scope.RESELLER, "Markup & Pricing Policy",
            "Existing reseller-specific pricing policy and override settings।",
            "Reseller Policy", Availability.AVAILABLE, "reseller.policy.settings",
            "Existing Reseller policy settings page is the owner; no Parent/Own/Supplier pricing policy is shared here।",
            definition("reseller.pricing.policy", "Reseller pricing policy", "Open existing versioned Reseller policy workflow।", ValueType.POLICY, Availability.AVAILABLE, Sensitivity.SENSITIVE, owner = "Reseller Policy")),
        category("reseller.orders", Scope.RESELLER, "Order Intake & Validation",
            "Reseller order intake and validation workflow entry।",
            "Reseller Orders", Availability.AVAILABLE, "reseller.orders.list",
            "Existing Reseller order workflow is available; lifecycle policy editor is not implemented।",
            definition("reseller.orders.intake", "Order intake", "Existing order intake and validation page।", ValueType.ACTION, Availability.AVAILABLE, owner = "Reseller Orders")),
        category("reseller.settlement", Scope.RESELLER, "Margin & Settlement",
            "Reseller settlement and payout evidence workflow entry।",
            "Reseller Settlement", Availability.AVAILABLE, "reseller.settlement.list",
            "Existing settlement page is operational; payout policy configuration remains separate and unavailable।",
            definition("reseller.settlement.payout", "Settlement records", "Open existing Reseller settlement workflow।", ValueType.ACTION, Availability.AVAILABLE, Sensitivity.SENSITIVE, owner = "Reseller Settlement")),
        category("reseller.notifications", Scope.RESELLER, "Notifications & Roles",
            "Reseller notification templates, channel and role scope।",
            "Reseller Operations", Availability.NOT_IMPLEMENTED, null,
            "Notification provider and role policy contracts are not registered in Reseller scope।",
            definition("reseller.notifications.templates", "Notification templates", "Approved channel and consent policy required।", ValueType.POLICY, Availability.NEEDS_POLICY, owner = "Reseller Operations"))
    )

    fun forScope(scope: Scope): List<Category> =
        if (scope == Scope.OWN) {
            com.mmbazaar.admin.feature.ownbusiness.settings.OwnSettingsCategoryContributor.categories
        } else {
            categories.filter { it.scope == scope }
        }

    fun find(categoryId: String, scope: Scope): Category? =
        forScope(scope).firstOrNull { it.categoryId == categoryId }
}
