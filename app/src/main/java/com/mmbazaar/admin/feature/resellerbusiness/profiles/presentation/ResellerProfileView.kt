package com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.widget.*
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfile
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfilesState
import java.util.Locale

class ResellerProfileView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun save(
            id: String, name: String, phone: String, whatsapp: String, email: String,
            address: String, status: String, notes: String, markup: String, authUserId: String
        )
        fun changeStatus(profile: ResellerProfile, status: String)
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val statusText = TextView(context).apply { textSize = 13f }
    private val fields = mutableListOf<EditText>()
    private val status = Spinner(context)
    private val search = EditText(context).apply {
        hint = "নাম, ফোন, WhatsApp বা ইমেইল দিয়ে খুঁজুন"
        setSingleLine(true)
    }
    private var selectedId = ""
    private var profiles: List<ResellerProfile> = emptyList()
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val statusKeys = listOf("pending", "approved", "active", "suspended", "rejected")

    init {
        setFillViewport(true)
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার প্রোফাইল ও অনুমোদন"
            textSize = 21f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(statusText)
        listOf(
            "রিসেলারের নাম", "ফোন নম্বর", "WhatsApp নম্বর", "ইমেইল",
            "ঠিকানা", "Reseller Markup % (per-reseller policy)", "Admin Note", "Auth User ID (UUID)"
        ).forEachIndexed { index, hint ->
            body.addView(label(hint))
            fields += EditText(context).apply {
                this.hint = hint
                if (hint == "ঠিকানা" || hint == "Admin Note") minLines = 2
                if (index == 5) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            }
            body.addView(fields.last())
        }
        status.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("Pending", "Approved", "Active", "Suspended", "Rejected")
        )
        body.addView(label("Approval Status"))
        body.addView(status)
        body.addView(Button(context).apply {
            text = "প্রোফাইল সংরক্ষণ"; isAllCaps = false
            setOnClickListener {
                val values = fields.map { it.text.toString() }
                actions.save(
                    selectedId, values[0], values[1], values[2], values[3], values[4],
                    statusKeys[status.selectedItemPosition], values[6], values[5], values[7]
                )
            }
        })
        body.addView(Button(context).apply {
            text = "নতুন রিসেলার / ফর্ম পরিষ্কার"; isAllCaps = false
            setOnClickListener { clearForm() }
        })
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false; setOnClickListener { actions.reload() }
        })
        body.addView(label("রিসেলার তালিকা · সম্পাদনার জন্য কার্ডে চাপ দিন"))
        body.addView(search)
        search.addTextChangedListener(ProfileTextWatcher { renderProfiles() })
        body.addView(list)
    }

    fun render(state: ResellerProfilesState) {
        profiles = state.profiles
        statusText.text = when {
            state.loading -> "লোড হচ্ছে…"
            state.saving -> "সংরক্ষণ হচ্ছে…"
            state.error != null -> state.error
            else -> state.message.orEmpty()
        }
        renderProfiles()
    }

    private fun renderProfiles() {
        list.removeAllViews()
        val query = search.text.toString().trim()
        val filtered = profiles.filter { profile ->
            query.isBlank() || listOf(
                profile.displayName, profile.businessName, profile.websiteUrl, profile.phone, profile.whatsapp, profile.email, profile.status
            ).any { it.contains(query, ignoreCase = true) }
        }
        if (filtered.isEmpty()) {
            list.addView(TextView(context).apply {
                text = if (profiles.isEmpty()) "এখনও কোনো রিসেলার প্রোফাইল নেই।" else "মিল পাওয়া যায়নি।"
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(12), 0, dp(12))
            })
        }
        filtered.forEach { profile ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.WHITE)
                setOnClickListener { edit(profile) }
            }
            card.addView(TextView(context).apply {
                text = profile.displayName +
                    "\nBusiness: " + (profile.businessName.ifBlank { "Not provided" }) +
                    (if (profile.websiteUrl.isBlank()) "" else "\nWebsite: " + profile.websiteUrl) +
                    "\n" + profile.phone +
                    (if (profile.whatsapp.isNotBlank()) " · " + profile.whatsapp else "") +
                    "\n" + profile.email + "\n" + profile.address +
                    "\nStatus: " + profile.status.uppercase(Locale.ROOT) +
                    "\nPer-reseller markup: " + (profile.markupPercent?.toPlainString() ?: "Not set") + "%" +
                    "\nAuth account: " + (profile.authUserId ?: "Not linked") +
                    "\nStatus history: " + profile.history.size + " event(s)"
                textSize = 14f
                setTextColor(AdminDesignTokens.light.textPrimary)
            })
            if (profile.history.isNotEmpty()) {
                card.addView(TextView(context).apply {
                    text = profile.history.take(4).joinToString("\n") { event ->
                        (event.oldStatus?.uppercase(Locale.ROOT) ?: "NEW") + " → " +
                            event.newStatus.uppercase(Locale.ROOT) + " · " + event.changedAt +
                            (if (event.note.isBlank()) "" else "\n" + event.note)
                    }
                    textSize = 12f
                    setTextColor(AdminDesignTokens.light.textSecondary)
                    setPadding(0, dp(8), 0, dp(4))
                })
            }
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            listOf(
                "approved" to "Approve", "active" to "Activate",
                "suspended" to "Suspend", "rejected" to "Reject"
            ).forEach { (key, title) ->
                row.addView(Button(context).apply {
                    text = title; isAllCaps = false
                    setOnClickListener {
                        AlertDialog.Builder(context)
                            .setTitle("রিসেলার স্ট্যাটাস পরিবর্তন")
                            .setMessage(profile.displayName + " → " + title + "?")
                            .setNegativeButton("বাতিল", null)
                            .setPositiveButton("নিশ্চিত করুন") { _, _ -> actions.changeStatus(profile, key) }
                            .show()
                    }
                })
            }
            card.addView(row)
            list.addView(card, LayoutParams(-1, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
        }
    }

    private fun edit(profile: ResellerProfile) {
        selectedId = profile.id
        listOf(
            profile.displayName, profile.phone, profile.whatsapp, profile.email,
            profile.address, profile.markupPercent?.toPlainString().orEmpty(), profile.adminNotes,
            profile.authUserId.orEmpty()
        ).forEachIndexed { index, value -> fields[index].setText(value) }
        status.setSelection(statusKeys.indexOf(profile.status).coerceAtLeast(0))
        statusText.text = "Editing: " + profile.displayName
    }

    private fun clearForm() {
        selectedId = ""
        fields.forEach { it.text.clear() }
        status.setSelection(0)
        statusText.text = "নতুন রিসেলার প্রোফাইল তৈরি করুন।"
    }

    private fun label(value: String) = TextView(context).apply {
        text = value; textSize = 13f; setTextColor(AdminDesignTokens.light.textSecondary)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class ProfileTextWatcher(private val changed: () -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = changed()
        override fun afterTextChanged(s: android.text.Editable?) = Unit
    }
}
