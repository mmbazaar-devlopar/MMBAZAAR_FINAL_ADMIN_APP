package com.mmbazaar.admin.core.navigation

import com.mmbazaar.admin.core.security.AdminAction

/**
 * Stable navigation metadata shared by the shell layer.
 *
 * This registry describes routes only. It does not grant access, execute navigation,
 * own feature state, or replace server-side authorization.
 */
internal object AdminRouteRegistry {
    const val ROUTE_VERSION = 1

    enum class AppOwner(val key: String) {
        PARENT("parent"),
        OWN("own"),
        SUPPLIER("supplier"),
        RESELLER("reseller")
    }

    enum class DestinationType {
        FULL_PAGE_ACTIVITY,
        FULL_PAGE_IN_ACTIVITY,
        RECORD_DETAIL,
        APPROVED_EXTERNAL_HANDOFF
    }

    enum class PermissionMatch { ALL, ANY }

    enum class DeepLinkPolicy { INTERNAL_ONLY, AUTHORIZED_INTERNAL, DISABLED }

    enum class Availability { AVAILABLE, POLICY_BLOCKED, NOT_IMPLEMENTED }

    data class Route(
        val routeId: String,
        val routeVersion: Int = ROUTE_VERSION,
        val parentGroupId: String?,
        val owner: AppOwner,
        val featureId: String,
        val screenId: String,
        val titleResourceKey: String,
        val iconToken: String,
        val order: Int,
        val requiredPermissions: Set<AdminAction>,
        val permissionMatch: PermissionMatch = PermissionMatch.ALL,
        val destinationType: DestinationType,
        val destination: String,
        val deepLinkPolicy: DeepLinkPolicy,
        val analyticsEvent: String,
        val auditEvent: String,
        val availability: Availability = Availability.AVAILABLE,
        val disabledReason: String? = null
    )

    private fun route(
        id: String,
        group: String?,
        owner: AppOwner,
        feature: String,
        screen: String,
        title: String,
        icon: String,
        order: Int,
        permissions: Set<AdminAction>,
        destinationType: DestinationType,
        destination: String,
        analytics: String,
        audit: String,
        permissionMatch: PermissionMatch = PermissionMatch.ALL,
        availability: Availability = Availability.AVAILABLE,
        disabledReason: String? = null
    ) = Route(
        routeId = id,
        parentGroupId = group,
        owner = owner,
        featureId = feature,
        screenId = screen,
        titleResourceKey = title,
        iconToken = icon,
        order = order,
        requiredPermissions = permissions,
        permissionMatch = permissionMatch,
        destinationType = destinationType,
        destination = destination,
        deepLinkPolicy = if (availability == Availability.AVAILABLE)
            DeepLinkPolicy.AUTHORIZED_INTERNAL else DeepLinkPolicy.DISABLED,
        analyticsEvent = analytics,
        auditEvent = audit,
        availability = availability,
        disabledReason = disabledReason
    )

