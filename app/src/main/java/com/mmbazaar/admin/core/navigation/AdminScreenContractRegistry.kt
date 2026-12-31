package com.mmbazaar.admin.core.navigation

/**
 * Declarative full-page screen contracts for destinations already present in the app.
 *
 * This is intentionally separate from route metadata: routes describe where navigation
 * points; screen contracts describe the responsibilities and obligations of each page.
 * Unknown data fields/actions are marked as feature-owned rather than fabricated here.
 */
internal object AdminScreenContractRegistry {
    enum class HeaderMode { BUSINESS_SHELL_HEADER, FEATURE_PAGE_HEADER }
    enum class DataContractStatus { EXISTING_FEATURE_CONTRACT, DISCOVER_FROM_DESTINATION }
    enum class ActionContractStatus { ROUTE_ENTRY_ONLY, FEATURE_OWNED_ACTIONS }

    data class ScreenContract(
        val routeId: String,
        val screenId: String,
        val featureId: String,
        val owner: AdminRouteRegistry.AppOwner,
        val purpose: String,
        val primaryTask: String,
        val entryPoints: Set<String>,
        val exitBehavior: String,
        val headerMode: HeaderMode,
        val componentResponsibilities: List<String>,
        val dataContractStatus: DataContractStatus,
        val dataOwner: String,
        val requiredUiStates: Set<String>,
        val actionContractStatus: ActionContractStatus,
        val entryAnalyticsEvent: String,
        val entryAuditEvent: String,
        val accessibilityRequirements: Set<String> = COMMON_ACCESSIBILITY,
        val responsiveRequirements: Set<String> = COMMON_RESPONSIVE
    )

    private val commonStates = setOf(
        "initial", "loading", "content", "empty", "error", "offline",
        "stale", "partial", "permission_denied", "submitting", "success", "conflict"
    )

    private val COMMON_ACCESSIBILITY = setOf(
        "48dp_minimum_interactive_target",
        "content_description_for_non_text_controls",
        "logical_focus_order",
        "talkback_state_and_error_announcement",
        "text_scaling_without_clipping",
        "bangla_and_english_glyph_shaping"
    )

    private val COMMON_RESPONSIVE = setOf(
        "compact_below_600dp",
        "medium_600dp_to_839dp",
        "expanded_840dp_and_above",
        "no_horizontal_overflow",
        "adaptive_content_width"
    )

