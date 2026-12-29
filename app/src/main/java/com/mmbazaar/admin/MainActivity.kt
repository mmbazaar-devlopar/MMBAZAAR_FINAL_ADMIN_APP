package com.mmbazaar.admin

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Compact sign-in with password visibility and biometric session unlock. */
class MainActivity : FragmentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionCoordinator: com.mmbazaar.admin.core.auth.AdminSessionCoordinator? = null
    private var workspaceOpened = false
    private var passwordVisible = false
    private lateinit var statusText: TextView
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var passwordEyeButton: ImageButton
    private lateinit var signInButton: Button
    private lateinit var biometricButton: Button
    private lateinit var signOutButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionCoordinator = (application as AdminApplication).authRuntime?.sessionCoordinator
        buildScreen()
        if (sessionCoordinator == null) renderConfigurationMissing()
        else render(AdminSessionState.SignedOut)
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = NAVY
        window.navigationBarColor = NAVY
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(NAVY, Color.rgb(20, 48, 75), Color.rgb(13, 33, 53)))
            setPadding(dp(24), dp(18), dp(24), dp(18))
        }
        val brandAlignment = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(22), 0, 0, 0)
        }
        addMmBazaarBrandHeader(brandAlignment, dark = true)
        page.addView(brandAlignment, LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(22))
            setPadding(dp(22), dp(20), dp(22), dp(20))
            elevation = dp(5).toFloat()
        }
        card.addView(label("অ্যাডমিন লগইন", 23f, NAVY, true).apply {
            setPadding(0, 0, 0, dp(5))
        })
        card.addView(label("অনুমোদিত অ্যাকাউন্ট দিয়ে প্রবেশ করুন", 13f, MUTED).apply {
            setPadding(0, 0, 0, dp(12))
        })
        statusText = label("", 12f, MUTED).apply {
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(0, 0, 0, dp(7))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        card.addView(statusText)
        card.addView(fieldLabel("ইমেইল"))
        emailInput = input("আপনার ইমেইল ঠিকানা", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        card.addView(emailInput, fieldParams())
        card.addView(fieldLabel("পাসওয়ার্ড"))

        val passwordRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(247, 249, 252), dp(11)).apply {
                setStroke(dp(1), Color.rgb(226, 232, 240))
            }
        }
        passwordInput = input("আপনার পাসওয়ার্ড", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD).apply {
            background = null
            setPadding(dp(13), 0, dp(5), 0)
            transformationMethod = PasswordTransformationMethod.getInstance()
        }
        passwordRow.addView(passwordInput, LinearLayout.LayoutParams(0, -1, 1f))
        passwordEyeButton = ImageButton(this).apply {
            setImageResource(R.drawable.ic_password_eye_off)
            contentDescription = "পাসওয়ার্ড দেখান"
            background = rounded(Color.TRANSPARENT, dp(10))
            scaleType = ImageButton.ScaleType.CENTER_INSIDE
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { togglePasswordVisibility() }
        }
        passwordRow.addView(passwordEyeButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        card.addView(passwordRow, fieldParams())

        signInButton = Button(this).apply {
            text = "সাইন ইন"; isAllCaps = false; textSize = 15f
            setTextColor(NAVY); typeface = Typeface.DEFAULT_BOLD
            background = rounded(MINT, dp(13))
            setOnClickListener { submitSignIn() }
        }
        card.addView(signInButton, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(5) })

        biometricButton = Button(this).apply {
            text = "⌁  ফিঙ্গারপ্রিন্ট দিয়ে প্রবেশ"; isAllCaps = false; textSize = 13f
            setTextColor(NAVY); typeface = Typeface.DEFAULT_BOLD
            background = rounded(Color.rgb(237, 244, 249), dp(13))
            setOnClickListener { unlockWithBiometric() }
        }
        card.addView(biometricButton, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(9) })
        updateBiometricAvailability()

        signOutButton = Button(this).apply {
            text = "সাইন আউট"; isAllCaps = false; visibility = View.GONE
            setOnClickListener { submitSignOut() }
        }
        card.addView(signOutButton)
        page.addView(card, LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(30)
        })
        applyInsets(page)
        setContentView(page)
    }

    private fun togglePasswordVisibility() {
        val cursor = passwordInput.selectionStart.coerceAtLeast(0)
        passwordVisible = !passwordVisible
        passwordInput.transformationMethod = if (passwordVisible)
            HideReturnsTransformationMethod.getInstance()
        else PasswordTransformationMethod.getInstance()
        passwordInput.setSelection(cursor.coerceAtMost(passwordInput.text?.length ?: 0))
        passwordEyeButton.setImageResource(
            if (passwordVisible) R.drawable.ic_password_eye else R.drawable.ic_password_eye_off
        )
        passwordEyeButton.contentDescription =
            if (passwordVisible) "পাসওয়ার্ড লুকান" else "পাসওয়ার্ড দেখান"
    }

    private fun updateBiometricAvailability() {
        val result = BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        biometricButton.isEnabled = result == BiometricManager.BIOMETRIC_SUCCESS
        biometricButton.alpha = if (biometricButton.isEnabled) 1f else .55f
        if (!biometricButton.isEnabled) {
            biometricButton.text = "ফিঙ্গারপ্রিন্ট সেটআপ করে নিন"
            biometricButton.contentDescription = "ডিভাইসে ফিঙ্গারপ্রিন্ট সেটআপ প্রয়োজন"
        }
    }

    private fun unlockWithBiometric() {
        val coordinator = sessionCoordinator ?: return
        val availability = BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            statusText.text = "এই ডিভাইসে ফিঙ্গারপ্রিন্ট প্রস্তুত নেই। পাসওয়ার্ড দিয়ে প্রবেশ করুন।"
            updateBiometricAvailability()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                statusText.text = "ফিঙ্গারপ্রিন্ট যাচাই হয়েছে। সেশন খোঁজা হচ্ছে…"
                activityScope.launch {
                    val state = coordinator.restoreSession()
                    runOnUiThread {
                        if (state == AdminSessionState.SignedOut || state == AdminSessionState.Failed) {
                            statusText.text = "সংরক্ষিত Admin সেশন পাওয়া যায়নি। পাসওয়ার্ড দিয়ে প্রবেশ করুন।"
                            showLoginControls()
                        } else render(state)
                    }
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                statusText.text = "ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন হয়নি। পাসওয়ার্ড দিয়ে প্রবেশ করতে পারেন।"
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                statusText.text = "ফিঙ্গারপ্রিন্ট মেলেনি। আবার চেষ্টা করুন।"
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("MM BAZAAR Admin Unlock")
            .setSubtitle("ফিঙ্গারপ্রিন্ট দিয়ে আপনার সংরক্ষিত Admin সেশন খুলুন")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("পাসওয়ার্ড ব্যবহার করুন")
            .build()
        prompt.authenticate(info)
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
            runOnUiThread {
                passwordInput.setText("")
                passwordVisible = false
                passwordInput.transformationMethod = PasswordTransformationMethod.getInstance()
                passwordEyeButton.setImageResource(R.drawable.ic_password_eye_off)
                passwordEyeButton.contentDescription = "পাসওয়ার্ড দেখান"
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
        statusText.text = "নিরাপদ build configuration পাওয়া যায়নি।"
        emailInput.visibility = View.GONE; passwordInput.visibility = View.GONE
        signInButton.visibility = View.GONE; biometricButton.visibility = View.GONE
        signOutButton.visibility = View.GONE
    }

    private fun render(state: AdminSessionState) {
        when (state) {
            AdminSessionState.SignedOut -> {
                statusText.text = ""
                showLoginControls()
            }
            AdminSessionState.Resolving -> {
                statusText.text = "যাচাই করা হচ্ছে…"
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
                    statusText.text = "এই অ্যাকাউন্টে workspace অনুমতি নেই।"
                    emailInput.visibility = View.GONE; passwordInput.visibility = View.GONE
                    signInButton.visibility = View.GONE; biometricButton.visibility = View.GONE
                    signOutButton.visibility = View.VISIBLE
                    signOutButton.isEnabled = true
                }
            }
            is AdminSessionState.AccessDenied -> {
                statusText.text = "Admin access অনুমোদিত নয়।"
                showLoginControls()
            }
            AdminSessionState.Failed -> {
                statusText.text = "প্রবেশ করা যায়নি। আবার চেষ্টা করুন।"
                showLoginControls()
            }
        }
    }

    private fun showLoginControls() {
        emailInput.visibility = View.VISIBLE; passwordInput.visibility = View.VISIBLE
        signInButton.visibility = View.VISIBLE; biometricButton.visibility = View.VISIBLE
        signOutButton.visibility = View.GONE
        setActionsEnabled(true)
        updateBiometricAvailability()
    }

    private fun setActionsEnabled(enabled: Boolean) {
        emailInput.isEnabled = enabled; passwordInput.isEnabled = enabled
        passwordEyeButton.isEnabled = enabled
        signInButton.isEnabled = enabled
        biometricButton.isEnabled = enabled && BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        signOutButton.isEnabled = enabled
        signInButton.alpha = if (enabled) 1f else .6f
    }

    private fun input(hintText: String, type: Int) = EditText(this).apply {
        hint = hintText; inputType = type; isSingleLine = true; textSize = 14f
        setTextColor(NAVY); setHintTextColor(Color.rgb(148, 163, 184))
        setPadding(dp(13), 0, dp(13), 0)
        background = rounded(Color.rgb(247, 249, 252), dp(11)).apply {
            setStroke(dp(1), Color.rgb(226, 232, 240))
        }
    }

    private fun fieldLabel(value: String) = label(value, 12f, NAVY, true).apply {
        setPadding(0, dp(4), 0, dp(5))
    }

    private fun fieldParams() = LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(8) }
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
                target.setPadding(dp(24), bars.top + dp(18), dp(24), bars.bottom + dp(18))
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
