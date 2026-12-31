package com.mmbazaar.admin.feature.supplier.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.supplier.domain.SupplierBusinessProfile
import com.mmbazaar.admin.feature.supplier.domain.SupplierOnboardingSnapshot
import java.util.Locale

class SupplierOnboardingView(
    context: Context,
    private val financeAllowed: Boolean,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun saveBusinessProfile(
            legalName: String, registration: String, taxId: String, contact: String,
            email: String, capabilities: String, leadDays: String, workingHours: String, nextReviewAt: String
        )
        fun addServiceArea(code: String, name: String, coverage: String, leadDays: String, capabilities: String)
        fun pickKycDocument(documentType: String, expiryDate: String?)
        fun reviewDocument(id: String, decision: String, reason: String)
        fun openDocument(path: String)
        fun createAgreement(code: String, version: String, termsJson: String, documentReference: String, from: String, to: String)
        fun acceptAgreement(id: String, evidence: String)
        fun setLifecycleStatus(status: String, reason: String, nextReviewAt: String)
        fun saveIntegration(provider: String, endpoint: String, authMode: String, secretReference: String, enabled: Boolean, interval: String)
        fun savePaymentDestination(provider: String, beneficiary: String, masked: String, secretReference: String)
        fun reviewPaymentDestination(id: String, decision: String, reason: String)
        fun back()
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    init {
        isFillViewport = true
        body.addView(label("SUPPLIER BUSINESS  /  ONBOARDING", 10f, ACCENT, true))
        body.addView(label("Supplier Verification & Control", 23f, INK, true))
        body.addView(label("Legal profile • KYC • service coverage • agreement • secure integration • payment destination", 12f, MUTED))
        body.addView(button("Refresh onboarding") { actions.reload() }, spaced())
        body.addView(content, spaced())
        body.addView(button("Supplier management-এ ফিরে যান") { actions.back() }, spaced())
        addView(body)
    }

    fun render(state: SupplierOnboardingState) {
        content.removeAllViews()
        state.error?.let { content.addView(message(it, DANGER)) }
        state.financeError?.let { content.addView(message(it, DANGER)) }
        state.notice?.let { content.addView(message(it, SUCCESS)) }
        if (state.loading) content.addView(message("Supplier onboarding data লোড হচ্ছে…", MUTED))
        val snapshot = state.snapshot ?: return
        renderLifecycle(snapshot, state.saving)
        renderBusiness(snapshot.business, state.saving)
        renderServiceAreas(snapshot)
        renderDocuments(snapshot, state.saving)
        renderAgreements(snapshot, state.saving)
        renderIntegrations(snapshot, state)
        if (financeAllowed) renderPaymentDestinations(state)
        renderEvents(snapshot)
    }

    private fun renderLifecycle(snapshot: SupplierOnboardingSnapshot, saving: Boolean) {
        val card = card()
        card.addView(label(snapshot.supplier.name, 18f, INK, true))
        card.addView(label("Supplier ID: ${snapshot.supplier.id}", 11f, MUTED))
        card.addView(label("Lifecycle: ${snapshot.business.verificationStatus.uppercase(Locale.ROOT)}", 14f, ACCENT, true))
        card.addView(label("Last review: ${snapshot.business.reviewReason.ifBlank { "No review reason recorded" }}", 11f, MUTED))
        card.addView(button("Lifecycle status / re-verification update") { showLifecycleDialog(snapshot, saving) }, spaced())
        content.addView(section("Supplier lifecycle", card))
    }

    private fun renderBusiness(profile: SupplierBusinessProfile, saving: Boolean) {
        val card = card()
        card.addView(label("Legal name: ${profile.legalName.ifBlank { "Not provided" }}", 13f, INK, true))
        card.addView(label("Registration: ${profile.registrationNumber.ifBlank { "Not provided" }} • Tax ID: ${profile.taxIdentifier.ifBlank { "Not provided" }}", 12f, MUTED))
        card.addView(label("Contact: ${profile.contactPerson} • ${profile.email}", 12f, MUTED))
        card.addView(label("Capabilities: ${profile.serviceCapabilities.joinToString().ifBlank { "Not configured" }} • Lead time: ${profile.deliveryLeadTimeDays?.toString() ?: "Not configured"} days", 12f, MUTED))
        card.addView(label("Working hours: ${profile.workingHoursJson} • Next review: ${profile.nextReviewAt ?: "Not scheduled"}", 11f, MUTED))
        if (profile.riskFlags.isNotEmpty()) card.addView(label("Risk flags: ${profile.riskFlags.joinToString()}", 12f, DANGER))
        card.addView(button("Business profile edit") { showBusinessDialog(profile, saving) }, spaced())
        content.addView(section("Legal & business profile", card))
    }

    private fun renderServiceAreas(snapshot: SupplierOnboardingSnapshot) {
        val card = card()
        if (snapshot.serviceAreas.isEmpty()) card.addView(message("Service coverage এখনো configure করা হয়নি।", MUTED))
        snapshot.serviceAreas.forEach { area ->
            card.addView(label("${area.areaCode} • ${area.areaName}", 14f, INK, true))
            card.addView(label("${area.coverageType} • Lead time: ${area.leadTimeDays ?: "Not set"} days • ${area.status}", 11f, MUTED))
            if (area.capabilities.isNotEmpty()) card.addView(label(area.capabilities.joinToString(), 11f, MUTED))
        }
        card.addView(button("＋ Service area যোগ করুন") { showServiceAreaDialog() }, spaced())
        content.addView(section("Service coverage & delivery capability", card))
    }

    private fun renderDocuments(snapshot: SupplierOnboardingSnapshot, saving: Boolean) {
        val card = card()
        if (snapshot.documents.isEmpty()) card.addView(message("কোনো KYC document জমা হয়নি।", MUTED))
        snapshot.documents.forEach { doc ->
            card.addView(label("${doc.documentType} • ${doc.fileName}", 13f, INK, true))
            card.addView(label("${doc.status.uppercase()} • ${doc.mimeType} • ${doc.byteSize} bytes • Expiry: ${doc.expiryDate ?: "Not set"}", 11f, MUTED))
            card.addView(button("Private document preview") { actions.openDocument(doc.storageObjectPath) }, spaced())
            if (doc.status == "pending") {
                card.addView(button("Verify document") {
                    showReasonDialog("Verify KYC document") { actions.reviewDocument(doc.id, "verified", it) }
                }, spaced())
                card.addView(button("Reject document") {
                    showReasonDialog("Reject KYC document") { actions.reviewDocument(doc.id, "rejected", it) }
                }, spaced())
            }
            if (doc.reviewReason.isNotBlank()) card.addView(label(doc.reviewReason, 11f, MUTED))
        }
        card.addView(button(if (saving) "Upload হচ্ছে…" else "＋ KYC document upload") {
            if (!saving) showKycUploadDialog()
        }.apply { isEnabled = !saving }, spaced())
        content.addView(section("Identity & business documents", card))
    }

    private fun renderAgreements(snapshot: SupplierOnboardingSnapshot, saving: Boolean) {
        val card = card()
        if (snapshot.agreements.isEmpty()) card.addView(message("Supplier agreement version এখনো তৈরি হয়নি।", MUTED))
        snapshot.agreements.forEach { agreement ->
            card.addView(label("${agreement.agreementCode} • v${agreement.version} • ${agreement.status}", 13f, INK, true))
            card.addView(label("Effective: ${agreement.effectiveFrom ?: "Not set"} → ${agreement.effectiveTo ?: "Open"} • Accepted: ${agreement.acceptedAt ?: "Not accepted"}", 11f, MUTED))
            if (agreement.status == "draft") card.addView(button("Acceptance evidence record করুন") {
                showReasonDialog("Supplier agreement acceptance", "Supplier consent/signature evidence reference") {
                    actions.acceptAgreement(agreement.id, it)
                }
            }, spaced())
        }
        card.addView(button("＋ Agreement draft তৈরি করুন") { showAgreementDialog() }, spaced())
        content.addView(section("Supplier agreement & terms", card))
    }

    private fun renderIntegrations(snapshot: SupplierOnboardingSnapshot, state: SupplierOnboardingState) {
        val saving = state.saving
        val card = card()
        if (snapshot.integrations.isEmpty()) card.addView(message("Supplier API/catalogue integration configure করা হয়নি।", MUTED))
        snapshot.integrations.forEach { integration ->
            card.addView(label("${integration.providerKey} • ${integration.status}", 13f, INK, true))
            card.addView(label("${integration.endpointUrl} • ${integration.authMode} • Sync ${if (integration.syncEnabled) "enabled" else "disabled"}", 11f, MUTED))
            card.addView(label("Last sync: ${integration.lastSyncAt ?: "Never"} • ${integration.lastError}", 11f, MUTED))
        }
        card.addView(label("API credentials এখানে দেওয়া যাবে না। শুধু external secret vault reference সংরক্ষণ হয়।", 11f, MUTED))
        card.addView(label("সর্বশেষ catalogue sync history", 13f, INK, true), spaced())
        state.integrationHistoryError?.let { card.addView(message("Sync history লোড হয়নি: $it", DANGER)) }
        if (state.integrationSyncRuns.isEmpty()) {
            card.addView(message("এখনো কোনো ResellHat catalogue sync run রেকর্ড নেই।", MUTED))
        } else {
            state.integrationSyncRuns.take(10).forEach { run ->
                val statusColor = when (run.status) {
                    "succeeded" -> SUCCESS
                    "failed", "partial" -> DANGER
                    else -> ACCENT
                }
                card.addView(label(
                    "${run.providerKey} • ${run.status.uppercase(Locale.ROOT)} • ${run.startedAt}",
                    12f, statusColor, true
                ), spaced())
                card.addView(label(
                    "Fetched ${run.fetchedCount} • Imported ${run.importedCount} • Skipped ${run.skippedCount}" +
                        (run.finishedAt?.let { " • Finished $it" } ?: " • Running"),
                    11f, MUTED
                ))
                if (run.errorMessage.isNotBlank()) {
                    card.addView(message(
                        listOf(run.errorCode, run.errorMessage).filter(String::isNotBlank).joinToString(" • "),
                        DANGER
                    ))
                }
            }
        }
        card.addView(button("Integration configuration") { showIntegrationDialog() }, spaced())
        content.addView(section("Supplier API & catalogue integration", card))
    }

    private fun renderPaymentDestinations(state: SupplierOnboardingState) {
        val card = card()
        if (state.paymentDestinations.isEmpty()) card.addView(message("Payment destination এখনো configure করা হয়নি।", MUTED))
        state.paymentDestinations.forEach { destination ->
            card.addView(label("${destination.providerKey} • ${destination.beneficiaryName}", 13f, INK, true))
            card.addView(label("${destination.maskedIdentifier} • ${destination.status}", 11f, MUTED))
            if (destination.status == "pending") {
                card.addView(button("Verify destination") {
                    showReasonDialog("Verify supplier payment destination", "Verification evidence reference") {
                        actions.reviewPaymentDestination(destination.id, "verified", it)
                    }
                }, spaced())
                card.addView(button("Reject destination") {
                    showReasonDialog("Reject supplier payment destination") {
                        actions.reviewPaymentDestination(destination.id, "rejected", it)
                    }
                }, spaced())
            }
            if (destination.reviewReason.isNotBlank()) card.addView(label(destination.reviewReason, 11f, MUTED))
        }
        card.addView(label("পূর্ণ bank/mobile wallet number বা credential সংরক্ষণ/দেখানো হয় না। Secret vault reference ব্যবহার করুন।", 11f, MUTED))
        card.addView(button("＋ Payment destination যোগ করুন") { showPaymentDestinationDialog() }, spaced())
        content.addView(section("Restricted payment destination • Finance only", card))
    }

    private fun renderEvents(snapshot: SupplierOnboardingSnapshot) {
        val card = card()
        snapshot.events.forEach { card.addView(label(it, 11f, MUTED)) }
        content.addView(section("Verification & onboarding audit timeline", card))
    }

    private fun showKycUploadDialog() {
        val type = input("Document type (registration / tax / identity / address / bank proof)")
        val expiry = input("Expiry date YYYY-MM-DD (optional)")
        AlertDialog.Builder(context).setTitle("Upload private KYC document")
            .setMessage("Allowed: PDF/JPEG/PNG/WebP, maximum 10 MB. Uploaded files remain private.")
            .setView(form(listOf(type, expiry))).setNegativeButton("Cancel", null)
            .setPositiveButton("Choose file") { _, _ ->
                actions.pickKycDocument(type.text.toString().trim(), expiry.text.toString().trim().ifBlank { null })
            }.show()
    }

    private fun showBusinessDialog(profile: SupplierBusinessProfile, saving: Boolean) {
        val legal = input("Legal / registered business name").apply { setText(profile.legalName) }
        val registration = input("Business registration number").apply { setText(profile.registrationNumber) }
        val tax = input("Tax identifier").apply { setText(profile.taxIdentifier) }
        val contact = input("Authorized contact person").apply { setText(profile.contactPerson) }
        val email = input("Business email").apply { setText(profile.email) }
        val capabilities = input("Service capabilities, comma separated").apply { setText(profile.serviceCapabilities.joinToString()) }
        val lead = input("Delivery lead time in days").apply { setText(profile.deliveryLeadTimeDays?.toString().orEmpty()); inputType = InputType.TYPE_CLASS_NUMBER }
        val hours = input("Working hours JSON").apply { setText(profile.workingHoursJson); minLines = 2; setSingleLine(false) }
        val review = input("Next review ISO timestamp (optional)").apply { setText(profile.nextReviewAt.orEmpty()) }
        AlertDialog.Builder(context).setTitle("Supplier business profile")
            .setView(form(listOf(legal, registration, tax, contact, email, capabilities, lead, hours, review)))
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                actions.saveBusinessProfile(legal.text.toString(), registration.text.toString(), tax.text.toString(),
                    contact.text.toString(), email.text.toString(), capabilities.text.toString(), lead.text.toString(),
                    hours.text.toString(), review.text.toString())
            }.show()
    }

    private fun showServiceAreaDialog() {
        val code = input("Area code")
        val name = input("Area name")
        val coverageValues = listOf("delivery", "pickup", "both")
        val coverage = spinner(coverageValues)
        val lead = input("Lead time days (optional)").apply { inputType = InputType.TYPE_CLASS_NUMBER }
        val capabilities = input("Delivery capability tags, comma separated")
        AlertDialog.Builder(context).setTitle("Supplier service area")
            .setView(form(listOf(code, name, coverage, lead, capabilities))).setNegativeButton("Cancel", null)
            .setPositiveButton("Save area") { _, _ ->
                actions.addServiceArea(code.text.toString(), name.text.toString(),
                    coverageValues[coverage.selectedItemPosition], lead.text.toString(), capabilities.text.toString())
            }.show()
    }

    private fun showLifecycleDialog(snapshot: SupplierOnboardingSnapshot, saving: Boolean) {
        val statuses = listOf("applicant", "under_review", "active", "restricted", "suspended", "terminated")
        val status = spinner(statuses).apply {
            setSelection(statuses.indexOf(snapshot.business.verificationStatus).coerceAtLeast(0))
        }
        val reason = input("Review reason (minimum 10 characters)")
        val next = input("Next review ISO timestamp (optional)").apply { setText(snapshot.business.nextReviewAt.orEmpty()) }
        AlertDialog.Builder(context).setTitle("Supplier lifecycle status")
            .setMessage("Active করতে verified KYC document এবং effective accepted agreement আবশ্যক। Terminated supplier পুনরায় active করা যায় না।")
            .setView(form(listOf(status, reason, next))).setNegativeButton("Cancel", null)
            .setPositiveButton("Update") { _, _ ->
                actions.setLifecycleStatus(statuses[status.selectedItemPosition], reason.text.toString(), next.text.toString())
            }.show()
    }

    private fun showAgreementDialog() {
        val code = input("Agreement code")
        val version = input("Version")
        val terms = input("Terms snapshot JSON object").apply { setText("{}"); minLines = 3; setSingleLine(false) }
        val document = input("Signed agreement document reference")
        val from = input("Effective from YYYY-MM-DD")
        val to = input("Effective to YYYY-MM-DD (optional)")
        AlertDialog.Builder(context).setTitle("Create supplier agreement draft")
            .setView(form(listOf(code, version, terms, document, from, to))).setNegativeButton("Cancel", null)
            .setPositiveButton("Create draft") { _, _ ->
                actions.createAgreement(code.text.toString(), version.text.toString(), terms.text.toString(),
                    document.text.toString(), from.text.toString(), to.text.toString())
            }.show()
    }

    private fun showIntegrationDialog() {
        val providers = listOf("manual", "resellhat", "custom_api")
        val authModes = listOf("none", "api_key", "oauth2", "signed_request")
        val provider = spinner(providers)
        val endpoint = input("HTTPS API endpoint")
        val auth = spinner(authModes)
        val secret = input("Secret vault reference (vault://... or secret://...)")
        val enabled = CheckBox(context).apply { text = "Enable scheduled sync (requires configured connector)" }
        val interval = input("Sync interval minutes (5-1440)").apply { inputType = InputType.TYPE_CLASS_NUMBER; setText("60") }
        AlertDialog.Builder(context).setTitle("Supplier integration")
            .setView(form(listOf(provider, endpoint, auth, secret, enabled, interval)))
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save configuration") { _, _ ->
                actions.saveIntegration(providers[provider.selectedItemPosition], endpoint.text.toString(),
                    authModes[auth.selectedItemPosition], secret.text.toString(), enabled.isChecked, interval.text.toString())
            }.show()
    }

    private fun showPaymentDestinationDialog() {
        val providers = listOf("bank", "bkash", "nagad", "rocket", "cash")
        val provider = spinner(providers)
        val beneficiary = input("Beneficiary name")
        val masked = input("Masked identifier only, e.g. ****1234")
        val secret = input("Secret vault reference (vault://... or secret://...)")
        AlertDialog.Builder(context).setTitle("Supplier payment destination")
            .setView(form(listOf(provider, beneficiary, masked, secret))).setNegativeButton("Cancel", null)
            .setPositiveButton("Save destination") { _, _ ->
                actions.savePaymentDestination(providers[provider.selectedItemPosition], beneficiary.text.toString(),
                    masked.text.toString(), secret.text.toString())
            }.show()
    }

    private fun showReasonDialog(title: String, hint: String = "Reason", submit: (String) -> Unit) {
        val reason = input(hint)
        AlertDialog.Builder(context).setTitle(title).setView(reason)
            .setNegativeButton("Cancel", null).setPositiveButton("Submit") { _, _ -> submit(reason.text.toString()) }.show()
    }

    private fun section(title: String, card: LinearLayout) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(label(title, 16f, INK, true))
        addView(card)
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(15).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun form(views: List<View>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
        views.forEach { addView(it, spaced()) }
    }

    private fun input(hintText: String) = EditText(context).apply {
        hint = hintText; textSize = 14f; setTextColor(INK); setSingleLine(true)
    }

    private fun spinner(values: List<String>) = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, values)
    }

    private fun button(title: String, action: () -> Unit) = Button(context).apply {
        text = title; isAllCaps = false; textSize = 12f; setOnClickListener { action() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply { text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }

    private fun message(value: String, color: Int) = label(value, 12f, color)
    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7); bottomMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val ACCENT = AdminDesignTokens.light.supplier
        val DANGER = AdminDesignTokens.Status.error
        val SUCCESS = AdminDesignTokens.Status.success
    }
}