    val contracts: List<ScreenContract> = listOf(
        contract("parent.dashboard.home", "parent.dashboard.home", "parent.dashboard",
            AdminRouteRegistry.AppOwner.PARENT, "Parent Admin-এর business application launcher",
            "অনুমোদিত Own, Supplier ও Reseller Business Application-এ প্রবেশ",
            setOf("authenticated_session"), "Session বজায় রেখে app নির্বাচন; sign out পৃথক action",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("business_app_entries", "parent_admin_menu"),
            "BusinessSectorActivity", "parent.dashboard.open", "parent.dashboard.access"),
        contract("parent.people.permissions", "parent.people.permissions", "parent.people",
            AdminRouteRegistry.AppOwner.PARENT, "Staff ও administrator access management",
            "বিদ্যমান People Management workflow দিয়ে account ও permission পরিচালনা",
            setOf("parent_admin_menu"), "Parent launcher-এ ফিরে যাওয়া",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("people_list", "account_detail", "permission_actions"),
            "PeopleManagementActivity", "parent.people_permissions.open", "parent.people_permissions.access"),
        contract("parent.activity.alerts", "parent.activity.alerts", "parent.activity",
            AdminRouteRegistry.AppOwner.PARENT, "Parent-level activity history ও alerts",
            "অনুমোদিত activity record ও alert review",
            setOf("parent_admin_menu"), "Parent launcher-এ ফিরে যাওয়া",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("activity_filters", "activity_feed", "alert_review"),
            "AdminActivityActivity", "parent.activity_alerts.open", "parent.activity_alerts.access"),
        contract("parent.global.overview", "parent.global.overview", "parent.global_overview",
            AdminRouteRegistry.AppOwner.PARENT, "Governed global operational overview",
            "বিদ্যমান read-oriented overview screen থেকে business-level summary দেখা",
            setOf("parent_admin_menu"), "Parent launcher-এ ফিরে যাওয়া",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("global_summary", "source_labelled_business_sections"),
            "GlobalOverviewActivity", "parent.global_overview.open", "parent.global_overview.access"),
        contract("parent.profile", "parent.profile", "parent.profile",
            AdminRouteRegistry.AppOwner.PARENT, "বর্তমান authenticated account profile summary",
            "Signed-in account type দেখা এবং session action-এ যাওয়া",
            setOf("parent_admin_menu"), "Parent launcher-এ ফিরে যাওয়া",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("account_identity", "account_type", "session_actions"),
            "BusinessSectorActivity", "parent.profile.open", "parent.profile.access"),
        contract("parent.session.sign_out", "parent.session.sign_out", "parent.session",
            AdminRouteRegistry.AppOwner.PARENT, "Authenticated Parent Admin session termination",
            "Session coordinator দিয়ে বর্তমান session sign out",
            setOf("parent_admin_menu", "profile_dialog"), "Sign out শেষে authentication entry screen",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("sign_out_confirmation", "session_result"),
            "AdminSessionCoordinator", "parent.auth.sign_out", "parent.session.sign_out"),
        contract("own.dashboard.home", "own.dashboard.home", "own.dashboard",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব ব্যবসার কার্যক্রমের সারসংক্ষেপ",
            "Own Business-এর পণ্য, স্টক, অর্ডার ও আর্থিক মডিউলে প্রবেশ",
            setOf("parent_launcher"), "Own drawer অথবা Parent App Switcher-এ ফিরে যাওয়া",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("business_identity", "dashboard_summary", "module_entry_points"),
            "OwnBusinessWorkspaceActivity", "own.dashboard.open", "own.dashboard.access"),
        contract("supplier.dashboard.home", "supplier.dashboard.home", "supplier.dashboard",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier Business-এর কার্যক্রমের সারসংক্ষেপ",
            "Supplier profiles, catalogue, orders ও finance module-এ প্রবেশ",
            setOf("parent_launcher"), "Supplier drawer অথবা Parent App Switcher-এ ফিরে যাওয়া",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("business_identity", "supplier_summary", "module_entry_points"),
            "SupplierBusinessWorkspaceActivity", "supplier.dashboard.open", "supplier.dashboard.access"),
        contract("reseller.dashboard.home", "reseller.dashboard.home", "reseller.dashboard",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller Business-এর কার্যক্রমের সারসংক্ষেপ",
            "Reseller catalogue, profiles, orders ও settlement-এ প্রবেশ",
            setOf("parent_launcher"), "Reseller drawer অথবা Parent App Switcher-এ ফিরে যাওয়া",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("business_identity", "reseller_summary", "module_entry_points"),
            "ResellerBusinessActivity", "reseller.dashboard.open", "reseller.dashboard.access"),

        contract("own.products.list", "own.products.list", "own.products",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব পণ্যের তালিকা ও ব্যবস্থাপনা",
            "Own Business-এর পণ্য দেখা ও অনুমোদিত পণ্য কার্যক্রম পরিচালনা",
            setOf("own_drawer"), "Own dashboard বা পূর্ববর্তী Own screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("product_filters", "product_list", "product_actions"),
            "OwnBusinessWorkspaceActivity", "own.products.open", "own.products.access"),
        contract("own.inventory.overview", "own.inventory.overview", "own.inventory",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব inventory ও stock অবস্থার ব্যবস্থাপনা",
            "নিজস্ব পণ্যের stock অবস্থা দেখা ও বিদ্যমান inventory workflow ব্যবহার",
            setOf("own_drawer"), "Own dashboard বা পূর্ববর্তী Own screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("inventory_summary", "stock_list", "stock_actions"),
            "OwnBusinessWorkspaceActivity", "own.inventory.open", "own.inventory.access"),
        contract("own.purchases.list", "own.purchases.list", "own.purchases",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব ব্যবসার purchase record ব্যবস্থাপনা",
            "Purchase record দেখা ও বিদ্যমান purchase workflow ব্যবহার",
            setOf("own_drawer"), "Own dashboard বা পূর্ববর্তী Own screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("purchase_filters", "purchase_records", "purchase_actions"),
            "OwnBusinessWorkspaceActivity", "own.purchases.open", "own.purchases.access"),
        contract("own.orders.list", "own.orders.list", "own.orders",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব ব্যবসার customer order ব্যবস্থাপনা",
            "Own Business-এর order queue দেখা ও বিদ্যমান order workflow ব্যবহার",
            setOf("own_drawer"), "Own dashboard বা পূর্ববর্তী Own screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("order_filters", "order_list", "order_actions"),
            "OwnBusinessWorkspaceActivity", "own.orders.open", "own.orders.access"),
        contract("own.customers.list", "own.customers.list", "own.customers",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব ব্যবসার customer record ব্যবস্থাপনা",
            "Own Business customer record খোঁজা ও দেখা",
            setOf("own_drawer"), "Own dashboard বা পূর্ববর্তী Own screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("customer_search", "customer_list", "customer_detail_entry"),
            "OwnBusinessWorkspaceActivity", "own.customers.open", "own.customers.access"),
        contract("own.finance.overview", "own.finance.overview", "own.finance",
            AdminRouteRegistry.AppOwner.OWN, "নিজস্ব ব্যবসার finance ও ledger workspace",
            "Own Business-এর অনুমোদিত financial record ও ledger দেখা",
            setOf("own_drawer"), "Own dashboard বা পূর্ববর্তী Own screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("financial_summary", "ledger_views", "finance_actions"),
            "OwnBusinessWorkspaceActivity", "own.finance.open", "own.finance.access"),

        contract("supplier.profiles.list", "supplier.profiles.list", "supplier.profiles",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier profile management",
            "Supplier profile দেখা ও বিদ্যমান profile workflow পরিচালনা",
            setOf("supplier_drawer"), "Supplier dashboard বা পূর্ববর্তী Supplier screen-এ ফেরা",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("supplier_search", "supplier_profile_list", "profile_actions"),
            "SupplierManagementActivity", "supplier.profiles.open", "supplier.profiles.access"),
        contract("supplier.onboarding.review", "supplier.onboarding.review", "supplier.onboarding",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier onboarding and verification",
            "Legal profile, private KYC evidence, service coverage, agreement and supplier lifecycle review",
            setOf("supplier_drawer"), "Supplier management list বা পূর্ববর্তী Supplier screen-এ ফেরা",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("legal_business_profile", "private_kyc_documents", "service_area_coverage", "agreement_versions", "lifecycle_review"),
            "SupplierOnboardingActivity", "supplier.onboarding.review.open", "supplier.onboarding.review.access"),
        contract("supplier.catalogue.list", "supplier.catalogue.list", "supplier.catalogue",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier-provided product catalogue",
            "Supplier catalogue দেখা ও বিদ্যমান catalogue workflow পরিচালনা",
            setOf("supplier_drawer"), "Supplier dashboard বা পূর্ববর্তী Supplier screen-এ ফেরা",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("catalogue_filters", "supplier_product_list", "catalogue_actions"),
            "SupplierCatalogActivity", "supplier.catalogue.open", "supplier.catalogue.access"),
        contract("supplier.orders.queue", "supplier.orders.queue", "supplier.orders",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier-originated order queue",
            "Supplier order record ও fulfilment status পরিচালনা",
            setOf("supplier_drawer"), "Supplier dashboard বা পূর্ববর্তী Supplier screen-এ ফেরা",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("order_queue_filters", "supplier_order_list", "order_actions"),
            "SupplierOrdersActivity", "supplier.orders.open", "supplier.orders.access"),
        contract("supplier.finance.overview", "supplier.finance.overview", "supplier.finance",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier business financial records",
            "Supplier receivable, payable ও settlement record দেখা",
            setOf("supplier_drawer"), "Supplier dashboard বা পূর্ববর্তী Supplier screen-এ ফেরা",
            HeaderMode.FEATURE_PAGE_HEADER, listOf("supplier_finance_summary", "ledger_records", "settlement_actions"),
            "SupplierFinanceActivity", "supplier.finance.open", "supplier.finance.access"),

        contract("reseller.catalogue.list", "reseller.catalogue.list", "reseller.catalogue",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller-এর নিজস্ব catalogue record",
            "Approved source feed থেকে Reseller-owned catalogue record পরিচালনা",
            setOf("reseller_drawer"), "Reseller dashboard বা পূর্ববর্তী Reseller screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("source_selector", "reseller_product_list", "publication_actions"),
            "ResellerBusinessActivity#catalogue", "reseller.catalogue.open", "reseller.catalogue.access"),
        contract("reseller.eligibility.list", "reseller.eligibility.list", "reseller.eligibility",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller product eligibility configuration",
            "Reseller-এর জন্য product eligibility ও বিদ্যমান override পরিচালনা",
            setOf("reseller_drawer"), "Reseller dashboard বা পূর্ববর্তী Reseller screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("reseller_selector", "eligible_product_list", "eligibility_actions"),
            "ResellerBusinessActivity#eligibility", "reseller.product_eligibility.open", "reseller.eligibility.access"),
        contract("reseller.profiles.list", "reseller.profiles.list", "reseller.profiles",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller account profile management",
            "Reseller profile, approval state ও profile history পরিচালনা",
            setOf("reseller_drawer"), "Reseller dashboard বা পূর্ববর্তী Reseller screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("profile_search", "profile_form", "approval_history"),
            "ResellerBusinessActivity#profiles", "reseller.profiles.open", "reseller.profiles.access"),
        contract("reseller.policy.settings", "reseller.policy.settings", "reseller.policy",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller business policy configuration",
            "বিদ্যমান Reseller policy settings দেখা ও পরিবর্তন",
            setOf("reseller_drawer"), "Reseller dashboard বা পূর্ববর্তী Reseller screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("policy_groups", "policy_fields", "policy_save_actions"),
            "ResellerBusinessActivity#policies", "reseller.policy_settings.open", "reseller.policy.access"),
        contract("reseller.orders.list", "reseller.orders.list", "reseller.orders",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller order ও collection review workspace",
            "Reseller order, collection evidence ও review workflow পরিচালনা",
            setOf("reseller_drawer"), "Reseller dashboard বা পূর্ববর্তী Reseller screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("order_filters", "reseller_order_list", "collection_review"),
            "ResellerBusinessActivity#orders", "reseller.orders.open", "reseller.orders.access"),
        contract("reseller.settlement.list", "reseller.settlement.list", "reseller.settlement",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller payable ও settlement evidence workspace",
            "Reseller settlement, dispute ও payout evidence workflow পরিচালনা",
            setOf("reseller_drawer"), "Reseller dashboard বা পূর্ববর্তী Reseller screen-এ ফেরা",
            HeaderMode.BUSINESS_SHELL_HEADER, listOf("payable_records", "settlement_evidence", "dispute_actions"),
            "ResellerBusinessActivity#settlement", "reseller.settlement.open", "reseller.settlement.access"),

        settingsContract("parent.settings.root", "parent.settings.root", "parent.settings",
            AdminRouteRegistry.AppOwner.PARENT, "Parent Admin Settings & Control Center", "parent_launcher"),
        settingsContract("own.settings.root", "own.settings.root", "own.settings",
            AdminRouteRegistry.AppOwner.OWN, "Own Business Settings", "own_business_drawer"),
        settingsContract("supplier.settings.root", "supplier.settings.root", "supplier.settings",
            AdminRouteRegistry.AppOwner.SUPPLIER, "Supplier Business Settings", "supplier_business_drawer"),
        settingsContract("reseller.settings.root", "reseller.settings.root", "reseller.settings",
            AdminRouteRegistry.AppOwner.RESELLER, "Reseller Business Settings", "reseller_business_drawer")
    )


