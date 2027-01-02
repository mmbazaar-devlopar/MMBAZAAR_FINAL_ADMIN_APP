package com.mmbazaar.admin.feature.ownbusiness.settings

import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.settings.SettingsCategoryRegistry

/**
 * Own Business owns its settings-category contracts and registers them with the
 * shared Settings Control Center. Availability describes configuration capability,
 * not merely whether an operational screen exists.
 */
internal object OwnSettingsCategoryContributor {
    private val scope = SettingsCategoryRegistry.Scope.OWN

    private fun definition(
        id: String,
        name: String,
        description: String,
        type: SettingsCategoryRegistry.ValueType,
        availability: SettingsCategoryRegistry.Availability,
        owner: String,
        sensitivity: SettingsCategoryRegistry.Sensitivity = SettingsCategoryRegistry.Sensitivity.INTERNAL,
        validation: String = "Feature-owned validation contract is not registered yet."
    ) = SettingsCategoryRegistry.SettingDefinition(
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
        title: String,
        description: String,
        owner: String,
        availability: SettingsCategoryRegistry.Availability,
        statusReason: String,
        route: String? = null,
        vararg definitions: SettingsCategoryRegistry.SettingDefinition
    ) = SettingsCategoryRegistry.Category(
        categoryId = id,
        scope = scope,
        title = title,
        description = description,
        owningFeature = owner,
        availability = availability,
        linkedRouteId = route,
        definitions = definitions.toList(),
        statusReason = statusReason
    )

