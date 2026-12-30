package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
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
        window.statusBarColor = PAGE
        window.navigationBarColor = PAGE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = SoftCircleBackground()
            setPadding(dp(24), dp(18), dp(24), dp(18))
        }
        val brandCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(31, 49, 76), Color.rgb(18, 31, 52))).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(2), Color.rgb(174, 190, 211))
            }
            setPadding(dp(26), dp(28), dp(26), dp(28))
            elevation = dp(20).toFloat()
            translationZ = dp(4).toFloat()
        }
        addMmBazaarBrandHeader(
            brandCard,
            dark = true,
            brandNameColor = Color.WHITE,
            brandNameSize = 25f,
            brandNameHeavy = true,
            brandNameShadowRadiusDp = 5,
            stackedBrandName = true,
            metallicGoldBrandName = false,
            metallicSilverBrandName = true
        )
        page.addView(brandCard, LinearLayout.LayoutParams(-1, dp(136)).apply {
            bottomMargin = dp(14)
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(CARD, dp(22)).apply {
                setStroke(dp(2), Color.rgb(177, 194, 215))
            }
            setPadding(dp(20), dp(12), dp(20), dp(12))
            elevation = dp(10).toFloat()
        }
        card.addView(label("অ্যাডমিন লগইন", 23f, NAVY, true).apply {
            setPadding(0, 0, 0, dp(1))
        })
        card.addView(label("অনুমোদিত অ্যাকাউন্ট দিয়ে প্রবেশ করুন", 13f, MUTED).apply {
            setPadding(0, 0, 0, dp(3))
        })
        statusText = label("", 12f, MUTED).apply {
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(0, 0, 0, dp(1))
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
            background = rounded(Color.rgb(242, 246, 251), dp(11)).apply {
                setStroke(dp(2), Color.rgb(174, 191, 211))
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
            scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { togglePasswordVisibility() }
        }
        passwordRow.addView(passwordEyeButton, LinearLayout.LayoutParams(dp(48), dp(48)))
        card.addView(passwordRow, fieldParams())

        signInButton = Button(this).apply {
            text = "সাইন ইন"; isAllCaps = false; textSize = 15f
            setTextColor(NAVY); typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(42, 69, 105), Color.rgb(25, 47, 78), Color.rgb(16, 34, 60))).apply {
                cornerRadius = dp(13).toFloat()
                setStroke(dp(2), Color.rgb(119, 145, 177))
            }
            setOnClickListener { submitSignIn() }
        }
        card.addView(signInButton, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(3) })

        biometricButton = Button(this).apply {
            text = "⌁  ফিঙ্গারপ্রিন্ট দিয়ে প্রবেশ"; isAllCaps = false; textSize = 12f
            includeFontPadding = false
            isSingleLine = true
            gravity = Gravity.CENTER
            minHeight = dp(50)
            minWidth = 0
            setPadding(dp(8), 0, dp(8), 0)
            setTextColor(NAVY); typeface = Typeface.DEFAULT_BOLD
            background = rounded(Color.rgb(239, 245, 252), dp(13)).apply {
                setStroke(dp(2), Color.rgb(155, 177, 204))
            }
            setOnClickListener { unlockWithBiometric() }
        }
        card.addView(biometricButton, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(5) })
        updateBiometricAvailability()

        signOutButton = Button(this).apply {
            text = "সাইন আউট"; isAllCaps = false; visibility = View.GONE
            setOnClickListener { submitSignOut() }
        }
        card.addView(signOutButton)
        page.addView(card, LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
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
        setTextColor(NAVY); setHintTextColor(Color.rgb(137, 143, 153))
        setPadding(dp(13), 0, dp(13), 0)
        background = rounded(INPUT, dp(11)).apply {
            setStroke(dp(2), Color.rgb(174, 191, 211))
        }
    }

    private fun fieldLabel(value: String) = label(value, 12f, NAVY, true).apply {
        setPadding(0, dp(2), 0, dp(3))
    }

    private fun fieldParams() = LinearLayout.LayoutParams(-1, dp(44)).apply { bottomMargin = dp(5) }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(dp(1).toFloat(), dp(1).toFloat(), dp(1).toFloat(), Color.rgb(190, 194, 201))
            }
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
        val NAVY = AdminDesignTokens.dark.canvas
        val PAGE = AdminDesignTokens.light.canvas
        val CARD = AdminDesignTokens.light.surface
        val INPUT = AdminDesignTokens.light.canvas
        val GOLD_LIGHT = AdminDesignTokens.dark.brandGold
        val GOLD = AdminDesignTokens.dark.brandGold
        val GOLD_DARK = AdminDesignTokens.light.brandGold
        val MUTED = AdminDesignTokens.light.textSecondary
    }
}

 
/** Soft ivory login canvas with oversized pastel circles, arcs and subtle gold dots. */
private class SoftCircleBackground : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        canvas.drawColor(Color.rgb(242, 246, 251))
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(224, 233, 245)
        canvas.drawCircle(w * 0.02f, h * 0.12f, w * 0.48f, paint)
        paint.color = Color.rgb(218, 229, 242)
        canvas.drawCircle(w * 1.04f, h * 0.16f, w * 0.34f, paint)
        paint.color = Color.rgb(229, 235, 244)
        canvas.drawCircle(w * 0.02f, h * 0.94f, w * 0.36f, paint)
        paint.color = Color.rgb(232, 239, 247)
        canvas.drawCircle(w * 1.02f, h * 0.88f, w * 0.43f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        paint.color = Color.rgb(157, 179, 207)
        canvas.drawCircle(w * 1.03f, h * 0.15f, w * 0.43f, paint)
        paint.color = Color.rgb(193, 207, 225)
        canvas.drawCircle(w * -0.08f, h * 0.91f, w * 0.48f, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(146, 170, 201)
        val gap = 13f
        for (row in 0..4) for (col in 0..4) {
            canvas.drawCircle(w * 0.83f + col * gap, h * 0.78f + row * gap, 1.7f, paint)
        }
        for (row in 0..3) for (col in 0..3) {
            canvas.drawCircle(w * 0.08f + col * gap, h * 0.08f + row * gap, 1.5f, paint)
        }
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        paint.colorFilter = colorFilter
    }
    @Suppress("DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
