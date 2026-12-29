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
import com.mmbazaar.admin.core.security.AdminPrincipal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Auth entry screen. Business-sector routes remain guarded by the current
 * fail-closed client policy and authoritative Supabase RLS.
 */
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

        if (sessionCoordinator == null) {
            renderConfigurationMissing()
        } else {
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
        window.statusBarColor = Color.rgb(15, 23, 42)
        window.navigationBarColor = Color.rgb(15, 23, 42)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(246, 248, 251))
            setPadding(dp(24), dp(32), dp(24), dp(24))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
        applySystemBarInsets(content)

        content.addView(
            TextView(this).apply {
                text = "MM BAZAAR"
                textSize = 13f
                letterSpacing = 0.16f
                setTextColor(Color.rgb(71, 85, 105))
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            },
            matchWidthWrapHeight()
        )
        content.addView(
            TextView(this).apply {
                text = "Admin"
                textSize = 34f
                setTextColor(Color.rgb(15, 23, 42))
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(4))
            },
            matchWidthWrapHeight()
        )
        content.addView(
            TextView(this).apply {
                text = "নিরাপদ ব্যবসা ব্যবস্থাপনার কেন্দ্র"
                textSize = 16f
                setTextColor(Color.rgb(71, 85, 105))
            },
            matchWidthWrapHeight()
        )

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBackground(Color.WHITE, dp(18))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        card.addView(
            TextView(this).apply {
                text = "নিরাপদ সাইন ইন"
                textSize = 19f
                setTextColor(Color.rgb(15, 23, 42))
                typeface = Typeface.DEFAULT_BOLD
            },
            matchWidthWrapHeight()
        )
        statusText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(71, 85, 105))
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(0, dp(10), 0, dp(14))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        card.addView(statusText, matchWidthWrapHeight())

        emailInput = EditText(this).apply {
            hint = "ইমেইল"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            isSingleLine = true
        }
        card.addView(emailInput, fieldParams())
        passwordInput = EditText(this).apply {
            hint = "পাসওয়ার্ড"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            isSingleLine = true
        }
        card.addView(passwordInput, fieldParams())

        signInButton = Button(this).apply {
            text = "সাইন ইন"
            isAllCaps = false
            setOnClickListener { submitSignIn() }
        }
        card.addView(signInButton, buttonParams())
        signOutButton = Button(this).apply {
            text = "সাইন আউট"
            isAllCaps = false
            visibility = View.GONE
            setOnClickListener { submitSignOut() }
        }
        card.addView(signOutButton, buttonParams())

        content.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(28) }
        )
        content.addView(
            TextView(this).apply {
                text = "পরিচয় যাচাইয়ের পর অনুমোদিত ব্যবসার সেক্টর নির্বাচন করুন।"
                textSize = 13f
                setTextColor(Color.rgb(100, 116, 139))
                gravity = Gravity.START
                setPadding(0, dp(20), 0, 0)
            },
            matchWidthWrapHeight()
        )
        setContentView(scroll)
    }

    private fun submitSignIn() {
        val coordinator = sessionCoordinator ?: return
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString().orEmpty()
        if (email.isBlank() || password.isEmpty()) {
            statusText.text = "ইমেইল ও পাসওয়ার্ড লিখুন।"
            return
        }
        render(AdminSessionState.Resolving)
        activityScope.launch {
            val state = coordinator.signIn(email, password)
            runOnUiThread {
                passwordInput.setText("")
                render(state)
            }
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
        statusText.text =
            "Supabase configuration পাওয়া যায়নি। MMBAZAAR_SUPABASE_URL এবং MMBAZAAR_SUPABASE_PUBLISHABLE_KEY Gradle property বা environment variable হিসেবে দিতে হবে।"
        emailInput.visibility = View.GONE
        passwordInput.visibility = View.GONE
        signInButton.visibility = View.GONE
        signOutButton.visibility = View.GONE
    }

    private fun render(state: AdminSessionState) {
        when (state) {
            AdminSessionState.SignedOut -> {
                statusText.text = "Unblocked Admin account দিয়ে সাইন ইন করুন। Staff login বর্তমানে backend staff self-read RLS policy না থাকায় বন্ধ আছে।"
                showLoginControls()
            }
            AdminSessionState.Resolving -> {
                statusText.text = "সেশন ও পরিচয় যাচাই হচ্ছে…"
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
                    statusText.text =
                        "পরিচয় যাচাই হয়েছে, কিন্তু এই account-এর জন্য কোনো অনুমোদিত workspace route নেই।"
                    emailInput.visibility = View.GONE
                    passwordInput.visibility = View.GONE
                    signInButton.visibility = View.GONE
                    signOutButton.visibility = View.VISIBLE
                    signOutButton.isEnabled = true
                }
            }
            is AdminSessionState.AccessDenied -> {
                statusText.text = "এই account-এর Admin access অনুমোদিত নয়।"
                showLoginControls()
            }
            AdminSessionState.Failed -> {
                statusText.text = "সাইন ইন বা session যাচাই সম্পন্ন হয়নি। সংযোগ ও account status পরীক্ষা করে আবার চেষ্টা করুন।"
                showLoginControls()
            }
        }
    }

    private fun showLoginControls() {
        emailInput.visibility = View.VISIBLE
        passwordInput.visibility = View.VISIBLE
        signInButton.visibility = View.VISIBLE
        signOutButton.visibility = View.GONE
        setActionsEnabled(true)
    }

    private fun setActionsEnabled(enabled: Boolean) {
        emailInput.isEnabled = enabled
        passwordInput.isEnabled = enabled
        signInButton.isEnabled = enabled
        signOutButton.isEnabled = enabled
    }

    private fun fieldParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(10) }

    private fun buttonParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun applySystemBarInsets(view: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            view.setOnApplyWindowInsetsListener { target, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                target.setPadding(dp(24), bars.top + dp(32), dp(24), bars.bottom + dp(24))
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            @Suppress("DEPRECATION")
            view.setOnApplyWindowInsetsListener { target, insets ->
                target.setPadding(
                    dp(24),
                    insets.systemWindowInsetTop + dp(32),
                    dp(24),
                    insets.systemWindowInsetBottom + dp(24)
                )
                insets
            }
        }
    }

    private fun roundedBackground(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    private fun matchWidthWrapHeight() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
