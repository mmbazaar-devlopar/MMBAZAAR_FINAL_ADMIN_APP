package com.mmbazaar.admin

import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.domain.SupplierBusinessProfile
import com.mmbazaar.admin.feature.supplier.domain.SupplierServiceArea
import com.mmbazaar.admin.feature.supplier.presentation.SupplierOnboardingController
import com.mmbazaar.admin.feature.supplier.presentation.SupplierOnboardingView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SupplierOnboardingActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "supplier"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as AdminApplication
    private val supplierId: String by lazy { intent.getStringExtra(EXTRA_SUPPLIER_ID).orEmpty() }
    private val financeAllowed: Boolean by lazy {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)
    }
    private lateinit var body: LinearLayout
    private lateinit var notice: TextView
    private var onboardingView: SupplierOnboardingView? = null
    private var pendingDocumentType: String = ""
    private var pendingDocumentExpiry: String? = null

    private val controller by lazy {
        SupplierOnboardingController(
            supplierId,
            requireNotNull(app.supplierOnboardingRepository),
            scope
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS) || supplierId.isBlank()) {
            finish()
            return
        }
        buildScreen()
        scope.launch { controller.state.collect { onboardingView?.render(it) } }
        controller.load()
        if (financeAllowed) controller.enableFinanceAccess()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = scopedPalette.canvas
        window.navigationBarColor = scopedPalette.canvas
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(scopedPalette.canvas)
        }
        root.addView(SupplierBusinessNavigation.header(this, "Supplier onboarding & KYC"))
        notice = TextView(this).apply {
            text = "Supplier onboarding • $supplierId"
            textSize = 12f
            setTextColor(scopedPalette.textSecondary)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        onboardingView = SupplierOnboardingView(this, financeAllowed, object : SupplierOnboardingView.Actions {
            override fun reload() = controller.load()
            override fun saveBusinessProfile(
                legalName: String, registration: String, taxId: String, contact: String,
                email: String, capabilities: String, leadDays: String, workingHours: String, nextReviewAt: String
            ) = controller.saveBusinessProfile(
                legalName, registration, taxId, contact, email, capabilities, leadDays, workingHours, nextReviewAt
            )
            override fun addServiceArea(code: String, name: String, coverage: String, leadDays: String, capabilities: String) =
                controller.saveServiceArea(code, name, coverage, leadDays, capabilities)
            override fun pickKycDocument(documentType: String, expiryDate: String?) {
                pendingDocumentType = documentType
                pendingDocumentExpiry = expiryDate
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                        "application/pdf", "image/jpeg", "image/png", "image/webp"
                    ))
                }
                startActivityForResult(intent, REQUEST_KYC_DOCUMENT)
            }
            override fun reviewDocument(id: String, decision: String, reason: String) =
                controller.reviewDocument(id, decision, reason)
            override fun openDocument(path: String) {
                controller.signedDocumentUrl(path) { signedPath ->
                    val url = if (signedPath.startsWith("http")) signedPath else
                        BuildConfig.SUPABASE_PROJECT_URL.trimEnd('/') + "/storage/v1/" + signedPath.trimStart('/')
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
            override fun createAgreement(
                code: String, version: String, termsJson: String, documentReference: String, from: String, to: String
            ) = controller.createAgreement(code, version, termsJson, documentReference, from, to)
            override fun acceptAgreement(id: String, evidence: String) = controller.acceptAgreement(id, evidence)
            override fun setLifecycleStatus(status: String, reason: String, nextReviewAt: String) =
                controller.setLifecycleStatus(status, reason, nextReviewAt)
            override fun saveIntegration(
                provider: String, endpoint: String, authMode: String, secretReference: String,
                enabled: Boolean, interval: String
            ) = controller.saveIntegration(provider, endpoint, authMode, secretReference, enabled, interval)
            override fun savePaymentDestination(provider: String, beneficiary: String, masked: String, secretReference: String) {
                if (financeAllowed) controller.savePaymentDestination(provider, beneficiary, masked, secretReference)
            }
            override fun reviewPaymentDestination(id: String, decision: String, reason: String) {
                if (financeAllowed) controller.reviewPaymentDestination(id, decision, reason)
            }
            override fun back() = finish()
        })
        body.addView(onboardingView, LinearLayout.LayoutParams(-1, -1))
        root.addView(notice)
        root.addView(body)
        setContentView(root)
    }

    @Deprecated("Deprecated in Android API, retained for document picker compatibility.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_KYC_DOCUMENT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        scope.launch {
            try {
                val mime = contentResolver.getType(uri)?.lowercase().orEmpty()
                val name = queryDisplayName(uri)
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= MAX_KYC_BYTES) { "KYC document exceeds the 10 MB limit." }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: throw IllegalStateException("Selected KYC file could not be opened.")
                }
                require(bytes.isNotEmpty() && bytes.size <= MAX_KYC_BYTES) {
                    "KYC document must be between 1 byte and 10 MB."
                }
                require(mime in ALLOWED_KYC_MIME) { "Only PDF, JPEG, PNG and WebP files are accepted." }
                controller.uploadDocument(pendingDocumentType, name, mime, bytes, pendingDocumentExpiry)
                notice.text = "KYC upload submitted • $name"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                notice.text = "KYC upload failed: ${failure.message ?: "Unknown error"}"
                Toast.makeText(this@SupplierOnboardingActivity, notice.text, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor?.moveToFirst() == true) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index).orEmpty() else "supplier-kyc-document"
            } else "supplier-kyc-document"
        } finally {
            cursor?.close()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SUPPLIER_ID = "extra_supplier_id"
        private const val REQUEST_KYC_DOCUMENT = 7401
        private const val MAX_KYC_BYTES = 10 * 1024 * 1024
        private val ALLOWED_KYC_MIME = setOf("application/pdf", "image/jpeg", "image/png", "image/webp")
    }
}
