package com.mmbazaar.admin

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.view.View
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry
import com.mmbazaar.admin.core.navigation.BusinessAppHeader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Supplier-owned shell navigation shared by Supplier feature Activities. */
internal object SupplierBusinessNavigation {
    private data class Item(val routeId: String, val title: String)

    fun header(activity: Activity, title: String): View =
        BusinessAppHeader.create(
            activity = activity,
            appIdentity = "SUPPLIER BUSINESS",
            pageTitle = title,
            accentColor = AdminDesignTokens.light.supplier
        ) { showMenu(activity) }

    private fun showMenu(activity: Activity) {
        val app = activity.application as AdminApplication
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal ?: return
        val items = listOf(
            Item("supplier.dashboard.home", "ড্যাশবোর্ড"),
            Item("supplier.profiles.list", "সাপ্লায়ার ব্যবস্থাপনা"),
            Item("supplier.catalogue.list", "সাপ্লায়ার ক্যাটালগ"),
            Item("supplier.orders.queue", "সাপ্লায়ার অর্ডার"),
            Item("supplier.support.queue", "Supplier Support"),
            Item("supplier.finance.overview", "Supplier Finance"),
            Item("supplier.navigation.app_switcher", "Business App Switcher"),
            Item("supplier.session.sign_out", "Sign out")
        ).filter { item ->
            AdminRouteRegistry.authorizedDestination(
                item.routeId, AdminRouteRegistry.AppOwner.SUPPLIER, principal
            ) != null
        }
        AlertDialog.Builder(activity)
            .setTitle("SUPPLIER BUSINESS")
            .setItems(items.map { it.title }.toTypedArray()) { _, index ->
                val item = items.getOrNull(index) ?: return@setItems
                val destination = AdminRouteRegistry.authorizedDestination(
                    item.routeId, AdminRouteRegistry.AppOwner.SUPPLIER, principal
                ) ?: return@setItems
                when (destination) {
                    is AdminRouteRegistry.Destination.Activity -> {
                        val target = when (item.routeId) {
                            "supplier.dashboard.home" -> SupplierBusinessWorkspaceActivity::class.java
                            "supplier.profiles.list" -> SupplierManagementActivity::class.java
                            "supplier.catalogue.list" -> SupplierCatalogActivity::class.java
                            "supplier.orders.queue" -> SupplierOrdersActivity::class.java
                            "supplier.support.queue" -> SupplierSupportActivity::class.java
                            "supplier.finance.overview" -> SupplierFinanceActivity::class.java
                            else -> return@setItems
                        }
                        activity.startActivity(Intent(activity, target))
                    }
                    is AdminRouteRegistry.Destination.AppSwitcher ->
                        activity.startActivity(Intent(activity, BusinessSectorActivity::class.java))
                    is AdminRouteRegistry.Destination.SessionAction -> {
                        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
                        scope.launch {
                            try {
                                app.authRuntime?.sessionCoordinator?.signOut()
                                activity.startActivity(Intent(activity, MainActivity::class.java))
                                activity.finish()
                            } finally {
                                scope.cancel()
                            }
                        }
                    }
                    else -> Unit
                }
            }
            .show()
    }
}
