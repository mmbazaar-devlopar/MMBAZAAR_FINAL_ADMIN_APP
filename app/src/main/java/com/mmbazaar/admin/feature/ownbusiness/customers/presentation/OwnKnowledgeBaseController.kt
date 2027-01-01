package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerRepository
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnKnowledgeArticle
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnKnowledgeArticleDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnKnowledgeBaseState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val query: String = "",
    val articleType: String = "all",
    val audience: String = "all",
    val locale: String = "all",
    val status: String = "published",
    val articles: List<OwnKnowledgeArticle> = emptyList(),
    val selected: OwnKnowledgeArticle? = null,
    val totalCount: Int = 0,
    val hasMore: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)

class OwnKnowledgeBaseController(
    private val repository: OwnCustomerRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnKnowledgeBaseState())
    val state: StateFlow<OwnKnowledgeBaseState> = mutable.asStateFlow()
    private val pageSize = 40
    private var nextOffset = 0
    private var generation = 0L
    private var searchJob: Job? = null

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (!refresh && (current.loading || !current.hasMore)) return
        val request = ++generation
        val offset = if (refresh) 0 else nextOffset
        mutable.value = current.copy(
            loading = true,
            error = null,
            articles = if (refresh) emptyList() else current.articles
        )
        scope.launch {
            try {
                val page = repository.searchOwnKnowledgeArticles(
                    current.query, current.articleType, current.audience, current.locale,
                    current.status, offset, pageSize
                )
                if (request != generation) return@launch
                nextOffset = offset + page.items.size
                mutable.value = mutable.value.copy(
                    loading = false,
                    articles = if (refresh) page.items else mutable.value.articles + page.items,
                    totalCount = page.totalCount,
                    hasMore = page.hasMore,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "Knowledge base could not be loaded."
                )
            }
        }
    }

    fun filter(query: String? = null, articleType: String? = null, audience: String? = null,
               locale: String? = null, status: String? = null) {
        nextOffset = 0
        mutable.value = mutable.value.copy(
            query = query ?: mutable.value.query,
            hasMore = false,
            articleType = articleType ?: mutable.value.articleType,
            audience = audience ?: mutable.value.audience,
            locale = locale ?: mutable.value.locale,
            status = status ?: mutable.value.status
        )
        load(refresh = true)
    }

    fun searchDebounced(query: String) {
        nextOffset = 0
        mutable.value = mutable.value.copy(query = query, hasMore = false)
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            load(refresh = true)
        }
    }

    fun loadMore() = load(refresh = false)

    fun open(articleId: String) {
        val request = ++generation
        mutable.value = mutable.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val article = repository.getOwnKnowledgeArticle(articleId)
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, selected = article, error = null
                )
            } catch (cancelled: CancellationException) {
                if (request == generation) mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == generation) mutable.value = mutable.value.copy(
                    loading = false, error = failure.message ?: "Knowledge article could not be opened."
                )
            }
        }
    }

    fun save(articleId: String?, expectedVersion: Long?, draft: OwnKnowledgeArticleDraft) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val article = repository.saveOwnKnowledgeArticle(articleId, expectedVersion, draft)
                mutable.value = mutable.value.copy(
                    saving = false, selected = article,
                    notice = "Draft saved. Submit it for independent review before publishing.",
                    error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Knowledge article could not be saved."
                )
            }
        }
    }

    fun transition(action: String, reason: String) {
        val article = mutable.value.selected ?: return
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                val updated = repository.transitionOwnKnowledgeArticle(
                    article.id, article.version, action, reason
                )
                mutable.value = mutable.value.copy(
                    saving = false, selected = updated,
                    notice = "Knowledge article state updated: " + updated.status + ".",
                    error = null
                )
                load(refresh = true)
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false, error = failure.message ?: "Knowledge article transition failed."
                )
            }
        }
    }

    fun clearSelection() {
        generation++
        mutable.value = mutable.value.copy(selected = null, loading = false, error = null)
    }
}
