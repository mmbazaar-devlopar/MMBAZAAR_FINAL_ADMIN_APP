package com.mmbazaar.admin.feature.resellerbusiness.orders.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrdersState
import java.text.NumberFormat
import java.util.Locale

class ResellerOrdersView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun next()
        fun previous()
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val search = EditText(context).apply {
        hint = "অর্ডার ID, রিসেলার বা কাস্টমার ফোন"
        singleLine = true
    }
    private val status = TextView(context).apply {
        textSize = 13f
        setTextColor(Color.rgb(71, 85, 105))
    }
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val previous = Button(context).apply {
        text = "আগের পৃষ্ঠা"; isAllCaps = false
        setOnClickListener { actions.previous() }
    }
    private val next = Button(context).apply {
        text = "পরের পৃষ্ঠা"; isAllCaps = false
        setOnClickListener { actions.next() }
    }
    private val money = NumberFormat.getNumberInstance(Locale("en", "BD")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    init {
        isFillViewport = true
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার অর্ডার"
            textSize = 21f
            setTextColor(Color.rgb(15, 23, 42))
            setTypeface(typeface, 1)
        })
        body.addView(TextView(context).apply {
            text = "শুধু Reseller Business-এর আলাদা intake queue। জমা পড়া মানেই অনুমোদিত, পরিশোধিত বা ডেলিভারি সম্পন্ন নয়।"
            textSize = 13f
            setTextColor(Color.rgb(71, 85, 105))
            setPadding(0, dp(5), 0, dp(8))
        })
        body.addView(search)
        body.addView(Button(context).apply {
            text = "খুঁজুন"; isAllCaps = false
            setOnClickListener { actions.search(search.text.toString()) }
        })
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false
            setOnClickListener { actions.reload() }
        })
        body.addView(status)
        body.addView(list)
        body.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(previous, LinearLayout.LayoutParams(0, -2, 1f))
            addView(next, LinearLayout.LayoutParams(0, -2, 1f))
        })
    }

    fun render(state: ResellerOrdersState) {
        status.text = when {
            state.loading -> "অর্ডার লোড হচ্ছে…"
            state.error != null -> state.error
            else -> "মোট ${state.totalCount}টি · ${state.offset + 1}–${state.offset + state.orders.size}"
        }
        previous.isEnabled = !state.loading && state.hasPrevious
        next.isEnabled = !state.loading && state.hasNext
        list.removeAllViews()
        if (state.orders.isEmpty() && !state.loading && state.error == null) {
            list.addView(TextView(context).apply {
                text = "এখনও কোনো রিসেলার অর্ডার জমা পড়েনি।"
                setPadding(0, dp(16), 0, dp(16))
                setTextColor(Color.DKGRAY)
            })
        }
        state.orders.forEach { order ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.WHITE)
                setOnClickListener { showDetails(order) }
            }
            card.addView(TextView(context).apply {
                text = "${order.customerName} · ${order.customerPhone}\n" +
                    "রিসেলার: ${order.resellerName} · ${order.resellerPhone}\n" +
                    "পণ্য মূল্য: ৳${money.format(order.productSubtotal)}\n" +
                    "Channel: ${order.submittedVia} · Status: ${order.status.uppercase(Locale.ROOT)}\n" +
                    order.submittedAt
                textSize = 14f
                setTextColor(Color.rgb(30, 41, 59))
            })
            list.addView(card, LayoutParams(-1, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
        }
    }

    private fun showDetails(order: ResellerOrder) {
        val details = buildString {
            append("Order ID: ").append(order.id)
            append("\nStatus: ").append(order.status.uppercase(Locale.ROOT))
            append("\nChannel: ").append(order.submittedVia)
            append("\nSubmitted: ").append(order.submittedAt)
            append("\n\nReseller: ").append(order.resellerName)
            append("\nReseller phone: ").append(order.resellerPhone)
            append("\n\nCustomer: ").append(order.customerName)
            append("\nPhone: ").append(order.customerPhone)
            append("\nAddress: ").append(order.deliveryAddress)
            if (order.customerNote.isNotBlank()) append("\nNote: ").append(order.customerNote)
            append("\n\nProduct subtotal: ৳").append(money.format(order.productSubtotal))
            append("\nDelivery policy snapshot: ").append(order.deliveryChargeScopeSnapshot)
            append("\n\nProducts:")
            order.items.forEach { item ->
                append("\n• ").append(item.productTitle)
                append("\n  Qty ").append(item.quantity)
                append(" × ৳").append(money.format(item.customerPriceSnapshot))
                append(" = ৳").append(money.format(item.productSubtotalSnapshot))
                append("\n  Delivery snapshot: ৳").append(money.format(item.deliveryChargeSnapshot))
                append("\n  Base snapshot: ৳").append(money.format(item.sourceBasePriceSnapshot))
                append(" · Reseller markup: ").append(item.resellerMarkupPercentSnapshot.toPlainString()).append("%")
                append("\n  Source: ").append(item.sourceSector).append(" / ").append(item.sourceProductId)
            }
            append("\n\nএই queue-তে order status পরিবর্তন, payment বা payout posting নেই।")
        }
        AlertDialog.Builder(context)
            .setTitle("রিসেলার অর্ডারের বিবরণ")
            .setMessage(details)
            .setPositiveButton("বন্ধ", null)
            .show()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
