package com.mmbazaar.admin

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.view.View
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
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

    fun header(activity: Activity, title: String): View {
        val principal = ((activity.application as AdminApplication).authRuntime
            ?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        val brandAction = if (principal != null &&
            AdminAccessPolicy.allows(principal, AdminAction.MANAGE_SETTINGS)
        ) {
            { showOfficialChannels(activity) }
        } else null
        return BusinessAppHeader.create(
            activity = activity,
            appIdentity = "PARENT ADMIN",
            pageTitle = title,
            accentColor = AdminDesignTokens.light.brandGold,
            onBrandClick = brandAction
        ) { showMenu(activity) }
    }

    private fun showOfficialChannels(activity: Activity) {
        val repository = (activity.application as AdminApplication).scopedSettingsRepository ?: return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val profile = runCatching { repository.loadBrandPresence() }.getOrNull()
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) { scope.cancel(); return@runOnUiThread }
                if (profile == null) {
                    AlertDialog.Builder(activity).setTitle("Official channels unavailable")
                        .setMessage("Saved brand links could not be loaded.").setPositiveButton("OK", null).show()
                    scope.cancel(); return@runOnUiThread
                }
                val channels = listOf("Website" to profile.websiteUrl, "TikTok" to profile.tiktokUrl,
                    "Facebook Page" to profile.facebookUrl, "YouTube" to profile.youtubeUrl)
                AlertDialog.Builder(activity).setTitle("MM BAZAAR official channels")
                    .setItems(channels.map { it.first + " • " + it.second }.toTypedArray()) { _, index ->
                        val uri = Uri.parse(channels[index].second)
                        if (uri.scheme == "https" && !uri.host.isNullOrBlank())
                            runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }
                    .setNeutralButton("Share all links") { _, _ ->
                        val text = channels.joinToString("\n") { it.first + ": " + it.second }
                        val share = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                        activity.startActivity(Intent.createChooser(share, "Share MM BAZAAR"))
                    }.setNegativeButton("Close", null).show()
                scope.cancel()
            }
        }
    }

    private fun showMenu(activity: Activity) {
        val app = activity.application as AdminApplication
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal ?: return
        val items = listOf(
            Item("parent.people.permissions", "People & Permissions"),
            Item("parent.activity.alerts", "Activity & Alerts"),
            Item("parent.global.overview", "Global Overview"),
            Item("parent.profile", "Profile"),
            Item("parent.brand_presence.quick_links", "Official website & social channels"),
            Item("parent.session.sign_out", "Sign out")
        ).filter { item ->
            if (item.routeId == "parent.brand_presence.quick_links") {
                AdminAccessPolicy.allows(principal, AdminAction.MANAGE_SETTINGS)
            } else {
                AdminRouteRegistry.authorizedDestination(
                    item.routeId, AdminRouteRegistry.AppOwner.PARENT, principal
                ) != null
            }
        }
        AlertDialog.Builder(activity)
            .setTitle("PARENT ADMIN")
            .setItems(items.map { it.title }.toTypedArray()) { _, index ->
                val item = items.getOrNull(index) ?: return@setItems
                if (item.routeId == "parent.brand_presence.quick_links") {
                    showOfficialChannels(activity)
                    return@setItems
                }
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
