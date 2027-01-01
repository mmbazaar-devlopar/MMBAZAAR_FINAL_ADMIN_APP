package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnKnowledgeArticle
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnKnowledgeArticleDraft

class OwnKnowledgeBaseView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun filter(type: String, audience: String, locale: String, status: String)
        fun loadMore()
        fun open(articleId: String)
        fun save(articleId: String?, expectedVersion: Long?, draft: OwnKnowledgeArticleDraft)
        fun transition(action: String, reason: String)
        fun clearSelection()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(30))
    }
    private val statusText = text("", 12f, MUTED)
    private val errorText = text("", 12f, DANGER)
    private val noticeText = text("", 12f, BRAND)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val detail = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val searchInput = EditText(context).apply {
        hint = "Search title, summary, body or tags"
        singleLine = true
        setTextColor(INK)
        setHintTextColor(MUTED)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = fieldBackground()
    }
    private val typeFilter = spinner(listOf("all", "faq", "sop"))
    private val audienceFilter = spinner(listOf("all", "internal", "customer_faq"))
    private val localeFilter = spinner(listOf("all", "bn", "en"))
    private val statusFilter = spinner(listOf("published", "all", "draft", "in_review", "rejected", "archived"))

    init {
        content.addView(text("Own Business Knowledge Base", 22f, INK, true), spaced())
        content.addView(text(
            "Internal FAQ and SOP library. Customer FAQ content is not delivered publicly from this screen.",
            12f, MUTED
        ), spaced())
        content.addView(searchInput, spaced())
        val filters = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        filters.addView(filterLabel("Article type", typeFilter))
        filters.addView(filterLabel("Audience", audienceFilter))
        filters.addView(filterLabel("Language", localeFilter))
        filters.addView(filterLabel("Status", statusFilter))
        content.addView(filters, spaced())
        content.addView(button("Refresh") { actions.reload() }, spaced())
        content.addView(button("Create FAQ / SOP draft") { showEditor(null) }, spaced())
        content.addView(statusText, spaced())
        content.addView(errorText, spaced())
        content.addView(noticeText, spaced())
        content.addView(rows, spaced())
        content.addView(button("Load older articles") { actions.loadMore() }, spaced())
        content.addView(detail, spaced())
        addView(content)

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actions.search(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        val filterListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                actions.filter(
                    typeFilter.selectedItem?.toString() ?: "all",
                    audienceFilter.selectedItem?.toString() ?: "all",
                    localeFilter.selectedItem?.toString() ?: "all",
                    statusFilter.selectedItem?.toString() ?: "published"
                )
            }
        }
        listOf(typeFilter, audienceFilter, localeFilter, statusFilter).forEach {
            it.onItemSelectedListener = filterListener
        }
    }

    fun render(state: OwnKnowledgeBaseState) {
        statusText.text = if (state.loading) "Loading knowledge articles…" else
            "Showing " + state.articles.size + " of " + state.totalCount + " articles"
        errorText.text = state.error.orEmpty()
        noticeText.text = state.notice.orEmpty()
        errorText.visibility = if (state.error.isNullOrBlank()) View.GONE else View.VISIBLE
        noticeText.visibility = if (state.notice.isNullOrBlank()) View.GONE else View.VISIBLE
        rows.removeAllViews()
        state.articles.forEach { article ->
            val card = card()
            card.addView(text(article.title, 16f, INK, true), spaced())
            card.addView(text(
                article.articleType.uppercase() + " • " + article.audience + " • " +
                    article.locale.uppercase() + " • " + article.status.uppercase(),
                11f, MUTED
            ), spaced())
            card.addView(text(article.category + " • content v" + (article.publishedVersion ?: article.contentVersion), 12f, MUTED), spaced())
            if (article.summary.isNotBlank()) card.addView(text(article.summary, 13f, INK), spaced())
            if (article.tags.isNotEmpty()) card.addView(text(article.tags.joinToString(" • "), 11f, MUTED), spaced())
            card.addView(button("Open article") { actions.open(article.id) }, spaced())
            rows.addView(card, spaced())
        }
        detail.removeAllViews()
        state.selected?.let { article -> renderDetail(article, state.saving) }
        if (state.loading) detail.addView(text("Loading selected article…", 12f, MUTED))
    }

    private fun renderDetail(article: OwnKnowledgeArticle, saving: Boolean) {
        val card = card()
        card.addView(text(article.title, 19f, INK, true), spaced())
        card.addView(text(
            article.articleType.uppercase() + " • " + article.audience + " • " +
                article.locale.uppercase() + " • " + article.status.uppercase() + " • content v" + article.contentVersion,
            11f, MUTED
        ), spaced())
        card.addView(text(article.category, 12f, MUTED), spaced())
        if (article.summary.isNotBlank()) card.addView(text(article.summary, 13f, INK), spaced())
        card.addView(text(article.bodyMarkdown, 13f, INK), spaced())
        article.publishedSnapshot?.takeIf { it.version != article.contentVersion }?.let { published ->
            val publishedCard = this.card()
            publishedCard.addView(text(
                "Currently published snapshot • content v" + published.version,
                13f, BRAND, true
            ), spaced())
            publishedCard.addView(text(published.title, 15f, INK, true), spaced())
            if (published.summary.isNotBlank()) publishedCard.addView(text(published.summary, 12f, MUTED), spaced())
            publishedCard.addView(text(published.bodyMarkdown, 12f, INK), spaced())
            card.addView(publishedCard, spaced())
        }
        if (article.tags.isNotEmpty()) card.addView(text("Tags: " + article.tags.joinToString(", "), 11f, MUTED), spaced())
        card.addView(text(
            "Published version: " + (article.publishedVersion?.toString() ?: "none") +
                " • Revisions: " + article.revisionTotalCount,
            11f, MUTED
        ), spaced())
        if (article.revisionHistoryTruncated) card.addView(text(
            "Only the newest " + article.revisions.size + " of " + article.revisionTotalCount + " revisions are shown.",
            11f, MUTED
        ), spaced())
        article.revisions.forEach { revision ->
            card.addView(text(
                "v" + revision.version + " • " + revision.title + " • " +
                    revision.createdAt + " • " + revision.changeReason,
                11f, MUTED
            ), spaced())
        }
        if (article.eventHistoryTruncated) card.addView(text(
            "Only the newest " + article.events.size + " of " + article.eventTotalCount + " audit events are shown.",
            11f, MUTED
        ), spaced())
        article.events.forEach { event ->
            card.addView(text(
                event.eventType + " • " + event.fromStatus + " → " + event.toStatus +
                    " • " + event.createdAt + " • " + event.reason,
                11f, MUTED
            ), spaced())
        }
        if (article.status != "in_review" && article.status != "archived") {
            card.addView(button("Edit as a new draft revision", !saving) { showEditor(article) }, spaced())
        }
        when (article.status) {
            "draft", "rejected" -> card.addView(button("Submit for independent review", !saving) {
                showReason("Submit article for review") { actions.transition("submit", it) }
            }, spaced())
            "in_review" -> {
                card.addView(button("Publish approved article", !saving) {
                    showReason("Publish article") { actions.transition("publish", it) }
                }, spaced())
                card.addView(button("Reject article", !saving) {
                    showReason("Reject article with reason") { actions.transition("reject", it) }
                }, spaced())
            }
            "published" -> card.addView(button("Archive article", !saving) {
                showReason("Archive article") { actions.transition("archive", it) }
            }, spaced())
            "archived" -> card.addView(button("Restore as draft", !saving) {
                showReason("Restore article as draft") { actions.transition("restore", it) }
            }, spaced())
        }
        card.addView(button("Close article detail") { actions.clearSelection() }, spaced())
        detail.addView(card)
    }

    private fun showEditor(article: OwnKnowledgeArticle?) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }
        fun field(hintText: String, value: String = "", multiline: Boolean = false): EditText =
            EditText(context).apply {
                hint = hintText
                setText(value)
                setTextColor(INK)
                setHintTextColor(MUTED)
                if (multiline) {
                    minLines = 3
                    gravity = android.view.Gravity.TOP
                } else singleLine = true
                background = fieldBackground()
                setPadding(dp(10), dp(9), dp(10), dp(9))
            }
        val articleType = field("faq or sop", article?.articleType ?: "faq")
        val audience = field("internal or customer_faq", article?.audience ?: "internal")
        val locale = field("bn or en", article?.locale ?: "bn")
        val category = field("Category", article?.category.orEmpty())
        val title = field("Article title", article?.title.orEmpty())
        val summary = field("Short summary", article?.summary.orEmpty(), true)
        val body = field("Article body (Markdown)", article?.bodyMarkdown.orEmpty(), true)
        val tags = field("Comma-separated tags", article?.tags?.joinToString(", ").orEmpty())
        listOf(
            "Type (faq / sop)" to articleType, "Audience (internal / customer_faq)" to audience,
            "Language (bn / en)" to locale, "Category" to category, "Title" to title,
            "Summary" to summary, "Body" to body, "Tags" to tags
        ).forEach { pair ->
            panel.addView(text(pair.first, 11f, MUTED, true), spaced())
            panel.addView(pair.second, spaced())
        }
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle(if (article == null) "Create knowledge draft" else "Save new article revision")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ ->
                val reasonInput = field("Change reason")
                AlertDialog.Builder(context)
                    .setTitle("Revision reason")
                    .setView(reasonInput)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Save draft") { _, _ ->
                        actions.save(
                            article?.id, article?.version,
                            OwnKnowledgeArticleDraft(
                                articleType.text.toString().trim().lowercase(),
                                audience.text.toString().trim().lowercase(),
                                locale.text.toString().trim().lowercase(),
                                category.text.toString(), title.text.toString(), summary.text.toString(),
                                body.text.toString(),
                                tags.text.toString().split(",").map(String::trim).filter(String::isNotBlank).distinct(),
                                reasonInput.text.toString()
                            )
                        )
                    }.show()
            }.show()
    }

    private fun showReason(title: String, onConfirm: (String) -> Unit) {
        val input = EditText(context).apply {
            hint = "Reason (4–500 characters)"
            setTextColor(INK)
        }
        AlertDialog.Builder(context).setTitle(title).setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Confirm") { _, _ -> onConfirm(input.text.toString()) }
            .show()
    }

    private fun filterLabel(label: String, spinner: Spinner): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(text(label, 11f, MUTED, true))
            addView(spinner)
        }

    private fun spinner(values: List<String>) = Spinner(context).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, values)
    }

    private fun button(label: String, enabled: Boolean = true, onClick: () -> Unit) =
        Button(context).apply {
            text = label
            isEnabled = enabled
            minHeight = dp(48)
            setTextColor(INK)
            setOnClickListener { onClick() }
        }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun fieldBackground() = GradientDrawable().apply {
        setColor(AdminDesignTokens.light.surface)
        cornerRadius = dp(10).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        const val INK = 0xFF17212B.toInt()
        const val MUTED = 0xFF697582.toInt()
        const val DANGER = 0xFFB42318.toInt()
        const val BRAND = 0xFF8B6A22.toInt()
    }
}