    val routes: List<Route> = listOf(
        route("parent.app.own.dashboard", "parent.business_apps", AppOwner.OWN,
            "own.dashboard", "own.dashboard.home", "route.own.dashboard", "business.own", 10,
            setOf(AdminAction.MANAGE_PRODUCTS, AdminAction.MANAGE_ORDERS),
            DestinationType.FULL_PAGE_ACTIVITY, "com.mmbazaar.admin.OwnBusinessWorkspaceActivity",
            "own.dashboard.open", "own.dashboard.access", PermissionMatch.ALL),
        route("parent.app.supplier.dashboard", "parent.business_apps", AppOwner.SUPPLIER,
            "supplier.dashboard", "supplier.dashboard.home", "route.supplier.dashboard", "business.supplier", 20,
            setOf(AdminAction.MANAGE_PRODUCTS, AdminAction.MANAGE_ORDERS),
            DestinationType.FULL_PAGE_ACTIVITY, "com.mmbazaar.admin.SupplierBusinessWorkspaceActivity",
            "supplier.dashboard.open", "supplier.dashboard.access", PermissionMatch.ANY),
        route("parent.app.reseller.dashboard", "parent.business_apps", AppOwner.RESELLER,
            "reseller.dashboard", "reseller.dashboard.home", "route.reseller.dashboard", "business.reseller", 30,
            setOf(AdminAction.ACCESS_RESELLER),
            DestinationType.FULL_PAGE_ACTIVITY, "com.mmbazaar.admin.ResellerBusinessActivity",
            "reseller.dashboard.open", "reseller.dashboard.access",
            availability = Availability.POLICY_BLOCKED,
            disabledReason = "Server-authoritative Reseller app-entry entitlement is not yet defined."),

        route("own.products.list", "own.operations", AppOwner.OWN,
            "own.products", "own.products.list", "route.own.products", "catalogue", 10,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#products", "own.products.open", "own.products.access"),
        route("own.inventory.overview", "own.operations", AppOwner.OWN,
            "own.inventory", "own.inventory.overview", "route.own.inventory", "inventory", 20,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#inventory", "own.inventory.open", "own.inventory.access"),
        route("own.purchases.list", "own.operations", AppOwner.OWN,
            "own.purchases", "own.purchases.list", "route.own.purchases", "purchases", 30,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#purchases", "own.purchases.open", "own.purchases.access"),
        route("own.orders.list", "own.operations", AppOwner.OWN,
            "own.orders", "own.orders.list", "route.own.orders", "orders", 40,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#orders", "own.orders.open", "own.orders.access"),
        route("own.customers.list", "own.operations", AppOwner.OWN,
            "own.customers", "own.customers.list", "route.own.customers", "customers", 50,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#customers", "own.customers.open", "own.customers.access"),
        route("own.finance.overview", "own.finance", AppOwner.OWN,
            "own.finance", "own.finance.overview", "route.own.finance", "finance", 60,
            setOf(AdminAction.MANAGE_FINANCE), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#finance", "own.finance.open", "own.finance.access"),

        route("supplier.profiles.list", "supplier.operations", AppOwner.SUPPLIER,
            "supplier.profiles", "supplier.profiles.list", "route.supplier.profiles", "suppliers", 10,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierManagementActivity", "supplier.profiles.open", "supplier.profiles.access"),
        route("supplier.catalogue.list", "supplier.operations", AppOwner.SUPPLIER,
            "supplier.catalogue", "supplier.catalogue.list", "route.supplier.catalogue", "catalogue", 20,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierCatalogActivity", "supplier.catalogue.open", "supplier.catalogue.access"),
        route("supplier.orders.queue", "supplier.orders", AppOwner.SUPPLIER,
            "supplier.orders", "supplier.orders.queue", "route.supplier.orders", "orders", 30,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierOrdersActivity", "supplier.orders.open", "supplier.orders.access"),
        route("supplier.finance.overview", "supplier.finance", AppOwner.SUPPLIER,
            "supplier.finance", "supplier.finance.overview", "route.supplier.finance", "finance", 40,
            setOf(AdminAction.MANAGE_FINANCE), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierFinanceActivity", "supplier.finance.open", "supplier.finance.access"),

        route("reseller.catalogue.list", "reseller.catalogue", AppOwner.RESELLER,
            "reseller.catalogue", "reseller.catalogue.list", "route.reseller.catalogue", "catalogue", 10,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#catalogue", "reseller.catalogue.open", "reseller.catalogue.access"),
        route("reseller.eligibility.list", "reseller.catalogue", AppOwner.RESELLER,
            "reseller.eligibility", "reseller.eligibility.list", "route.reseller.eligibility", "eligibility", 20,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#eligibility", "reseller.product_eligibility.open", "reseller.eligibility.access"),
        route("reseller.profiles.list", "reseller.profiles", AppOwner.RESELLER,
            "reseller.profiles", "reseller.profiles.list", "route.reseller.profiles", "users", 30,
            setOf(AdminAction.MANAGE_USERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#profiles", "reseller.profiles.open", "reseller.profiles.access"),
        route("reseller.policy.settings", "reseller.settings", AppOwner.RESELLER,
            "reseller.policy", "reseller.policy.settings", "route.reseller.policy", "settings", 40,
            setOf(AdminAction.MANAGE_SETTINGS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#policies", "reseller.policy_settings.open", "reseller.policy.access"),
        route("reseller.orders.list", "reseller.orders", AppOwner.RESELLER,
            "reseller.orders", "reseller.orders.list", "route.reseller.orders", "orders", 50,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#orders", "reseller.orders.open", "reseller.orders.access"),
        route("reseller.settlement.list", "reseller.finance", AppOwner.RESELLER,
            "reseller.settlement", "reseller.settlement.list", "route.reseller.settlement", "finance", 60,
            setOf(AdminAction.MANAGE_FINANCE), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#settlement", "reseller.settlement.open", "reseller.settlement.access")
    )

    fun find(routeId: String): Route? = routes.firstOrNull { it.routeId == routeId }

    fun forApp(owner: AppOwner): List<Route> =
        routes.filter { it.owner == owner }.sortedBy { it.order }
}
