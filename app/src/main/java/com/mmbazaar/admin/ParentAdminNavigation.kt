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

/** Parent-owned route menu shared by Parent Admin feature Activities. */
internal object ParentAdminNavigation {
    private data class Item(val routeId: String, val title: String)

    fun header(activity: Activity, title: String): View =
        BusinessAppHeader.create(
            activity = activity,
            appIdentity = "PARENT ADMIN",
            pageTitle = title,
            accentColor = AdminDesignTokens.light.brandGold
        ) { showMenu(activity) }

    private fun showMenu(activity: Activity) {
        val app = activity.application as AdminApplication
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal ?: return
        val items = listOf(
            Item("parent.people.permissions", "People & Permissions"),
            Item("parent.activity.alerts", "Activity & Alerts"),
            Item("parent.global.overview", "Global Overview"),
            Item("parent.profile", "Profile"),
            Item("parent.session.sign_out", "Sign out")
        ).filter { item ->
            AdminRouteRegistry.authorizedDestination(
                item.routeId, AdminRouteRegistry.AppOwner.PARENT, principal
            ) != null
        }
        AlertDialog.Builder(activity)
            .setTitle("PARENT ADMIN")
            .setItems(items.map { it.title }.toTypedArray()) { _, index ->
                val item = items.getOrNull(index) ?: return@setItems
                val destination = AdminRouteRegistry.authorizedDestination(
                    item.routeId, AdminRouteRegistry.AppOwner.PARENT, principal
                ) ?: return@setItems
                when (destination) {
                    is AdminRouteRegistry.Destination.Activity -> {
                        val target = when (item.routeId) {
                            "parent.people.permissions" -> PeopleManagementActivity::class.java
                            "parent.activity.alerts" -> AdminActivityActivity::class.java
                            "parent.global.overview" -> GlobalOverviewActivity::class.java
                            else -> return@setItems
                        }
                        activity.startActivity(Intent(activity, target))
                    }
                    is AdminRouteRegistry.Destination.InActivity ->
                        activity.startActivity(
                            Intent(activity, BusinessSectorActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                .putExtra(BusinessSectorActivity.EXTRA_PARENT_ROUTE, item.routeId)
                        )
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
