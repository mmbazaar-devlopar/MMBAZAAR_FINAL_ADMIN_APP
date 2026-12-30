package com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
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

    private val palette = AdminDesignTokens.light
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(AdminDesignTokens.Layout.space4Dp), dp(AdminDesignTokens.Layout.space3Dp),
            dp(AdminDesignTokens.Layout.space4Dp), dp(AdminDesignTokens.Layout.space6Dp))
        setBackgroundColor(palette.canvas)
    }
    private val statusText = TextView(context).apply {
        textSize = 13f
        setTextColor(palette.textSecondary)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.compactRadiusDp)
    }
    private val fields = mutableListOf<EditText>()
    private val status = Spinner(context)
    private val search = EditText(context).apply {
        hint = "নাম, ফোন, WhatsApp বা ইমেইল দিয়ে খুঁজুন"
        setSingleLine(true)
        textSize = 14f
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textTertiary)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = fieldBackground()
    }
    private var selectedId = ""
    private var profiles: List<ResellerProfile> = emptyList()
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val statusKeys = listOf("pending", "approved", "active", "suspended", "rejected")
    private lateinit var saveButton: TextView
    private lateinit var clearButton: TextView
    private lateinit var reloadButton: TextView
    private var busy = false

    init {
        setFillViewport(true)
        setBackgroundColor(palette.canvas)
        isVerticalScrollBarEnabled = false
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার প্রোফাইল ও অনুমোদন"
            textSize = 22f
            setTextColor(palette.textPrimary)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(4))
        })
        body.addView(TextView(context).apply {
            text = "রিসেলার পরিচিতি, অ্যাকাউন্ট সংযোগ এবং অনুমোদনের অবস্থা পরিচালনা করুন।"
            textSize = 13f
            setTextColor(palette.textSecondary)
            setPadding(0, 0, 0, dp(12))
        })
        body.addView(statusText, spacedParams(bottom = 16))

        body.addView(sectionTitle("প্রোফাইল তথ্য"))
        val labels = listOf(
            "রিসেলারের নাম", "ফোন নম্বর", "WhatsApp নম্বর", "ইমেইল",
            "ঠিকানা", "Reseller Markup % (per-reseller policy)", "Admin Note", "Auth User ID (UUID)"
        )
        labels.forEachIndexed { index, hint ->
            body.addView(label(hint))
            val field = EditText(context).apply {
                this.hint = hint
                textSize = 14f
                setTextColor(palette.textPrimary)
                setHintTextColor(palette.textTertiary)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = fieldBackground()
                minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
                if (hint == "ঠিকানা" || hint == "Admin Note") {
                    minLines = 2
                    gravity = Gravity.TOP or Gravity.START
                }
                if (index == 5) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                if (index == 7) inputType = InputType.TYPE_CLASS_TEXT
            }
            fields += field
            body.addView(field, spacedParams(bottom = 8))
        }

        body.addView(label("Approval Status"))
        status.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("Pending", "Approved", "Active", "Suspended", "Rejected")
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        body.addView(status, spacedParams(bottom = 12))

        saveButton = actionButton("প্রোফাইল সংরক্ষণ", primary = true) {
            val values = fields.map { it.text.toString().trim() }
            actions.save(
                selectedId, values[0], values[1], values[2], values[3], values[4],
                statusKeys[status.selectedItemPosition], values[6], values[5], values[7]
            )
        }
        body.addView(saveButton, spacedParams(bottom = 8))
        clearButton = actionButton("নতুন রিসেলার / ফর্ম পরিষ্কার", primary = false) { clearForm() }
        body.addView(clearButton, spacedParams(bottom = 8))
        reloadButton = actionButton("রিফ্রেশ", primary = false) { actions.reload() }
        body.addView(reloadButton, spacedParams(bottom = 20))

        body.addView(sectionTitle("রিসেলার তালিকা"))
        body.addView(TextView(context).apply {
            text = "কার্ড নির্বাচন করলে প্রোফাইল সম্পাদনার জন্য ফর্মে আসবে।"
            textSize = 12f
            setTextColor(palette.textSecondary)
            setPadding(0, 0, 0, dp(8))
        })
        body.addView(search, spacedParams(bottom = 12))
        search.addTextChangedListener(ProfileTextWatcher { renderProfiles() })
        body.addView(list)
    }

    fun render(state: ResellerProfilesState) {
        profiles = state.profiles
        busy = state.loading || state.saving
        statusText.text = when {
            state.loading -> "রিসেলার প্রোফাইল লোড হচ্ছে…"
            state.saving -> "প্রোফাইল পরিবর্তন সংরক্ষণ হচ্ছে…"
            state.error != null -> "সমস্যা: " + state.error
            else -> state.message.orEmpty()
        }
        statusText.setTextColor(if (state.error != null) AdminDesignTokens.Status.error else palette.textSecondary)
        setActionEnabled(saveButton, !busy)
        setActionEnabled(clearButton, !busy)
        setActionEnabled(reloadButton, !busy)
        renderProfiles()
    }

    private fun renderProfiles() {
        list.removeAllViews()
        val query = search.text.toString().trim()
        val filtered = profiles.filter { profile ->
            query.isBlank() || listOf(
                profile.displayName, profile.businessName, profile.websiteUrl,
                profile.phone, profile.whatsapp, profile.email, profile.status
            ).any { it.contains(query, ignoreCase = true) }
        }
        if (filtered.isEmpty()) {
            list.addView(TextView(context).apply {
                text = if (profiles.isEmpty()) "এখনও কোনো রিসেলার প্রোফাইল নেই। নতুন প্রোফাইল তৈরি করে শুরু করুন।"
                    else "এই অনুসন্ধানের সঙ্গে মেলে এমন কোনো রিসেলার পাওয়া যায়নি।"
                textSize = 13f
                setTextColor(palette.textSecondary)
                setPadding(dp(16), dp(18), dp(16), dp(18))
                background = surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.cardRadiusDp)
            }, spacedParams(bottom = 8))
        }
        filtered.forEach { profile ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(12))
                background = surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.cardRadiusDp)
                elevation = dp(1).toFloat()
                isClickable = true
                isFocusable = true
                setOnClickListener { edit(profile) }
            }
            card.addView(TextView(context).apply {
                text = profile.displayName
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.textPrimary)
            })
            val details = buildString {
                append("Business: ").append(profile.businessName.ifBlank { "Not provided" })
                if (profile.websiteUrl.isNotBlank()) append("\nWebsite: ").append(profile.websiteUrl)
                append("\n").append(profile.phone)
                if (profile.whatsapp.isNotBlank()) append("  •  ").append(profile.whatsapp)
                if (profile.email.isNotBlank()) append("\n").append(profile.email)
                if (profile.address.isNotBlank()) append("\n").append(profile.address)
                append("\nPer-reseller markup: ").append(profile.markupPercent?.toPlainString() ?: "Not set").append("%")
                append("\nAuth account: ").append(if (profile.authUserId == null) "Not linked" else "Linked")
            }
            card.addView(TextView(context).apply {
                text = details
                textSize = 13f
                setTextColor(palette.textSecondary)
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(6), 0, dp(8))
            })
            val statusLabel = TextView(context).apply {
                text = "STATUS  •  " + profile.status.uppercase(Locale.ROOT)
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(statusColor(profile.status))
                setPadding(0, 0, 0, dp(8))
            }
            card.addView(statusLabel)
            if (profile.history.isNotEmpty()) {
                card.addView(TextView(context).apply {
                    text = "Status history\n" + profile.history.take(4).joinToString("\n") { event ->
                        (event.oldStatus?.uppercase(Locale.ROOT) ?: "NEW") + " → " +
                            event.newStatus.uppercase(Locale.ROOT) + "  •  " + event.changedAt +
                            (if (event.note.isBlank()) "" else "\n" + event.note)
                    }
                    textSize = 12f
                    setTextColor(palette.textTertiary)
                    setPadding(0, dp(4), 0, dp(10))
                })
            }
            card.addView(actionButton("প্রোফাইল সম্পাদনা", primary = false) { edit(profile) })
            val actionsRow = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, 0)
            }
            val firstRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            val secondRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            listOf(
                Triple("approved", "Approve", firstRow),
                Triple("active", "Activate", firstRow),
                Triple("suspended", "Suspend", secondRow),
                Triple("rejected", "Reject", secondRow)
            ).forEach { (key, title, row) ->
                val action = actionButton(title, primary = false) {
                    confirmStatusChange(profile, key, title)
                }
                row.addView(action, LinearLayout.LayoutParams(0, dp(AdminDesignTokens.Layout.touchTargetMinDp), 1f).apply {
                    marginEnd = dp(6)
                })
            }
            actionsRow.addView(firstRow)
            actionsRow.addView(secondRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            card.addView(actionsRow)
            list.addView(card, spacedParams(bottom = 10))
        }
    }

    private fun confirmStatusChange(profile: ResellerProfile, nextStatus: String, title: String) {
        val dialog = AlertDialog.Builder(context)
            .setTitle("রিসেলার স্ট্যাটাস পরিবর্তন")
            .setMessage(profile.displayName + " → " + title + "?")
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ -> actions.changeStatus(profile, nextStatus) }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(palette.reseller)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(palette.textSecondary)
        }
        dialog.show()
    }

    private fun edit(profile: ResellerProfile) {
        selectedId = profile.id
        listOf(
            profile.displayName, profile.phone, profile.whatsapp, profile.email,
            profile.address, profile.markupPercent?.toPlainString().orEmpty(), profile.adminNotes,
            profile.authUserId.orEmpty()
        ).forEachIndexed { index, value -> fields[index].setText(value) }
        status.setSelection(statusKeys.indexOf(profile.status).coerceAtLeast(0))
        statusText.text = "সম্পাদনা: " + profile.displayName
        statusText.setTextColor(palette.textSecondary)
        smoothScrollTo(0, 0)
    }

    private fun clearForm() {
        selectedId = ""
        fields.forEach { it.text.clear() }
        status.setSelection(0)
        statusText.text = "নতুন রিসেলার প্রোফাইল তৈরি করুন।"
        statusText.setTextColor(palette.textSecondary)
    }

    private fun sectionTitle(value: String) = TextView(context).apply {
        text = value
        textSize = 15f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(palette.textPrimary)
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun label(value: String) = TextView(context).apply {
        text = value
        textSize = 12f
        setTextColor(palette.textSecondary)
        setPadding(0, 0, 0, dp(5))
    }

    private fun actionButton(value: String, primary: Boolean, onClick: () -> Unit) =
        TextView(context).apply {
            text = value
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setTextColor(if (primary) palette.onBrand else palette.reseller)
            background = surfaceBackground(
                if (primary) palette.brandAction else palette.surface,
                if (primary) palette.brandAction else palette.borderStrong,
                AdminDesignTokens.Layout.fieldRadiusDp
            )
            contentDescription = value
            setOnClickListener { if (isEnabled) onClick() }
        }

    private fun setActionEnabled(view: TextView, enabled: Boolean) {
        view.isEnabled = enabled
        view.alpha = if (enabled) 1f else 0.55f
    }

    private fun statusColor(value: String): Int = when (value.lowercase(Locale.ROOT)) {
        "approved", "active" -> AdminDesignTokens.Status.success
        "pending" -> AdminDesignTokens.Status.warning
        "suspended", "rejected" -> AdminDesignTokens.Status.error
        else -> AdminDesignTokens.Status.neutral
    }

    private fun fieldBackground() =
        surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.fieldRadiusDp)

    private fun surfaceBackground(color: Int, stroke: Int, radiusDp: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun spacedParams(bottom: Int = 0) =
        LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class ProfileTextWatcher(private val changed: () -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = changed()
        override fun afterTextChanged(s: android.text.Editable?) = Unit
    }
}
