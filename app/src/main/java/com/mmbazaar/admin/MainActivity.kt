package com.mmbazaar.admin

import android.app.Activity
import android.content.ActivityNotFoundException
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
import android.view.WindowInsetsController
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.feature.ownbusiness.products.data.OwnProductImageContentReader
import com.mmbazaar.admin.shell.BusinessShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Sign-in entry. After identity is verified the Own Business pages open, filtered
 * by role. Server-side RLS/RPC authorization remains authoritative.
 */
class MainActivity : Activity() {

    private companion object {
        const val PICK_IMAGE_REQUEST = 41
    }

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionCoordinator: com.mmbazaar.admin.core.auth.AdminSessionCoordinator? = null

    private var businessShell: BusinessShell? = null
    private var backCallback: Any? = null
    private lateinit var loginRoot: View

    private lateinit var statusText: TextView
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var signInButton: Button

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
        businessShell?.dispose()
        activityScope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = Color.rgb(15, 23, 42)
        window.navigationBarColor = Color.rgb(15, 23, 42)
        // Android 15+ draws edge to edge over the light background, so use dark bar icons.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val lightBars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(lightBars, lightBars)
        }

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

        content.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(28) }
        )
        content.addView(
            TextView(this).apply {
                text = "শুধু অনুমোদিত Admin ও Staff-এর জন্য।"
                textSize = 13f
                setTextColor(Color.rgb(100, 116, 139))
                gravity = Gravity.START
                setPadding(0, dp(20), 0, 0)
            },
            matchWidthWrapHeight()
        )
        loginRoot = scroll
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
    }

    private fun render(state: AdminSessionState) {
        if (state !is AdminSessionState.Authenticated) showLoginScreen()
        when (state) {
            AdminSessionState.SignedOut -> {
                statusText.text = "আপনার Admin বা অনুমোদিত Staff account দিয়ে সাইন ইন করুন।"
                showLoginControls()
            }
            AdminSessionState.Resolving -> {
                statusText.text = "সেশন ও পরিচয় যাচাই হচ্ছে…"
                setActionsEnabled(false)
            }
            is AdminSessionState.Authenticated -> showBusiness(state.principal)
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

    private fun showBusiness(principal: AdminPrincipal) {
        val app = application as AdminApplication
        val session = app.openBusinessSession(principal) ?: return
        businessShell?.dispose()
        businessShell = BusinessShell(
            activity = this,
            session = session,
            onPickImage = ::pickImage,
            onSignOut = ::submitSignOut,
            onPageChanged = ::interceptBack
        ).also { it.showMenu() }
    }

    /** Signing out, or losing access, closes every business page and its state. */
    private fun showLoginScreen() {
        val shell = businessShell ?: return
        shell.dispose()
        businessShell = null
        interceptBack(false)
        (application as AdminApplication).closeBusinessSession()
        setContentView(loginRoot)
        loginRoot.requestApplyInsets()
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/*")
        try {
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "ছবি বাছাই করার অ্যাপ পাওয়া যায়নি।", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Framework Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_IMAGE_REQUEST || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val session = (application as AdminApplication).businessSession ?: return
        val reader = OwnProductImageContentReader(applicationContext.contentResolver)
        activityScope.launch {
            try {
                val jpeg = reader.readJpeg(uri)
                runOnUiThread { session.products.uploadImage(jpeg) }
            } catch (failure: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this@MainActivity,
                        failure.message ?: "ছবিটি পড়া যায়নি।",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    /** Back returns from a page to the menu (API 33+ callback, older onBackPressed). */
    private fun interceptBack(pageOpen: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val registered = backCallback as OnBackInvokedCallback?
        if (pageOpen && registered == null) {
            val callback = OnBackInvokedCallback { businessShell?.showMenu() }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback
            )
            backCallback = callback
        } else if (!pageOpen && registered != null) {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(registered)
            backCallback = null
        }
    }

    @Deprecated("Used below API 33 only")
    override fun onBackPressed() {
        val shell = businessShell
        if (shell?.openPage != null) {
            shell.showMenu()
            return
        }
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }

    private fun showLoginControls() {
        emailInput.visibility = View.VISIBLE
        passwordInput.visibility = View.VISIBLE
        signInButton.visibility = View.VISIBLE
        setActionsEnabled(true)
    }

    private fun setActionsEnabled(enabled: Boolean) {
        emailInput.isEnabled = enabled
        passwordInput.isEnabled = enabled
        signInButton.isEnabled = enabled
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
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.ime()
                )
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
