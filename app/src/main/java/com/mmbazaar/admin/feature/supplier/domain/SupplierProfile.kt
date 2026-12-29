package com.mmbazaar.admin.feature.supplier.domain

data class SupplierProfile(
    val id: String,
    val name: String,
    val phone: String,
    val whatsapp: String,
    val address: String,
    val apiEndpoint: String,
    val integrationKey: String,
    val businessRulesStatus: String,
    val pricingMode: String,
    val profitPercent: Double,
    val deliveryCostMode: String,
    val settlementMode: String,
    val automationEnabled: Boolean
)

data class SupplierDraft(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val address: String = "",
    val apiEndpoint: String = "",
    val integrationKey: String = "manual",
    val profitPercent: String = ""
)

object SupplierProfilePolicy {
    fun normalize(draft: SupplierDraft): SupplierDraft {
        val name = draft.name.trim()
        require(name.isNotEmpty()) { "সাপ্লায়ারের নাম দিতে হবে।" }
        require(name.length <= 160) { "সাপ্লায়ারের নাম ১৬০ অক্ষরের মধ্যে রাখুন।" }
        require(draft.phone.length <= 40 && draft.whatsapp.length <= 40) {
            "ফোন নম্বর ৪০ অক্ষরের মধ্যে রাখুন।"
        }
        require(draft.address.length <= 2000) { "ঠিকানা ২০০০ অক্ষরের মধ্যে রাখুন।" }
        val endpoint = draft.apiEndpoint.trim()
        if (endpoint.isNotEmpty()) {
            val uri = runCatching { java.net.URI(endpoint) }.getOrNull()
            require(uri != null && uri.scheme.equals("https", true) &&
                !uri.host.isNullOrBlank() && uri.userInfo == null &&
                uri.query == null && uri.fragment == null) {
                "API Endpoint অবশ্যই credentials/query ছাড়া HTTPS URL হতে হবে।"
            }
        }
        val markupText = draft.profitPercent.trim()
        val markup = markupText.takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
        if (markupText.isNotEmpty()) {
            require(markup != null && markup >= java.math.BigDecimal.ZERO &&
                markup <= java.math.BigDecimal("9999.9999") && markup.scale() <= 4) {
                "Markup percentage ০ থেকে ৯৯৯৯.৯৯৯৯ এর মধ্যে সর্বোচ্চ ৪ দশমিকসহ লিখুন।"
            }
        }
        val integration = draft.integrationKey.trim().lowercase()
        require(integration in setOf("manual", "resellhat")) {
            "সমর্থিত Integration: Manual অথবা ResellHat।"
        }
        return draft.copy(
            name = name,
            phone = draft.phone.trim(),
            whatsapp = draft.whatsapp.trim(),
            address = draft.address.trim(),
            apiEndpoint = endpoint,
            integrationKey = integration,
            profitPercent = markup?.stripTrailingZeros()?.toPlainString().orEmpty()
        )
    }
}

interface SupplierRepository {
    suspend fun fetchSuppliers(): List<SupplierProfile>
    suspend fun saveSupplier(draft: SupplierDraft): SupplierProfile
}
