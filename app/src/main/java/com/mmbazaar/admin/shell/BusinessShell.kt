package com.mmbazaar.admin.shell

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnInventoryView
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrdersView
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductCatalogView
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductDraft
import com.mmbazaar.admin.feature.ownbusiness.purchases.presentation.OwnPurchaseView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Menu and page host for a signed-in identity. */
class BusinessShell(
    private val activity: Activity,
    private val session: BusinessSession,
    private val onPickImage: () -> Unit,
    private val onSignOut: () -> Unit,
    private val onPageChanged: (pageOpen: Boolean) -> Unit
) {
    private var viewScope: CoroutineScope? = null

    var openPage: BusinessPage? = null
        private set

    fun showMenu() {
        leavePage()
        val menu = column().apply { setPadding(dp(24), dp(24), dp(24), dp(24)) }
        menu.addView(label("MM BAZAAR Admin", 26f, true))
        val pages = BusinessPage.visibleTo(session.principal)
        menu.addView(
            label(
                if (pages.isEmpty()) "আপনার ভূমিকার জন্য এখনো কোনো পাতা নেই।" else "নিজস্ব ব্যবসা",
                15f
            )
        )
        pages.forEach { page -> menu.addView(button(page.title) { open(page) }, spaced()) }
        menu.addView(button("সাইন আউট", onSignOut), spaced())
        show(ScrollView(activity).apply { addView(menu) })
        onPageChanged(false)
    }

    fun open(page: BusinessPage) {
        if (page !in BusinessPage.visibleTo(session.principal)) return
        leavePage()
        openPage = page
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        viewScope = scope
        val host = column()
        host.addView(button("← মেনু") { showMenu() })
        host.addView(
            pageView(page, scope),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )
        show(host)
        onPageChanged(true)
    }

    fun dispose() = leavePage()

    private fun leavePage() {
        viewScope?.cancel()
        viewScope = null
        openPage = null
    }

    private fun pageView(page: BusinessPage, scope: CoroutineScope): View = when (page) {
        BusinessPage.PRODUCTS -> productsView(scope)
        BusinessPage.INVENTORY -> inventoryView(scope)
        BusinessPage.PURCHASES -> purchasesView(scope)
        BusinessPage.ORDERS -> ordersView(scope)
    }

    private fun productsView(scope: CoroutineScope): View {
        val controller = session.products
        fun find(id: String) = controller.state.value.products.firstOrNull { it.id == id }
        val view = OwnProductCatalogView(activity, object : OwnProductCatalogView.Actions {
            override fun onReload() = controller.load()
            override fun onSearch(query: String) = controller.search(query)
            override fun onCreate() = controller.createNew()
            override fun onEdit(productId: String) {
                find(productId)?.let(controller::edit)
            }
            override fun onSetActive(productId: String, active: Boolean) {
                find(productId)?.let { controller.setActive(it, active) }
            }
            override fun onDraftChanged(draft: OwnProductDraft) = controller.updateDraft(draft)
            override fun onSelectImage() = onPickImage()
            override fun onSave() = controller.save()
            override fun onCancel() = controller.cancelEdit()
        })
        controller.search("")
        scope.render(controller.state, view::render)
        controller.load()
        return view
    }

    private fun inventoryView(scope: CoroutineScope): View {
        val controller = session.inventory
        val view = OwnInventoryView(activity, object : OwnInventoryView.Actions {
            override fun onReload() = controller.load()
            override fun onSearch(query: String) = controller.search(query)
            override fun onAdjustStock(productId: String, delta: String, reason: String) =
                controller.adjustStock(productId, delta, reason)
        })
        controller.search("")
        scope.render(controller.state, view::render)
        controller.load()
        return view
    }

    private fun purchasesView(scope: CoroutineScope): View {
        val controller = session.purchases
        val view = OwnPurchaseView(activity, object : OwnPurchaseView.Actions {
            override fun onReload() = controller.load()
            override fun onSearch(query: String) = controller.search(query)
            override fun onRecordPurchase(
                productId: String, quantity: String, unitCost: String,
                vendorName: String, invoiceRef: String, note: String
            ) = controller.recordPurchase(
                productId, quantity, unitCost, vendorName, invoiceRef, note
            )
        })
        controller.search("")
        scope.render(controller.state, view::render)
        controller.load()
        return view
    }

    private fun ordersView(scope: CoroutineScope): View {
        val controller = session.orders
        val view = OwnOrdersView(activity, object : OwnOrdersView.Actions {
            override fun onReload() = controller.load()
            override fun onSearch(query: String) = controller.search(query)
            override fun onStatusFilter(status: String) = controller.filterStatus(status)
        })
        controller.search("")
        scope.render(controller.state, view::render)
        controller.load()
        return view
    }

    private fun <T> CoroutineScope.render(state: Flow<T>, render: (T) -> Unit) {
        launch { state.collect { render(it) } }
    }

    private fun show(view: View) {
        val frame = column().apply {
            setBackgroundColor(Color.rgb(246, 248, 251))
            addView(
                view,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        applyWindowInsets(frame)
        activity.setContentView(frame)
        frame.requestApplyInsets()
    }

    /** Keeps content clear of the system bars and the keyboard. */
    private fun applyWindowInsets(view: View) {
        view.setOnApplyWindowInsetsListener { target, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val area = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.ime()
                )
                target.setPadding(area.left, area.top, area.right, area.bottom)
            } else {
                @Suppress("DEPRECATION")
                target.setPadding(
                    insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom
                )
            }
            insets
        }
    }

    private fun column() = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    private fun button(value: String, onClick: () -> Unit) = Button(activity).apply {
        text = value
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun label(value: String, size: Float, bold: Boolean = false) = TextView(activity).apply {
        text = value
        textSize = size
        setTextColor(Color.rgb(15, 23, 42))
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * activity.resources.displayMetrics.density).toInt()
}
