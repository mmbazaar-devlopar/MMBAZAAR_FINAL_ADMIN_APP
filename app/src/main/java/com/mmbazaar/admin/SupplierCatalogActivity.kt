package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogProduct
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogCsv
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportCsv
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportBatch
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportBatchDetail
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HttpsURLConnection

/** Supplier-owned catalogue. Prices and stock are read-only until approved server contracts exist. */
class SupplierCatalogActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "supplier"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val imageExecutor = Executors.newSingleThreadExecutor()
    private val imageRequestIds = AtomicInteger(0)
    private val app get() = application as AdminApplication
    private val products = mutableListOf<SupplierCatalogProduct>()
    private var suppliers: List<SupplierProfile> = emptyList()
    private var supplierNames: Map<String, String> = emptyMap()
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var supplierFilter: Spinner
    private lateinit var categoryFilter: Spinner
    private lateinit var activeFilter: Spinner
    private lateinit var stockFilter: Spinner
    private lateinit var sortFilter: Spinner
    private var query = ""
    private var selectedSupplierId: String? = null
    private var selectedCategory = ALL
    private var selectedActive = "all"
    private var selectedStock = "all"
    private var selectedSort = "recent"
    private var suppressFilters = false
    private var loading = false
    private var loadingMore = false
    private var hasMoreProducts = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS)) {
            finish()
            return
        }
        buildScreen()
        load()
    }

    override fun onDestroy() {
        scope.cancel()
        imageExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BACKGROUND)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        root.addView(SupplierBusinessNavigation.header(this, "সাপ্লায়ার পণ্য ক্যাটালগ"))
        root.addView(text("সাপ্লায়ারের পণ্য, ক্রয়মূল্য, বিক্রয়মূল্য ও সরবরাহকারীর স্টক। নিজস্ব ইনভেন্টরি থেকে সম্পূর্ণ আলাদা।", 12f, MUTED))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("রিফ্রেশ") { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("CSV এক্সপোর্ট") { shareCsv() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        val resellhatActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        resellhatActions.addView(button("ResellHat API সেটআপ") { showResellhatKeyDialog() },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(4) })
        resellhatActions.addView(button("ResellHat পণ্য Sync") { syncResellhat() },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(4) })
        root.addView(resellhatActions)
        val importActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        importActions.addView(button("CSV Import") { pickSupplierCatalogCsv() },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(4) })
        importActions.addView(button("Import Review Queue") { showImportQueue(selectedSupplierId ?: suppliers.firstOrNull()?.id.orEmpty()) },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(4); marginEnd = dp(4) })
        importActions.addView(button("CSV Template") { shareImportTemplate() },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(4) })
        root.addView(importActions)
        search = EditText(this).apply {
            hint = "পণ্যের নাম, ব্র্যান্ড, ক্যাটাগরি বা Supplier ID"
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    render()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val firstFilters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        supplierFilter = spinner()
        categoryFilter = spinner()
        firstFilters.addView(supplierFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(5) })
        firstFilters.addView(categoryFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(5) })
        root.addView(firstFilters)
        val secondFilters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        activeFilter = spinner()
        stockFilter = spinner()
        sortFilter = spinner()
        secondFilters.addView(activeFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(4) })
        secondFilters.addView(stockFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(4); marginEnd = dp(4) })
        secondFilters.addView(sortFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(4) })
        root.addView(secondFilters)
        bindFilters()
        status = text("লোড হচ্ছে…", 13f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun bindFilters() {
        supplierFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedSupplierId = suppliers.getOrNull(position - 1)?.id
                render()
            }
        }
        categoryFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedCategory = categories().getOrNull(position - 1) ?: ALL
                render()
            }
        }
        activeFilter.adapter = adapter(listOf("সব অবস্থা", "সক্রিয়", "নিষ্ক্রিয়"))
        activeFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedActive = listOf("all", "active", "inactive").getOrElse(position) { "all" }
                render()
            }
        }
        stockFilter.adapter = adapter(listOf("সব স্টক", "স্টকে আছে", "স্টক শেষ"))
        stockFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedStock = listOf("all", "available", "empty").getOrElse(position) { "all" }
                render()
            }
        }
        sortFilter.adapter = adapter(listOf("সর্বশেষ", "নাম A-Z", "ক্রয়মূল্য কম", "ক্রয়মূল্য বেশি", "বিক্রয়মূল্য কম", "বিক্রয়মূল্য বেশি", "স্টক বেশি"))
        sortFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedSort = listOf("recent", "title", "purchase_asc", "purchase_desc", "selling_asc", "selling_desc", "stock_desc")
                    .getOrElse(position) { "recent" }
                render()
            }
        }
    }

    private fun pickSupplierCatalogCsv() {
        if (suppliers.isEmpty()) {
            status.text = "CSV import-এর আগে Supplier নির্বাচন/তৈরি করুন।"
            return
        }
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/csv", "text/plain", "application/vnd.ms-excel"))
        }
        startActivityForResult(intent, REQUEST_SUPPLIER_CATALOG_IMPORT)
    }

    @Deprecated("Legacy document picker retained for minSdk compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_SUPPLIER_CATALOG_IMPORT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { readSupplierCatalogCsv(uri) } }
                .onSuccess { selected ->
                    runCatching { SupplierCatalogImportCsv.parse(selected.second) }
                        .onSuccess { parsed -> showImportSupplierDialog(selected.first, parsed.rows) }
                        .onFailure { failure ->
                            status.text = "CSV structure গ্রহণযোগ্য নয়: ${failure.message ?: "অজানা সমস্যা"}"
                        }
                }
                .onFailure { failure ->
                    status.text = "CSV file পড়া যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
                }
        }
    }

    private fun readSupplierCatalogCsv(uri: Uri): Pair<String, String> {
        val fileName = contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.takeIf(String::isNotBlank) ?: "supplier-catalog.csv"
        val bytes = contentResolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_IMPORT_BYTES) { "CSV file সর্বোচ্চ ৫ MB হতে পারবে।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("CSV file পড়া যায়নি।")
        val csv = bytes.toString(Charsets.UTF_8)
        return fileName.take(240) to csv
    }

    private fun showImportSupplierDialog(
        fileName: String,
        rows: List<com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogImportRow>
    ) {
        if (rows.isEmpty()) {
            status.text = "CSV-তে কোনো product row নেই।"
            return
        }
        val supplierSpinner = Spinner(this).apply {
            adapter = adapter(suppliers.map { "${it.name} • ${it.id}" })
            setSelection(suppliers.indexOfFirst { it.id == selectedSupplierId }.coerceAtLeast(0))
        }
        val preview = text(
            "File: $fileName\nRows: ${rows.size}\n\n" +
                rows.take(6).joinToString("\n") { "• ${it.supplierProductId.ifBlank { "(SKU missing)" }} — ${it.title.ifBlank { "(title missing)" }}" } +
                if (rows.size > 6) "\n… এবং আরও ${rows.size - 6}টি row" else "",
            12f, MUTED
        )
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            addView(text("এই CSV নির্দিষ্ট Supplier-এর staged import batch হবে। কোনো পণ্য এখনই publish হবে না।", 12f, MUTED))
            addView(supplierSpinner, spaced())
            addView(preview, spaced())
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supplier catalogue CSV import")
            .setView(box)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Stage for review", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { saveButton ->
                val supplier = suppliers.getOrNull(supplierSpinner.selectedItemPosition) ?: return@setOnClickListener
                saveButton.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierCatalogRepository)
                            .createImportBatch(supplier.id, fileName, rows)
                    }.onSuccess { batchId ->
                        dialog.dismiss()
                        status.text = "CSV import batch staged: $batchId • অন্য reviewer-এর approval প্রয়োজন।"
                        showImportBatchDetail(batchId)
                    }.onFailure { failure ->
                        saveButton.isEnabled = true
                        status.text = "CSV staging ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun shareImportTemplate() {
        val payload = SupplierCatalogImportCsv.templateCsv()
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Supplier Catalogue Import Template")
            putExtra(Intent.EXTRA_TEXT, payload)
        }, "Supplier CSV template শেয়ার করুন"))
    }

    private fun showImportQueue(supplierId: String) {
        if (supplierId.isBlank()) {
            status.text = "Import queue দেখতে Supplier নির্বাচন করুন।"
            return
        }
        scope.launch {
            runCatching { requireNotNull(app.supplierCatalogRepository).fetchImportBatches(supplierId) }
                .onSuccess { batches ->
                    if (batches.isEmpty()) {
                        status.text = "এই Supplier-এর কোনো CSV import batch নেই।"
                        return@onSuccess
                    }
                    val labels = batches.map { batch ->
                        "${batch.sourceFileName.ifBlank { "Supplier CSV" }} • ${batch.status} • Ready ${batch.readyCount} • Invalid ${batch.invalidCount} • Imported ${batch.importedCount}"
                    }
                    AlertDialog.Builder(this@SupplierCatalogActivity)
                        .setTitle("Supplier import review queue")
                        .setItems(labels.toTypedArray()) { _, index ->
                            batches.getOrNull(index)?.let { showImportBatchDetail(it.id) }
                        }
                        .setNegativeButton("বন্ধ", null)
                        .show()
                }
                .onFailure { failure ->
                    status.text = "Import queue লোড হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                }
        }
    }

    private fun showImportBatchDetail(batchId: String) {
        scope.launch {
            runCatching { requireNotNull(app.supplierCatalogRepository).fetchImportBatch(batchId) }
                .onSuccess { detail -> renderImportBatchDetail(detail) }
                .onFailure { failure ->
                    status.text = "Import batch detail লোড হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                }
        }
    }

    private fun renderImportBatchDetail(detail: SupplierCatalogImportBatchDetail) {
        val batch = detail.batch
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }
        box.addView(text(
            "Supplier: ${supplierNames[batch.supplierId] ?: batch.supplierId}\n" +
                "Status: ${batch.status}\nRows: ${batch.rowCount} • Ready: ${batch.readyCount} • Invalid: ${batch.invalidCount} • Duplicate: ${batch.duplicateCount} • Imported: ${batch.importedCount}",
            12f, MUTED
        ))
        detail.rows.take(40).forEach { row ->
            val rowCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }
            rowCard.addView(text(
                "Row ${row.rowNumber} • ${row.supplierProductId.ifBlank { "SKU missing" }} • ${row.status.uppercase(Locale.ROOT)}",
                12f, if (row.status == "ready" || row.status == "imported") GREEN else ERROR, true
            ))
            rowCard.addView(text(row.title, 12f, INK))
            if (row.existingProductId != null) {
                rowCard.addView(text("SKU mapping: existing Supplier product ${row.existingProductId} will be updated.", 11f, MUTED))
            } else if (row.status == "ready") {
                rowCard.addView(text("SKU mapping: new Supplier product will be created inactive.", 11f, MUTED))
            }
            row.validationErrors.forEach { error -> rowCard.addView(text("• $error", 11f, ERROR)) }
            box.addView(rowCard, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            })
        }
        if (detail.rows.size > 40) box.addView(text("প্রথম ৪০টি row দেখানো হয়েছে। মোট ${detail.rows.size}টি row.", 11f, MUTED))
        val dialog = AlertDialog.Builder(this)
            .setTitle("Catalogue import • ${batch.sourceFileName}")
            .setView(ScrollView(this).apply { addView(box) })
            .setNegativeButton("বন্ধ", null)
            .setNeutralButton("Reject batch", null)
            .setPositiveButton("Approve & import", null)
            .create()
        dialog.setOnShowListener {
            if (batch.status != "staged") {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).visibility = View.GONE
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).visibility = View.GONE
            } else {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                    dialog.dismiss()
                    showImportReviewReason(batch, "rejected")
                }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    dialog.dismiss()
                    showImportReviewReason(batch, "approved")
                }
            }
        }
        dialog.show()
    }

    private fun showImportReviewReason(batch: SupplierCatalogImportBatch, decision: String) {
        val reason = EditText(this).apply {
            hint = "Review reason (minimum 8 characters)"
            minLines = 2
        }
        AlertDialog.Builder(this)
            .setTitle(if (decision == "approved") "Approve supplier catalogue import" else "Reject supplier catalogue import")
            .setView(reason)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Submit review") { _, _ ->
                val note = reason.text.toString().trim()
                if (note.length < 8) {
                    status.text = "Review reason কমপক্ষে ৮ অক্ষরের হতে হবে।"
                    return@setPositiveButton
                }
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierCatalogRepository).reviewImportBatch(batch.id, decision, note)
                    }.onSuccess { outcome ->
                        val imported = outcome.optInt("imported_count")
                        status.text = "Import review ${outcome.optString("status")} • ${imported}টি product processed."
                        load()
                        showImportQueue(batch.supplierId)
                    }.onFailure { failure ->
                        status.text = "Import review ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
            .show()
    }

    private fun load() {
        if (loading || loadingMore) return
        loading = true
        hasMoreProducts = true
        status.text = "সাপ্লায়ার পণ্য লোড হচ্ছে…"
        scope.launch {
            runCatching {
                suppliers = runCatching { requireNotNull(app.supplierRepository).fetchSuppliers() }
                    .getOrDefault(emptyList())
                supplierNames = suppliers.associate { it.id to it.name }
                requireNotNull(app.supplierCatalogRepository).fetchProductsPage(0, PAGE_SIZE)
            }.onSuccess {
                products.clear()
                products.addAll(it.distinctBy(SupplierCatalogProduct::id))
                hasMoreProducts = it.size == PAGE_SIZE
                status.text = "ক্যাটালগ আপডেট হয়েছে"
                renderFilters()
                render()
            }.onFailure {
                status.text = "লোড করা যায়নি: ${it.message ?: "অজানা সমস্যা"}"
                content.removeAllViews()
                content.addView(text("সার্ভার থেকে পণ্য পাওয়া যায়নি। সংযোগ যাচাই করে আবার রিফ্রেশ করুন।", 14f, ERROR))
            }
            loading = false
        }
    }

    private fun loadMore() {
        if (loading || loadingMore || !hasMoreProducts) return
        loadingMore = true
        render()
        status.text = "আরও সাপ্লায়ার পণ্য লোড হচ্ছে…"
        scope.launch {
            runCatching {
                requireNotNull(app.supplierCatalogRepository).fetchProductsPage(products.size, PAGE_SIZE)
            }.onSuccess { page ->
                val knownIds = products.mapTo(mutableSetOf(), SupplierCatalogProduct::id)
                products.addAll(page.filter { knownIds.add(it.id) })
                hasMoreProducts = page.size == PAGE_SIZE
                render()
            }.onFailure { error ->
                status.text = "আরও পণ্য লোড করা যায়নি: ${error.message ?: "অজানা সমস্যা"}"
            }
            loadingMore = false
            render()
        }
    }

    private fun renderFilters() {
        suppressFilters = true
        supplierFilter.adapter = adapter(listOf("সব সাপ্লায়ার") + suppliers.map { it.name })
        supplierFilter.setSelection(suppliers.indexOfFirst { it.id == selectedSupplierId }.let { if (it < 0) 0 else it + 1 })
        val cats = categories()
        categoryFilter.adapter = adapter(listOf("সব ক্যাটাগরি") + cats)
        categoryFilter.setSelection(cats.indexOf(selectedCategory).let { if (it < 0) 0 else it + 1 })
        activeFilter.setSelection(listOf("all", "active", "inactive").indexOf(selectedActive).coerceAtLeast(0))
        stockFilter.setSelection(listOf("all", "available", "empty").indexOf(selectedStock).coerceAtLeast(0))
        sortFilter.setSelection(listOf("recent", "title", "purchase_asc", "purchase_desc", "selling_asc", "selling_desc", "stock_desc").indexOf(selectedSort).coerceAtLeast(0))
        suppressFilters = false
    }

    private fun categories(): List<String> = products.map { it.category.trim() }
        .filter(String::isNotEmpty).distinct().sortedBy { it.lowercase(Locale.ROOT) }

    private fun visibleProducts(): List<SupplierCatalogProduct> {
        val needle = query.trim().lowercase(Locale.ROOT)
        val filtered = products.filter { product ->
            (selectedSupplierId == null || product.supplierId == selectedSupplierId) &&
                (selectedCategory == ALL || product.category.equals(selectedCategory, true)) &&
                (selectedActive == "all" || product.active == (selectedActive == "active")) &&
                (selectedStock == "all" || (if (selectedStock == "available") product.stock > 0 else product.stock <= 0)) &&
                (needle.isBlank() || listOf(
                    product.title, product.brand, product.category, product.supplierProductId,
                    supplierNames[product.supplierId].orEmpty()
                ).any { it.lowercase(Locale.ROOT).contains(needle) })
        }
        return when (selectedSort) {
            "title" -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            "purchase_asc" -> filtered.sortedBy { it.purchasePrice }
            "purchase_desc" -> filtered.sortedByDescending { it.purchasePrice }
            "selling_asc" -> filtered.sortedBy { it.sellingPrice }
            "selling_desc" -> filtered.sortedByDescending { it.sellingPrice }
            "stock_desc" -> filtered.sortedByDescending { it.stock }
            else -> filtered
        }
    }

    private fun render() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val visible = visibleProducts()
        val activeCount = products.count { it.active }
        val inactiveCount = products.size - activeCount
        val outOfStock = products.count { it.stock <= 0 }
        content.addView(text("মোট ${products.size}  •  সক্রিয় $activeCount  •  নিষ্ক্রিয় $inactiveCount  •  স্টক শেষ $outOfStock", 12f, MUTED))
        content.addView(text("ফিল্টার ফলাফল: ${visible.size} / ${products.size}টি পণ্য", 13f, INK, true))
        if (visible.isEmpty()) {
            content.addView(text(
                if (products.isEmpty()) "এখনো কোনো সাপ্লায়ার পণ্য নেই।"
                else "লোড করা পণ্যের মধ্যে এই অনুসন্ধান বা ফিল্টারে ফল পাওয়া যায়নি। আরও পৃষ্ঠা লোড করে খুঁজুন।",
                14f, MUTED
            ))
            if (hasMoreProducts) {
                content.addView(button(if (loadingMore) "লোড হচ্ছে…" else "আরও পণ্য লোড করুন") { loadMore() }.apply {
                    isEnabled = !loadingMore
                }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(6) })
            }
            status.text = "লোড করা ${products.size}টি পণ্য"
            return
        }
        visible.forEach { product ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            card.addView(text(product.title.ifBlank { "নামহীন পণ্য" }, 16f, INK, true))
            product.imageUrl.takeIf { it.isNotBlank() }?.let { url ->
                val preview = ImageView(this).apply {
                    contentDescription = "পণ্যের ছবি: ${product.title}"
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = cardBackground()
                }
                card.addView(preview, LinearLayout.LayoutParams(-1, dp(156)).apply { topMargin = dp(6) })
                loadImage(url, preview)
            }
            val supplierName = supplierNames[product.supplierId] ?: "অজানা সাপ্লায়ার"
            card.addView(text("সাপ্লায়ার: $supplierName", 12f, MUTED))
            val meta = listOf(product.brand, product.category).filter(String::isNotBlank).joinToString(" • ")
            if (meta.isNotBlank()) card.addView(text(meta, 12f, MUTED))
            card.addView(text("ক্রয়মূল্য ৳${money(product.purchasePrice)}   বিক্রয়মূল্য ৳${money(product.sellingPrice)}", 13f, INK))
            card.addView(text("প্রতি পণ্যের ডেলিভারি চার্জ: ৳${money(product.deliveryCharge)}", 12f, MUTED))
            card.addView(button("ডেলিভারি চার্জ সম্পাদনা") { showDeliveryChargeEditor(product) }, LinearLayout.LayoutParams(-1, dp(42)))
            card.addView(text("স্টক: ${product.stock}   •   ${if (product.active) "সক্রিয়" else "নিষ্ক্রিয়"}", 12f, if (product.stock > 0 && product.active) GREEN else ERROR))
            card.addView(button(if (product.active) "ক্যাটালগ থেকে নিষ্ক্রিয় করুন" else "ক্যাটালগে সক্রিয় করুন") {
                confirmProductVisibility(product)
            }, LinearLayout.LayoutParams(-1, dp(42)))
            card.addView(text("Supplier Product ID: ${product.supplierProductId.ifBlank { "—" }}", 11f, MUTED))
            if (product.sizes.isNotEmpty()) card.addView(text("সাইজ: ${product.sizes.joinToString(", ")}", 11f, MUTED))
            if (product.colors.isNotEmpty()) card.addView(text("রং: ${product.colors.joinToString(", ")}", 11f, MUTED))
            content.addView(card)
        }
        if (hasMoreProducts) {
            content.addView(button(if (loadingMore) "লোড হচ্ছে…" else "আরও পণ্য লোড করুন") { loadMore() }.apply {
                isEnabled = !loadingMore
            }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(6) })
        }
        status.text = "লোড করা ${products.size}টি পণ্য • ফিল্টার ফলাফল ${visible.size}টি"
    }


    private fun confirmProductVisibility(product: SupplierCatalogProduct) {
        val nextActive = !product.active
        AlertDialog.Builder(this)
            .setTitle(if (nextActive) "সাপ্লায়ার পণ্য সক্রিয় করুন" else "সাপ্লায়ার পণ্য নিষ্ক্রিয় করুন")
            .setMessage(
                if (nextActive) "এই পণ্যটি customer catalogue-এ সক্রিয় হবে।" 
                else "এই পণ্যটি customer catalogue থেকে লুকানো হবে। পুরোনো order বা snapshot পরিবর্তন হবে না।"
            )
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierCatalogRepository).setProductActive(product.id, nextActive)
                    }.onSuccess {
                        val index = products.indexOfFirst { it.id == product.id }
                        if (index >= 0) products[index] = products[index].copy(active = nextActive)
                        status.text = if (nextActive) "সাপ্লায়ার পণ্য সক্রিয় হয়েছে" else "সাপ্লায়ার পণ্য নিষ্ক্রিয় হয়েছে"
                        render()
                    }.onFailure { failure ->
                        status.text = "Catalogue status পরিবর্তন করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
            .show()
    }

    private fun showResellhatKeyDialog() {
        val input = EditText(this).apply {
            hint = "ResellHat API Key"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("ResellHat API নিরাপদ সেটআপ")
            .setMessage("API Key শুধু Supabase-এর private server-side table-এ সংরক্ষণ হবে। Android app বা customer app-এ রাখা হবে না।")
            .setView(input)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিরাপদে সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val key = input.text.toString().trim()
                if (key.length < 12 || key.length > 512) {
                    input.error = "সঠিক API Key লিখুন"
                    return@setOnClickListener
                }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
                status.text = "ResellHat API Key নিরাপদে সংরক্ষণ হচ্ছে…"
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierCatalogRepository).configureResellhat(key)
                    }.onSuccess { message ->
                        dialog.dismiss()
                        input.text?.clear()
                        status.text = message
                    }.onFailure { failure ->
                        status.text = "API Key সংরক্ষণ হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                    }
                }
            }
        }
        dialog.show()
    }

    private fun syncResellhat() {
        status.text = "ResellHat থেকে পণ্য আনা হচ্ছে…"
        scope.launch {
            runCatching {
                requireNotNull(app.supplierCatalogRepository).syncResellhat()
            }.onSuccess { message ->
                status.text = message
                load()
            }.onFailure { failure ->
                status.text = "ResellHat Sync ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
            }
        }
    }

    private fun showDeliveryChargeEditor(product: SupplierCatalogProduct) {
        val input = EditText(this).apply {
            hint = "Delivery charge"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(money(product.deliveryCharge))
            setSelection(text.length)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("পণ্যের ডেলিভারি চার্জ")
            .setMessage("এই চার্জ Supplier Business-এর খরচ হিসেবে আলাদা থাকবে। এটি purchase cost বা markup-এর অংশ নয়।")
            .setView(input)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val amount = input.text.toString().trim().toBigDecimalOrNull()
                if (amount == null || amount < BigDecimal.ZERO || amount.scale() > 2 ||
                    amount > BigDecimal("9999999999.99")) {
                    input.error = "শূন্য বা তার বেশি, সর্বোচ্চ দুই দশমিকের চার্জ লিখুন"
                    return@setOnClickListener
                }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
                status.text = "ডেলিভারি চার্জ সংরক্ষণ হচ্ছে…"
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierCatalogRepository)
                            .updateDeliveryCharge(product.id, amount)
                    }.onSuccess {
                        dialog.dismiss()
                        status.text = "ডেলিভারি চার্জ সংরক্ষণ হয়েছে"
                        load()
                    }.onFailure { failure ->
                        status.text = "সংরক্ষণ হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                    }
                }
            }
        }
        dialog.show()
    }

    private fun loadImage(value: String, target: ImageView) {
        val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank() || uri.userInfo != null) return
        val requestId = imageRequestIds.incrementAndGet()
        target.tag = "$requestId:$value"
        imageExecutor.execute {
            val bitmap = runCatching {
                val connection = URL(value).openConnection() as HttpsURLConnection
                connection.connectTimeout = 7_000
                connection.readTimeout = 7_000
                connection.instanceFollowRedirects = false
                try {
                    require(connection.responseCode in 200..299)
                    val bytes = ByteArrayOutputStream().use { output ->
                        connection.inputStream.use { input ->
                            val buffer = ByteArray(8 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 6 * 1024 * 1024)
                                output.write(buffer, 0, count)
                            }
                        }
                        output.toByteArray()
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    require(bounds.outWidth > 0 && bounds.outHeight > 0)
                    var sample = 1
                    while (bounds.outWidth / sample > 1000 || bounds.outHeight / sample > 1000) sample *= 2
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
            target.post {
                if (target.tag == "$requestId:$value" && bitmap != null) target.setImageBitmap(bitmap)
            }
        }
    }

    private fun shareCsv() {
        val rows = visibleProducts()
        if (rows.isEmpty()) {
            status.text = "এক্সপোর্ট করার মতো পণ্য নেই।"
            return
        }
        val payload = SupplierCatalogCsv.toCsv(rows, supplierNames)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Supplier Catalogue")
            putExtra(Intent.EXTRA_TEXT, payload)
        }, "সাপ্লায়ার ক্যাটালগ শেয়ার করুন"))
    }

    private fun spinner() = Spinner(this)
    private fun adapter(items: List<String>) = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    private fun listener(onSelected: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = onSelected(position)
    }
    private fun money(value: Double) = String.format(Locale.US, "%.2f", value)
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(5))
        }
    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }
    private fun cardBackground() = GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), Color.rgb(226, 232, 240))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun spaced() = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(7)
    }

    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary
    private val BACKGROUND get() = scopedPalette.canvas

    private companion object {
        const val PAGE_SIZE = 50
        const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
        const val REQUEST_SUPPLIER_CATALOG_IMPORT = 5220
        const val ALL = "__all__"
        val GREEN = AdminDesignTokens.Status.success
        val ERROR = AdminDesignTokens.Status.error
    }
}
