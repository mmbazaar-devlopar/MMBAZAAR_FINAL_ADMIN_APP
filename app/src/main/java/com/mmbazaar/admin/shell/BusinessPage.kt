package com.mmbazaar.admin.shell

import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminPrincipal

/** Own Business pages reachable after sign-in, each gated by one action group. */
enum class BusinessPage(val title: String, val action: AdminAction) {
    PRODUCTS("পণ্য ব্যবস্থাপনা", AdminAction.MANAGE_PRODUCTS),
    INVENTORY("ইনভেন্টরি ও স্টক", AdminAction.MANAGE_PRODUCTS),
    PURCHASES("পণ্য ক্রয়", AdminAction.MANAGE_PRODUCTS),
    ORDERS("অর্ডারসমূহ", AdminAction.MANAGE_ORDERS);

    companion object {
        /** Menu filtering only; RLS/RPC authorization on the server remains authoritative. */
        fun visibleTo(principal: AdminPrincipal?): List<BusinessPage> =
            entries.filter { AdminAccessPolicy.allows(principal, it.action) }
    }
}
