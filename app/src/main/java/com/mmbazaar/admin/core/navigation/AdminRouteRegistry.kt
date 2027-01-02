package com.mmbazaar.admin.core.navigation

import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminPrincipal

/**
 * Stable navigation metadata shared by the shell layer.
 *
 * This registry describes routes only. It does not grant access, execute navigation,
 * own feature state, or replace server-side authorization.
 */
internal object AdminRouteRegistry {
    const val ROUTE_VERSION = 2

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
        APPROVED_EXTERNAL_HANDOFF,
        APP_SWITCHER,
        SESSION_ACTION
    }

    enum class PermissionMatch { ALL, ANY }

    enum class DeepLinkPolicy { INTERNAL_ONLY, AUTHORIZED_INTERNAL, DISABLED }

    enum class Availability { AVAILABLE, POLICY_BLOCKED, NOT_IMPLEMENTED }

    sealed class Destination {
        data class Activity(val className: String) : Destination()
        data class InActivity(val activityClassName: String, val screenKey: String) : Destination()
        data class RecordDetail(val target: String) : Destination()
        data class ExternalHandoff(val target: String) : Destination()
        data class AppSwitcher(val target: String) : Destination()
        data class SessionAction(val target: String) : Destination()
    }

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
        deepLinkPolicy = if (availability == Availability.AVAILABLE &&
            destinationType != DestinationType.APP_SWITCHER &&
            destinationType != DestinationType.SESSION_ACTION
        ) DeepLinkPolicy.AUTHORIZED_INTERNAL else DeepLinkPolicy.DISABLED,
        analyticsEvent = analytics,
        auditEvent = audit,
        availability = availability,
        disabledReason = disabledReason
    )

    val routes: List<Route> = listOf(
        route("parent.dashboard.home", "parent.overview", AppOwner.PARENT,
            "parent.dashboard", "parent.dashboard.home", "route.parent.dashboard", "dashboard", 0,
            emptySet(), DestinationType.FULL_PAGE_IN_ACTIVITY, "BusinessSectorActivity#dashboard",
            "parent.dashboard.open", "parent.dashboard.access"),
        route("parent.people.permissions", "parent.administration", AppOwner.PARENT,
            "parent.people", "parent.people.permissions", "route.people_permissions", "people", 10,
            setOf(AdminAction.MANAGE_STAFF), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.PeopleManagementActivity",
            "parent.people_permissions.open", "parent.people_permissions.access"),
        route("parent.activity.alerts", "parent.administration", AppOwner.PARENT,
            "parent.activity", "parent.activity.alerts", "route.activity_alerts", "activity", 20,
            setOf(AdminAction.VIEW_ACTIVITY), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.AdminActivityActivity",
            "parent.activity_alerts.open", "parent.activity_alerts.access"),
        route("parent.global.overview", "parent.administration", AppOwner.PARENT,
            "parent.global_overview", "parent.global.overview", "route.global_overview", "overview", 30,
            setOf(AdminAction.MANAGE_STAFF), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.GlobalOverviewActivity",
            "parent.global_overview.open", "parent.global_overview.access"),
        route("parent.profile", "parent.account", AppOwner.PARENT,
            "parent.profile", "parent.profile", "route.profile", "profile", 40,
            emptySet(), DestinationType.FULL_PAGE_IN_ACTIVITY, "BusinessSectorActivity#profile",
            "parent.profile.open", "parent.profile.access"),
        route("parent.session.sign_out", "parent.account", AppOwner.PARENT,
            "parent.session", "parent.session.sign_out", "route.sign_out", "logout", 50,
            emptySet(), DestinationType.SESSION_ACTION, "AdminSessionCoordinator#signOut",
            "parent.auth.sign_out", "parent.session.sign_out"),
        route("own.dashboard.home", "own.overview", AppOwner.OWN,
            "own.dashboard", "own.dashboard.home", "route.own.dashboard", "dashboard", 0,
            emptySet(), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#dashboard", "own.dashboard.open", "own.dashboard.access"),
        route("own.navigation.app_switcher", "own.navigation", AppOwner.OWN,
            "own.navigation", "own.navigation.app_switcher", "route.app_switcher", "apps", 90,
            emptySet(), DestinationType.APP_SWITCHER, "BusinessSectorActivity",
            "own.parent_launcher.open", "own.navigation.app_switcher"),
        route("own.session.sign_out", "own.session", AppOwner.OWN,
            "own.session", "own.session.sign_out", "route.sign_out", "logout", 100,
            emptySet(), DestinationType.SESSION_ACTION, "AdminSessionCoordinator#signOut",
            "own.auth.sign_out", "own.session.sign_out"),

        route("supplier.dashboard.home", "supplier.overview", AppOwner.SUPPLIER,
            "supplier.dashboard", "supplier.dashboard.home", "route.supplier.dashboard", "dashboard", 0,
            emptySet(), DestinationType.FULL_PAGE_ACTIVITY,
            "SupplierBusinessWorkspaceActivity", "supplier.dashboard.open", "supplier.dashboard.access"),
        route("supplier.navigation.app_switcher", "supplier.navigation", AppOwner.SUPPLIER,
            "supplier.navigation", "supplier.navigation.app_switcher", "route.app_switcher", "apps", 90,
            emptySet(), DestinationType.APP_SWITCHER, "BusinessSectorActivity",
            "supplier.parent_launcher.open", "supplier.navigation.app_switcher"),
        route("supplier.session.sign_out", "supplier.session", AppOwner.SUPPLIER,
            "supplier.session", "supplier.session.sign_out", "route.sign_out", "logout", 100,
            emptySet(), DestinationType.SESSION_ACTION, "AdminSessionCoordinator#signOut",
            "supplier.auth.sign_out", "supplier.session.sign_out"),

        route("reseller.dashboard.home", "reseller.overview", AppOwner.RESELLER,
            "reseller.dashboard", "reseller.dashboard.home", "route.reseller.dashboard", "dashboard", 0,
            emptySet(), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "ResellerBusinessActivity#dashboard", "reseller.dashboard.open", "reseller.dashboard.access"),
        route("reseller.navigation.app_switcher", "reseller.navigation", AppOwner.RESELLER,
            "reseller.navigation", "reseller.navigation.app_switcher", "route.app_switcher", "apps", 90,
            emptySet(), DestinationType.APP_SWITCHER, "BusinessSectorActivity",
            "reseller.parent_launcher.open", "reseller.navigation.app_switcher"),
        route("reseller.session.sign_out", "reseller.session", AppOwner.RESELLER,
            "reseller.session", "reseller.session.sign_out", "route.sign_out", "logout", 100,
            emptySet(), DestinationType.SESSION_ACTION, "AdminSessionCoordinator#signOut",
            "reseller.auth.sign_out", "reseller.session.sign_out"),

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
            availability = Availability.AVAILABLE),

        route("own.products.list", "own.operations", AppOwner.OWN,
            "own.products", "own.products.list", "route.own.products", "catalogue", 10,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#products", "own.products.open", "own.products.access"),
        route("own.products.variants", "own.operations", AppOwner.OWN,
            "own.products", "own.products.variants", "route.own_product_variants", "sku", 15,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#product_variants",
            "own.products.variants.open", "own.products.variants.access"),
        route("own.products.pim", "own.operations", AppOwner.OWN,
            "own.products", "own.products.pim", "route.own_product_pim", "catalogue", 16,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#product_pim",
            "own.products.pim.open", "own.products.pim.access"),
        route("own.inventory.overview", "own.operations", AppOwner.OWN,
            "own.inventory", "own.inventory.overview", "route.own.inventory", "inventory", 20,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#inventory", "own.inventory.open", "own.inventory.access"),
        route("own.inventory.stocktake", "own.operations", AppOwner.OWN,
            "own.inventory", "own.inventory.stocktake", "route.own.stocktake", "clipboard-list", 22,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#stocktake", "own.stocktake.open", "own.stocktake.access"),
        route("own.inventory.warehouses", "own.operations", AppOwner.OWN,
            "own.warehouses", "own.inventory.warehouses", "route.own.warehouses", "warehouse", 25,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#warehouses", "own.warehouse_directory.open", "own.warehouse_directory.access"),
        route("own.inventory.warehouse_locations", "own.operations", AppOwner.OWN,
            "own.warehouses", "own.inventory.warehouse_locations", "route.own.warehouse_locations", "warehouse", 26,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#warehouse_locations", "own.warehouse_locations.open", "own.warehouse_locations.access"),
        route("own.inventory.bin_stock", "own.operations", AppOwner.OWN,
            "own.inventory", "own.inventory.bin_stock", "route.own.bin_stock", "package", 27,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#bin_stock", "own.bin_stock.open", "own.bin_stock.access"),
        route("own.purchases.list", "own.operations", AppOwner.OWN,
            "own.purchases", "own.purchases.list", "route.own.purchases", "purchases", 30,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#purchases", "own.purchases.open", "own.purchases.access"),
        route("own.delivery.manifests", "own.operations", AppOwner.OWN,
            "own.delivery", "own.delivery.manifests", "route.own.courier_manifests", "clipboard-list", 36,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#courier_manifests", "own.courier_manifests.open", "own.courier_manifests.access"),
        route("own.delivery.couriers", "own.operations", AppOwner.OWN,
            "own.delivery", "own.delivery.couriers", "route.own.couriers", "truck", 35,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#couriers", "own.couriers.open", "own.couriers.access"),
        route("own.orders.list", "own.operations", AppOwner.OWN,
            "own.orders", "own.orders.list", "route.own.orders", "orders", 40,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#orders", "own.orders.open", "own.orders.access"),
        route("own.orders.create", "own.operations", AppOwner.OWN,
            "own.orders", "own.orders.create", "route.own_order_create", "order_add", 45,
            setOf(AdminAction.MANAGE_ORDERS, AdminAction.MANAGE_PRODUCTS),
            DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#order_intake",
            "own.orders.create.open", "own.orders.create.access"),
        route("own.orders.detail", "own.operations", AppOwner.OWN,
            "own.orders", "own.orders.detail", "route.own_order_detail", "order_detail", 46,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#order_detail",
            "own.orders.detail.open", "own.orders.detail.access"),
        route("own.customers.list", "own.operations", AppOwner.OWN,
            "own.customers", "own.customers.list", "route.own.customers", "customers", 50,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#customers", "own.customers.open", "own.customers.access"),
        route("own.knowledge_base", "own.operations", AppOwner.OWN,
            "own.knowledge_base", "own.knowledge_base.search", "route.own.knowledge_base", "book_open", 55,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#knowledge_base", "own.knowledge_base.open", "own.knowledge_base.access"),
        route("own.marketing.campaigns", "own.growth", AppOwner.OWN,
            "own.marketing", "own.marketing.campaigns", "route.own.marketing", "megaphone", 70,
            setOf(AdminAction.MANAGE_ORDERS, AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#marketing", "own.marketing.campaigns.open", "own.marketing.campaigns.access"),
        route("own.finance.overview", "own.finance", AppOwner.OWN,
            "own.finance", "own.finance.overview", "route.own.finance", "finance", 60,
            setOf(AdminAction.MANAGE_FINANCE), DestinationType.FULL_PAGE_IN_ACTIVITY,
            "OwnBusinessWorkspaceActivity#finance", "own.finance.open", "own.finance.access"),

        route("supplier.profiles.list", "supplier.operations", AppOwner.SUPPLIER,
            "supplier.profiles", "supplier.profiles.list", "route.supplier.profiles", "suppliers", 10,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierManagementActivity", "supplier.profiles.open", "supplier.profiles.access"),
        route("supplier.onboarding.review", "supplier.operations", AppOwner.SUPPLIER,
            "supplier.onboarding", "supplier.onboarding.review", "route.supplier.onboarding", "verified_user", 15,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.RECORD_DETAIL,
            "SupplierOnboardingActivity#extra_supplier_id",
            "supplier.onboarding.review.open", "supplier.onboarding.review.access"),
        route("supplier.catalogue.list", "supplier.operations", AppOwner.SUPPLIER,
            "supplier.catalogue", "supplier.catalogue.list", "route.supplier.catalogue", "catalogue", 20,
            setOf(AdminAction.MANAGE_PRODUCTS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierCatalogActivity", "supplier.catalogue.open", "supplier.catalogue.access"),
        route("supplier.orders.queue", "supplier.orders", AppOwner.SUPPLIER,
            "supplier.orders", "supplier.orders.queue", "route.supplier.orders", "orders", 30,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierOrdersActivity", "supplier.orders.open", "supplier.orders.access"),
        route("supplier.support.queue", "supplier.support", AppOwner.SUPPLIER,
            "supplier.support", "supplier.support.queue", "route.supplier.support", "support", 35,
            setOf(AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SupplierSupportActivity", "supplier.support.open", "supplier.support.access"),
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
            "ResellerBusinessActivity#settlement", "reseller.settlement.open", "reseller.settlement.access"),

        route("parent.settings.root", "parent.administration", AppOwner.PARENT,
            "parent.settings", "parent.settings.root", "route.parent.settings", "settings", 70,
            setOf(AdminAction.MANAGE_SETTINGS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SettingsControlCenterActivity",
            "parent.settings.open", "parent.settings.access"),

        route("own.products.catalogue", "own.products", AppOwner.OWN,
            "own.products", "own.products.catalogue", "route.own.products.catalogue", "products", 100,
            setOf(AdminAction.MANAGE_PRODUCTS, AdminAction.MANAGE_ORDERS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.OwnBusinessWorkspaceActivity",
            "own.products.catalogue.open", "own.products.catalogue.access"),

        route("own.reports", "own.analytics", AppOwner.OWN,
            "own.reports", "own.reports.root", "route.own.reports", "reports", 110,
            setOf(AdminAction.MANAGE_ORDERS, AdminAction.MANAGE_PRODUCTS, AdminAction.MANAGE_FINANCE, AdminAction.MANAGE_USERS),
            DestinationType.FULL_PAGE_ACTIVITY, "com.mmbazaar.admin.OwnBusinessWorkspaceActivity",
            "own.reports.open", "own.reports.access"),

        route("own.settings.root", "own.administration", AppOwner.OWN,
            "own.settings", "own.settings.root", "route.own.settings", "settings", 110,
            setOf(AdminAction.MANAGE_SETTINGS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SettingsControlCenterActivity",
            "own.settings.open", "own.settings.access"),

        route("supplier.settings.root", "supplier.administration", AppOwner.SUPPLIER,
            "supplier.settings", "supplier.settings.root", "route.supplier.settings", "settings", 110,
            setOf(AdminAction.MANAGE_SETTINGS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SettingsControlCenterActivity",
            "supplier.settings.open", "supplier.settings.access"),

        route("reseller.settings.root", "reseller.administration", AppOwner.RESELLER,
            "reseller.settings", "reseller.settings.root", "route.reseller.settings", "settings", 110,
            setOf(AdminAction.MANAGE_SETTINGS), DestinationType.FULL_PAGE_ACTIVITY,
            "com.mmbazaar.admin.SettingsControlCenterActivity",
            "reseller.settings.open", "reseller.settings.access")
    )

    fun find(routeId: String): Route? = routes.firstOrNull { it.routeId == routeId }

    fun canOpen(routeId: String, owner: AppOwner, principal: AdminPrincipal?): Boolean {
        val route = find(routeId) ?: return false
        if (route.owner != owner || route.availability != Availability.AVAILABLE) return false
        if (route.requiredPermissions.isEmpty()) return principal != null
        val permissions = route.requiredPermissions.map { AdminAccessPolicy.allows(principal, it) }
        return when (route.permissionMatch) {
            PermissionMatch.ALL -> permissions.all { it }
            PermissionMatch.ANY -> permissions.any { it }
        }
    }

    /**
     * Returns a destination only after route ownership, availability and permission
     * have been resolved for the current authenticated principal.
     */
    fun authorizedDestination(
        routeId: String,
        owner: AppOwner,
        principal: AdminPrincipal?
    ): Destination? {
        if (!canOpen(routeId, owner, principal)) return null
        val route = find(routeId) ?: return null
        return when (route.destinationType) {
            DestinationType.FULL_PAGE_ACTIVITY -> Destination.Activity(route.destination)
            DestinationType.FULL_PAGE_IN_ACTIVITY -> {
                val parts = route.destination.split("#", limit = 2)
                if (parts.size != 2 || parts.any { it.isBlank() }) null
                else Destination.InActivity(parts[0], parts[1])
            }
            DestinationType.RECORD_DETAIL -> Destination.RecordDetail(route.destination)
            DestinationType.APPROVED_EXTERNAL_HANDOFF -> Destination.ExternalHandoff(route.destination)
            DestinationType.APP_SWITCHER -> Destination.AppSwitcher(route.destination)
            DestinationType.SESSION_ACTION -> Destination.SessionAction(route.destination)
        }
    }

    fun screenContract(
        routeId: String,
        owner: AppOwner,
        principal: AdminPrincipal?
    ): AdminScreenContractRegistry.ScreenContract? {
        if (!canOpen(routeId, owner, principal)) return null
        val route = find(routeId) ?: return null
        val contract = AdminScreenContractRegistry.find(routeId) ?: return null
        if (contract.owner != owner ||
            contract.featureId != route.featureId ||
            contract.screenId != route.screenId
        ) return null
        return contract
    }

    fun forApp(owner: AppOwner): List<Route> =
        routes.filter { it.owner == owner }.sortedBy { it.order }
}