    private fun settingsContract(
        routeId: String,
        screenId: String,
        featureId: String,
        owner: AdminRouteRegistry.AppOwner,
        title: String,
        entryPoint: String
    ) = ScreenContract(
        routeId = routeId,
        screenId = screenId,
        featureId = featureId,
        owner = owner,
        purpose = title,
        primaryTask = "Scope-isolated settings category search and typed capability status review",
        entryPoints = setOf(entryPoint),
        exitBehavior = "Return to the originating business application or Parent launcher",
        headerMode = HeaderMode.FEATURE_PAGE_HEADER,
        componentResponsibilities = listOf(
            "scope_identity", "category_search", "category_cards",
            "typed_setting_contract_detail", "availability_and_policy_state"
        ),
        dataContractStatus = DataContractStatus.DISCOVER_FROM_DESTINATION,
        dataOwner = "SettingsCategoryRegistry and feature-owned setting contracts",
        requiredUiStates = commonStates + setOf("read_only", "not_implemented", "needs_policy", "unavailable"),
        actionContractStatus = ActionContractStatus.ROUTE_ENTRY_ONLY,
        entryAnalyticsEvent = "${owner.key}.settings.open",
        entryAuditEvent = "${owner.key}.settings.access"
    )

    private fun contract(
        routeId: String,
        screenId: String,
        featureId: String,
        owner: AdminRouteRegistry.AppOwner,
        purpose: String,
        primaryTask: String,
        entryPoints: Set<String>,
        exitBehavior: String,
        headerMode: HeaderMode,
        componentResponsibilities: List<String>,
        dataOwner: String,
        analyticsEvent: String,
        auditEvent: String
    ) = ScreenContract(
        routeId = routeId,
        screenId = screenId,
        featureId = featureId,
        owner = owner,
        purpose = purpose,
        primaryTask = primaryTask,
        entryPoints = entryPoints,
        exitBehavior = exitBehavior,
        headerMode = headerMode,
        componentResponsibilities = componentResponsibilities,
        dataContractStatus = DataContractStatus.EXISTING_FEATURE_CONTRACT,
        dataOwner = dataOwner,
        requiredUiStates = commonStates,
        actionContractStatus = ActionContractStatus.FEATURE_OWNED_ACTIONS,
        entryAnalyticsEvent = analyticsEvent,
        entryAuditEvent = auditEvent
    )

    fun find(routeId: String): ScreenContract? =
        contracts.firstOrNull { it.routeId == routeId }

    fun forOwner(owner: AdminRouteRegistry.AppOwner): List<ScreenContract> =
        contracts.filter { it.owner == owner }
}
