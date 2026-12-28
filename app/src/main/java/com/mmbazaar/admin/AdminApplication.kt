package com.mmbazaar.admin

import android.app.Application
import com.mmbazaar.admin.core.auth.AdminIdentityResolver
import com.mmbazaar.admin.core.auth.AdminSessionCoordinator
import com.mmbazaar.admin.core.auth.AndroidKeystoreAdminSessionTokenStore
import com.mmbazaar.admin.core.auth.SupabaseAuthClient
import com.mmbazaar.admin.core.auth.SupabaseProjectConfig
import com.mmbazaar.admin.core.auth.UrlConnectionSupabaseTransport
import com.mmbazaar.admin.feature.ownbusiness.products.data.SupabaseOwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository

data class AdminAuthRuntime(
    val sessionCoordinator: AdminSessionCoordinator
)

/**
 * Application composition root. Supabase values are injected through Gradle
 * properties/environment variables; missing configuration keeps Auth unavailable.
 */
class AdminApplication : Application() {

    var authRuntime: AdminAuthRuntime? = null
        private set

    var ownProductRepository: OwnProductRepository? = null
        private set

    override fun onCreate() {
        super.onCreate()

        val projectUrl = BuildConfig.SUPABASE_PROJECT_URL
        val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        if (projectUrl.isBlank() || publishableKey.isBlank()) return

        val config = SupabaseProjectConfig(projectUrl, publishableKey)
        val tokenStore = AndroidKeystoreAdminSessionTokenStore(applicationContext)
        val authClient = SupabaseAuthClient(
            transport = UrlConnectionSupabaseTransport(config),
            tokenStore = tokenStore
        )
        authRuntime = AdminAuthRuntime(
            sessionCoordinator = AdminSessionCoordinator(
                authGateway = authClient,
                identityResolver = AdminIdentityResolver(authClient)
            )
        )
        ownProductRepository = SupabaseOwnProductRepository(authClient)
    }
}
