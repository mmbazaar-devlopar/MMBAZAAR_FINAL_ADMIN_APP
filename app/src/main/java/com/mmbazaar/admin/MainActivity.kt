package com.mmbazaar.admin

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Premium sign-in entry. Authentication and access policy remain unchanged. */
class MainActivity : Activity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionCoordinator: com.mmbazaar.admin.core.auth.AdminSessionCoordinator? = null
    private var workspaceOpened = false
    private lateinit var statusText: TextView
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var signInButton: Button
    private lateinit var signOutButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionCoordinator = (application as AdminApplication).authRuntime?.sessionCoordinator
        buildScreen()
        if (sessionCoordinator == null) renderConfigurationMissing() else {
            render(AdminSessionState.Resolving)
            activityScope.launch {
                val state = sessionCoordinator?.restoreSession() ?: AdminSessionState.Failed
                runOnUiThread { render(state) }
            }
        }
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = NAVY
        window.navigationBarColor = NAVY
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(NAVY, Color.rgb(20, 48, 75), Color.rgb(13, 33, 53)))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(root) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(26), dp(24), dp(30))
        }
        root.addView(page)

        val brandRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        brandRow.addView(TextView(this).apply {
            text = "M"; textSize = 23f; gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD; setTextColor(NAVY)
            background = GradientDrawable().apply { setColor(MINT); cornerRadius = dp(14).toFloat() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
            addView(label("MM BAZAAR", 15f, Color.WHITE, true))
            addView(label("ADMINISTRATION", 10f, Color.rgb(172, 195, 213), true))
        }
        brandRow.addView(brand)
        page.addView(brandRow)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(48), 0, dp(28))
        }
        hero.addView(label("CONTROL CENTER", 11f, MINT, true))
        hero.addView(TextView(this).apply {
            text = "আপনার ব্যবসা,\nএক জায়গায় নিয়ন্ত্রণে।"
            textSize = 32f; setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, dp(12), 0, dp(10))
        })
        hero.addView(label("নিরাপদে প্রবেশ করুন এবং আপনার অনুমোদিত workspace পরিচালনা করুন।", 14f, Color.rgb(196, 211, 224)))
        page.addView(hero)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(24))
            setPadding(dp(22), dp(24), dp(22), dp(22))
            elevation = dp(8).toFloat()
        }
        card.addView(label("স্বাগতম", 25f, NAVY, true))
        card.addView(label("আপনার Admin account দিয়ে সাইন ইন করুন", 13f, MUTED).apply {
            setPadding(0, dp(5), 0, dp(16))
        })
        statusText = label("", 13f, MUTED).apply {
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, 0, 0, dp(12))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        card.addView(statusText)
        card.addView(fieldLabel("ইমেইল ঠিকানা"))
        emailInput = input("admin@example.com", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        card.addView(emailInput, fieldParams())
        card.addView(fieldLabel("পাসওয়ার্ড"))
        passwordInput = input("আপনার পাসওয়ার্ড", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        card.addView(passwordInput, fieldParams())
        signInButton = Button(this).apply {
            text = "সাইন ইন করুন  →"; isAllCaps = false; textSize = 15f
            setTextColor(NAVY); typeface = Typeface.DEFAULT_BOLD
            background = rounded(MINT, dp(14))
            setOnClickListener { submitSignIn() }
        }
        card.addView(signInButton, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })
        signOutButton = Button(this).apply {
            text = "সাইন আউট"; isAllCaps = false; visibility = View.GONE
            setOnClickListener { submitSignOut() }
        }
        card.addView(signOutButton)
        page.addView(card)

        page.addView(label("PROTECTED ADMIN ACCESS", 10f, Color.rgb(156, 181, 201), true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, dp(6))
        })
        page.addView(label("আপনার অ্যাকাউন্টের অনুমতি অনুযায়ী ফিচার দেখানো হবে।", 12f, Color.rgb(183, 201, 216)).apply {
            gravity = Gravity.CENTER
        })
        applyInsets(page)
        setContentView(scroll)
    }

    private fun submitSignIn() {
        val coordinator = sessionCoordinator ?: return
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString().orEmpty()
        if (email.isBlank() || password.isEmpty()) {
            statusText.text = "ইমেইল ও পাসওয়ার্ড লিখুন।"
            return
        }
        render(AdminSessionState.Resolving)
        activityScope.launch {
            val state = coordinator.signIn(email, password)
            runOnUiThread { passwordInput.setText(""); render(state) }
        }
    }

    private fun submitSignOut() {
        val coordinator = sessionCoordinator ?: return
        render(AdminSessionState.Resolving)
        activityScope.launch {
            val state = coordinator.signOut()
            runOnUiThread { render(state) }
        }
    }

    private fun renderConfigurationMissing() {
        statusText.text = "Supabase configuration পাওয়া যায়নি। Admin app-এর নিরাপদ build configuration পরীক্ষা করুন।"
        emailInput.visibility = View.GONE; passwordInput.visibility = View.GONE
        signInButton.visibility = View.GONE; signOutButton.visibility = View.GONE
    }

    private fun render(state: AdminSessionState) {
        when (state) {
            AdminSessionState.SignedOut -> {
                statusText.text = "আপনার অনুমোদিত Admin account দিয়ে প্রবেশ করুন।"
                showLoginControls()
            }
            AdminSessionState.Resolving -> {
                statusText.text = "আপনার সেশন নিরাপদে যাচাই করা হচ্ছে…"
                setActionsEnabled(false)
            }
            is AdminSessionState.Authenticated -> {
                val principal = state.principal
                val canOwn = AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS) &&
                    AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)
                val canSupplier = AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS) ||
                    AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)
                if (canOwn || canSupplier) {
                    if (!workspaceOpened) {
                        workspaceOpened = true
                        startActivity(Intent(this, BusinessSectorActivity::class.java))
                        finish()
                    }
                } else {
                    statusText.text = "এই account-এর জন্য কোনো অনুমোদিত workspace route নেই।"
                    emailInput.visibility = View.GONE; passwordInput.visibility = View.GONE
                    signInButton.visibility = View.GONE; signOutButton.visibility = View.VISIBLE
                    signOutButton.isEnabled = true
                }
            }
            is AdminSessionState.AccessDenied -> {
                statusText.text = "এই account-এর Admin access অনুমোদিত নয়।"
                showLoginControls()
            }
            AdminSessionState.Failed -> {
                statusText.text = "সাইন ইন সম্পন্ন হয়নি। সংযোগ ও account status পরীক্ষা করে আবার চেষ্টা করুন।"
                showLoginControls()
            }
        }
    }

    private fun showLoginControls() {
        emailInput.visibility = View.VISIBLE; passwordInput.visibility = View.VISIBLE
        signInButton.visibility = View.VISIBLE; signOutButton.visibility = View.GONE
        setActionsEnabled(true)
    }

    private fun setActionsEnabled(enabled: Boolean) {
        emailInput.isEnabled = enabled; passwordInput.isEnabled = enabled
        signInButton.isEnabled = enabled; signOutButton.isEnabled = enabled
        signInButton.alpha = if (enabled) 1f else .6f
    }

    private fun input(hintText: String, type: Int) = EditText(this).apply {
        hint = hintText; inputType = type; isSingleLine = true; textSize = 15f
        setTextColor(NAVY); setHintTextColor(Color.rgb(148, 163, 184))
        setPadding(dp(14), 0, dp(14), 0)
        background = rounded(Color.rgb(247, 249, 252), dp(12)).apply {
            setStroke(dp(1), Color.rgb(226, 232, 240))
        }
    }

    private fun fieldLabel(value: String) = label(value, 12f, NAVY, true).apply {
        setPadding(0, dp(6), 0, dp(7))
    }

    private fun fieldParams() = LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat()
    }

    private fun applyInsets(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            view.setOnApplyWindowInsetsListener { target, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                target.setPadding(dp(24), bars.top + dp(26), dp(24), bars.bottom + dp(30))
                insets
            }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        val NAVY = Color.rgb(13, 31, 49)
        val MINT = Color.rgb(100, 231, 190)
        val MUTED = Color.rgb(100, 116, 139)
    }
}