    val categories = listOf(
        category(
            "own.locale", "Own Business App Preferences",
            "Own Business language, display timezone and appearance preferences.",
            "Own App Preferences", SettingsCategoryRegistry.Availability.AVAILABLE,
            "Own preference records are isolated from Parent, Supplier and Reseller scopes.",
            definitions = *arrayOf(
                definition("own.locale.language", "Language", "Own Business interface language.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own App Preferences", validation = "Allowed values: bn, en."),
                definition("own.locale.timezone", "Display timezone", "Own Business date/time display timezone.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own App Preferences", validation = "Allowed values: Asia/Dhaka, UTC."),
                definition("own.locale.theme", "Appearance", "Own Business display theme.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own App Preferences", validation = "Allowed values: system, light, dark.")
            )
        ),
        category(
            "own.profile", "Business Profile",
            "Own Business legal identity, public display name and support contacts.",
            "Own Business Profile", SettingsCategoryRegistry.Availability.AVAILABLE,
            "Dedicated Own-only profile storage, optimistic versioning and immutable history are available.",
            definitions = *arrayOf(
                definition("own.profile.identity", "Display name", "Public-facing Own Business display name.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Business Profile", validation = "Required, 2–120 characters."),
                definition("own.profile.legal_name", "Legal business name", "Registered legal name.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Business Profile", validation = "Optional, up to 160 characters."),
                definition("own.profile.support_email", "Support email", "Customer-facing support email.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Business Profile", validation = "Optional, valid email address."),
                definition("own.profile.support_phone", "Support phone", "Customer-facing support phone.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Business Profile", validation = "Optional, valid phone number."),
                definition("own.profile.address", "Business address", "Own Business address.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Business Profile", validation = "Optional, up to 500 characters."),
                definition("own.profile.website", "Website URL", "Own Business website.", SettingsCategoryRegistry.ValueType.TEXT, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Business Profile", validation = "Optional, valid HTTPS URL.")
            )
        ),
        category(
            "own.catalogue", "Product & Catalogue",
            "Own PIM, category attribute templates, SKU policy and product media controls.",
            "Own Catalogue", SettingsCategoryRegistry.Availability.AVAILABLE,
            "PIM category templates, required attributes and quarantined media lifecycle are feature-owned and available; SKU and bulk-edit policies remain gated.",
            route = "own.products.pim",
            definitions = *arrayOf(
                definition("own.catalogue.attributes", "Category attribute templates", "Category-scoped attribute definitions and required attributes.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.AVAILABLE, "Own PIM"),
                definition("own.catalogue.media_validation", "Product media validation", "Quarantined media and scanner lifecycle.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.AVAILABLE, "Own PIM", validation = "Media must pass the configured scanner state before approved access."),
                definition("own.catalogue.sku", "SKU generation and uniqueness", "SKU generation and uniqueness policy.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Catalogue", SettingsCategoryRegistry.Sensitivity.SENSITIVE, "Needs explicit SKU format, collision and migration policy."),
                definition("own.catalogue.bulk_edit", "Bulk edit guardrails", "Bulk attribute edit limits and conflict policy.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Catalogue", SettingsCategoryRegistry.Sensitivity.SENSITIVE, "Needs explicit row limit, conflict and approval policy.")
            )
        ),
        category(
            "own.inventory", "Inventory & Stock",
            "Warehouse directory, stock locations, bin stock, stocktake and valuation policy.",
            "Own Inventory", SettingsCategoryRegistry.Availability.AVAILABLE,
            "Warehouse, location, bin-stock and stocktake workflows exist. Valuation method and monetary adjustment policy remain Finance-governed.",
            route = "own.inventory.warehouses",
            definitions = *arrayOf(
                definition("own.inventory.warehouse", "Warehouse directory", "Own warehouse and destination configuration.", SettingsCategoryRegistry.ValueType.ACTION, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Inventory"),
                definition("own.inventory.locations", "Warehouse locations and bins", "Location and bin lifecycle.", SettingsCategoryRegistry.ValueType.ACTION, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Inventory"),
                definition("own.inventory.stocktake", "Physical stocktake", "Count sheets, blind counts, variance review and posting.", SettingsCategoryRegistry.ValueType.ACTION, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Inventory"),
                definition("own.inventory.valuation", "Inventory valuation method", "Approved costing and valuation policy.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Finance", SettingsCategoryRegistry.Sensitivity.SENSITIVE, "Blocked until Finance approves the valuation method and effective date.")
            )
        ),
        category(
            "own.pricing", "Pricing & Discounts",
            "Own price, discount, tax, margin, rounding and effective-date policy.",
            "Own Pricing", SettingsCategoryRegistry.Availability.NEEDS_POLICY,
            "Tax, discount, margin, rounding and override rules must be approved before editable controls are exposed.",
            definitions = *arrayOf(
                definition("own.pricing.discount", "Discount policy", "Discount limits and approval path.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Pricing", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.pricing.tax", "Tax and rounding", "Tax and monetary rounding rules.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Finance", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.orders", "Orders",
            "Order lifecycle, cancellation, returns, refunds and exception approval policy.",
            "Own Orders", SettingsCategoryRegistry.Availability.NEEDS_POLICY,
            "Operational order screens exist; editable transition, cancellation and exception approval policy needs an explicit approved contract.",
            definitions = *arrayOf(
                definition("own.orders.lifecycle", "Order lifecycle policy", "Allowed transitions and actor/role gates.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Orders", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.orders.cancellation", "Cancellation and refund thresholds", "Cancellation windows and refund approval thresholds.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Orders", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.fulfilment", "Fulfilment & Delivery",
            "Courier directory, coverage, manifests, delivery charges and courier-claim policy.",
            "Own Delivery", SettingsCategoryRegistry.Availability.AVAILABLE,
            "Courier registry and manifest workflows exist. Charge allocation and claim recovery rules remain policy-gated.",
            route = "own.delivery.couriers",
            definitions = *arrayOf(
                definition("own.fulfilment.couriers", "Courier directory", "Courier provider registry and operational status.", SettingsCategoryRegistry.ValueType.ACTION, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Delivery"),
                definition("own.fulfilment.manifests", "Courier manifests", "Manifest and handover workflow.", SettingsCategoryRegistry.ValueType.ACTION, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Delivery"),
                definition("own.fulfilment.charges", "Delivery charge policy", "Delivery charge and responsibility rules.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Delivery", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.customers", "Customers",
            "Customer identity, consent, retention, merge and service policy.",
            "Own Customers", SettingsCategoryRegistry.Availability.NEEDS_POLICY,
            "Customer and CRM operations exist; consent purpose, retention and identity-merge governance need explicit policy.",
            definitions = *arrayOf(
                definition("own.customers.consent", "Consent policy", "Purpose and channel-specific consent requirements.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Customers", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.customers.retention", "Customer data retention", "Retention and deletion policy.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Customers", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.customers.merge", "Identity merge policy", "Duplicate identity review and merge approvals.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Customers", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.payments", "Payments & Provider Integration",
            "Payment provider references, credentials, fee policy and settlement controls.",
            "Own Payments", SettingsCategoryRegistry.Availability.NEEDS_POLICY,
            "Settlement account mapping is configured under Finance; provider credentials, gateway contracts and fee policy are not approved or registered.",
            definitions = *arrayOf(
                definition("own.payments.providers", "Payment providers", "Private provider and environment references.", SettingsCategoryRegistry.ValueType.SECRET_REFERENCE, SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED, "Own Payments", SettingsCategoryRegistry.Sensitivity.SECRET),
                definition("own.payments.fees", "Provider fee policy", "Provider fee and remittance variance rules.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Finance", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.finance", "Finance & Accounting",
            "Chart of Accounts, settlement mapping, journal review, ledger and period close.",
            "Own Finance", SettingsCategoryRegistry.Availability.AVAILABLE,
            "Chart of Accounts, versioned Finance-approved settlement mapping, journal workflow and period governance are available.",
            route = "own.finance.overview",
            definitions = *arrayOf(
                definition("own.finance.chart_of_accounts", "Chart of Accounts", "Own account registry and account lifecycle.", SettingsCategoryRegistry.ValueType.ACTION, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Finance"),
                definition("own.finance.settlement_mapping", "Settlement account mapping", "Versioned provider-specific settlement asset, clearing, fee and variance accounts.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Finance", validation = "Draft, maker-checker approval, effective dates and append-only events."),
                definition("own.finance.periods", "Accounting period governance", "Period close, reopen request and review controls.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.AVAILABLE, "Own Finance")
            )
        ),
        category(
            "own.reports", "Reports & Dashboard",
            "Operational and financial report definitions, exports and scheduling policy.",
            "Own Reports", SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED,
            "Operational and financial reports exist, but report configuration, scheduled delivery and export governance are not registered as settings contracts.",
            definitions = *arrayOf(
                definition("own.reports.exports", "Report export policy", "Export scope, format and approval policy.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Reports", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.reports.schedules", "Scheduled reports", "Recipient, schedule and delivery policy.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED, "Own Reports", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.notifications", "Notifications & Templates",
            "Customer/staff templates, channel provider, consent and delivery policy.",
            "Own Notifications", SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED,
            "Provider credentials, template registry, consent and delivery callback contracts are not registered as Own settings.",
            definitions = *arrayOf(
                definition("own.notifications.templates", "Notification templates", "Approved template and version registry.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED, "Own Notifications"),
                definition("own.notifications.channels", "Notification channels", "Provider/secret references and consent gates.", SettingsCategoryRegistry.ValueType.SECRET_REFERENCE, SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED, "Own Notifications", SettingsCategoryRegistry.Sensitivity.SECRET)
            )
        ),
        category(
            "own.workflow", "Workflow & Automation",
            "Approval routing, exception handling, notification and automation policy.",
            "Own Operations", SettingsCategoryRegistry.Availability.NEEDS_POLICY,
            "Order transition and approval rules must be approved before configurable automation is exposed.",
            definitions = *arrayOf(
                definition("own.workflow.approval", "Approval rules", "High-impact change approval and segregation of duties.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Operations", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.workflow.automation", "Automation rules", "Event-driven action allowlist and failure handling.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Operations", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        ),
        category(
            "own.staff", "Staff, Roles & Approvals",
            "Own staff accounts, roles, permission matrix and approval delegation.",
            "Own Access Control", SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED,
            "Parent-level role administration exists, but Own-scoped staff and permission administration has no feature-owned contract or route.",
            definitions = *arrayOf(
                definition("own.staff.roles", "Own staff roles", "Own-scoped staff roles and permission matrix.", SettingsCategoryRegistry.ValueType.PERMISSION_MATRIX, SettingsCategoryRegistry.Availability.NOT_IMPLEMENTED, "Own Access Control", SettingsCategoryRegistry.Sensitivity.SENSITIVE),
                definition("own.staff.delegation", "Approval delegation", "Delegated approval scope and expiry.", SettingsCategoryRegistry.ValueType.POLICY, SettingsCategoryRegistry.Availability.NEEDS_POLICY, "Own Access Control", SettingsCategoryRegistry.Sensitivity.SENSITIVE)
            )
        )
    )
}
