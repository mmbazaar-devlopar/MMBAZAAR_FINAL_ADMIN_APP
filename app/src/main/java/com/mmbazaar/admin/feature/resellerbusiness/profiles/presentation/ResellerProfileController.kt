package com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation

import com.mmbazaar.admin.feature.resellerbusiness.profiles.data.SupabaseResellerProfileRepository
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfile
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfilesState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

class ResellerProfileController(
    private val repo: SupabaseResellerProfileRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(ResellerProfilesState())
    val state: StateFlow<ResellerProfilesState> = mutable

    fun load() {
        scope.launch {
            mutable.value = mutable.value.copy(loading = true, error = null)
            runCatching { repo.load() }
                .onSuccess { mutable.value = mutable.value.copy(loading = false, profiles = it) }
                .onFailure {
                    mutable.value = mutable.value.copy(
                        loading = false, error = it.message ?: "রিসেলার তালিকা লোড হয়নি।"
                    )
                }
        }
    }

    fun save(
        id: String, name: String, phone: String, whatsapp: String, email: String,
        address: String, status: String, notes: String, markup: String, authUserId: String
    ) {
        scope.launch {
            try {
                require(name.isNotBlank() && phone.isNotBlank()) { "রিসেলারের নাম ও ফোন দিতে হবে।" }
                require(status in setOf("pending", "approved", "active", "suspended", "rejected")) {
                    "Status সঠিক নয়।"
                }
                val markupValue = markup.trim().takeIf(String::isNotEmpty)?.toBigDecimalOrNull()
                val normalizedAuthUserId = authUserId.trim().ifEmpty { null }
                require(normalizedAuthUserId == null || normalizedAuthUserId.matches(
                    Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-8][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}")
                )) { "Auth User ID অবশ্যই বৈধ UUID হতে হবে।" }
                require(markup.isBlank() || (markupValue != null && markupValue >= BigDecimal.ZERO)) {
                    "রিসেলার মার্কআপ সঠিক নয়।"
                }
                mutable.value = mutable.value.copy(saving = true, error = null, message = null)
                repo.save(
                    ResellerProfile(
                        id = id, displayName = name.trim(), phone = phone.trim(),
                        whatsapp = whatsapp.trim(), email = email.trim(), address = address.trim(),
                        status = status, adminNotes = notes.trim(), markupPercent = markupValue,
                        authUserId = normalizedAuthUserId
                    )
                )
                val refreshed = repo.load()
                mutable.value = mutable.value.copy(
                    saving = false, profiles = refreshed, message = "রিসেলার প্রোফাইল সংরক্ষণ হয়েছে।"
                )
            } catch (error: Throwable) {
                mutable.value = mutable.value.copy(
                    saving = false, error = error.message ?: "সংরক্ষণ হয়নি।"
                )
            }
        }
    }

    fun changeStatus(profile: ResellerProfile, status: String) =
        save(
            profile.id, profile.displayName, profile.phone, profile.whatsapp, profile.email,
            profile.address, status, profile.adminNotes,
            profile.markupPercent?.toPlainString().orEmpty(), profile.authUserId.orEmpty()
        )
}
