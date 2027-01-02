package com.mmbazaar.admin.feature.ownbusiness.inventory.presentation

import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeLine
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeEvent
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeLineStatus
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeSession
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeSessionSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnStocktakeState(
    val bins: List<OwnActiveBinOption> = emptyList(),
    val binsLoading: Boolean = false,
    val session: OwnStocktakeSession? = null,
    val history: List<OwnStocktakeSessionSummary> = emptyList(),
    val historyLoading: Boolean = false,
    val historyHasMore: Boolean = false,
    val events: List<OwnStocktakeEvent> = emptyList(),
    val eventsLoading: Boolean = false,
    val eventsHasMore: Boolean = false,
    val actorLabels: Map<String, String> = emptyMap(),
    val loading: Boolean = false,
    val busyLineId: String? = null,
    val error: String? = null,
    val message: String? = null
) {
    val pendingLines: List<OwnStocktakeLine>
        get() = session?.lines.orEmpty().filter { it.status != OwnStocktakeLineStatus.APPLIED }
}

class OwnStocktakeController(
    private val repository: OwnInventoryRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnStocktakeState())
    val state: StateFlow<OwnStocktakeState> = mutableState.asStateFlow()

    fun loadBins() {
        if (mutableState.value.binsLoading) return
        mutableState.value = mutableState.value.copy(binsLoading = true, error = null)
        scope.launch {
            try {
                val bins = repository.fetchActiveBins()
                mutableState.value = mutableState.value.copy(bins = bins, binsLoading = false)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(binsLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    binsLoading = false, error = failure.message ?: "Active bin তালিকা পাওয়া যায়নি।"
                )
            }
        }
    }

    fun loadHistory() {
        if (mutableState.value.historyLoading) return
        mutableState.value = mutableState.value.copy(historyLoading = true)
        scope.launch {
            try {
                val rows = repository.fetchStocktakeSessions(30, 0)
                mutableState.value = mutableState.value.copy(history = rows, historyLoading = false, historyHasMore = rows.size == 30)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(historyLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    historyLoading = false, error = failure.message ?: "Stocktake history লোড হয়নি।"
                )
            }
        }
    }

    fun loadMoreHistory() {
        val current = mutableState.value
        if (current.historyLoading || !current.historyHasMore) return
        mutableState.value = current.copy(historyLoading = true)
        scope.launch {
            try {
                val rows = repository.fetchStocktakeSessions(30, current.history.size)
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    history = latest.history + rows, historyLoading = false, historyHasMore = rows.size == 30
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(historyLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(historyLoading = false, error = failure.message ?: "আরও Stocktake history লোড হয়নি।")
            }
        }
    }

    fun loadEvents(sessionId: String) {
        if (sessionId.isBlank() || mutableState.value.eventsLoading) return
        mutableState.value = mutableState.value.copy(eventsLoading = true, eventsHasMore = false)
        scope.launch {
            try {
                val page = repository.fetchStocktakeEvents(sessionId, 100, 0)
                val labels = repository.fetchStocktakeActorLabels(page.events.map { it.actorId }.filter { it.isNotBlank() }.toSet())
                mutableState.value = mutableState.value.copy(events = page.events, eventsLoading = false, eventsHasMore = page.hasMore, actorLabels = labels)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(eventsLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    eventsLoading = false, error = failure.message ?: "Stocktake event timeline লোড হয়নি।"
                )
            }
        }
    }

    fun loadMoreEvents() {
        val current = mutableState.value
        val sessionId = current.session?.id ?: return
        if (current.eventsLoading || !current.eventsHasMore) return
        mutableState.value = current.copy(eventsLoading = true)
        scope.launch {
            try {
                val page = repository.fetchStocktakeEvents(sessionId, 100, current.events.size)
                val labels = repository.fetchStocktakeActorLabels(page.events.map { it.actorId }.filter { it.isNotBlank() }.toSet())
                val latest = mutableState.value
                mutableState.value = latest.copy(
                    events = latest.events + page.events, eventsLoading = false, eventsHasMore = page.hasMore,
                    actorLabels = latest.actorLabels + labels
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(eventsLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(eventsLoading = false, error = failure.message ?: "আরও timeline event লোড হয়নি।")
            }
        }
    }

    fun start(binId: String, purpose: String) {
        if (mutableState.value.loading || mutableState.value.busyLineId != null) return
        if (mutableState.value.bins.none { it.id == binId } || purpose.trim().length !in 3..500) {
            mutableState.value = mutableState.value.copy(error = "Active bin ও ৩–৫০০ অক্ষরের stocktake reason দিন।")
            return
        }
        mutableState.value = mutableState.value.copy(loading = true, error = null, message = null)
        scope.launch {
            try {
                val result = repository.startStocktake(binId, purpose.trim())
                val session = repository.fetchStocktake(result.sessionId)
                mutableState.value = mutableState.value.copy(
                    loading = false, session = session, message = "Stocktake session তৈরি হয়েছে (" + result.lineCount + "টি পণ্য)।",
                    events = emptyList()
                )
                loadHistory()
                loadEvents(result.sessionId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = failure.message ?: "Stocktake শুরু হয়নি।")
            }
        }
    }

    fun open(sessionId: String) {
        if (mutableState.value.loading) return
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        scope.launch {
            try {
                val session = repository.fetchStocktake(sessionId)
                mutableState.value = mutableState.value.copy(loading = false, session = session, events = emptyList())
                loadEvents(sessionId)
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = failure.message ?: "Stocktake লোড হয়নি।")
            }
        }
    }

    fun submitBlindCount(lineId: String, quantity: Int) =
        mutate(lineId, "Blind count জমা হয়েছে।") { repository.submitBlindCount(lineId, quantity) }

    fun submitRecount(lineId: String, quantity: Int) =
        mutate(lineId, "Independent recount জমা হয়েছে।") { repository.submitIndependentRecount(lineId, quantity) }

    fun resolveInvestigation(lineId: String, quantity: Int, reason: String) =
        mutate(lineId, "Investigation resolution জমা হয়েছে।") { repository.resolveInvestigation(lineId, quantity, reason) }

    fun approve(lineId: String, reason: String) =
        mutate(lineId, "Count line অনুমোদিত হয়েছে।") { repository.approveStocktakeLine(lineId, reason) }

    fun apply(lineId: String) {
        if (lineId.isBlank() || mutableState.value.busyLineId != null) return
        mutableState.value = mutableState.value.copy(busyLineId = lineId, error = null, message = null)
        scope.launch {
            try {
                val result = repository.applyStocktakeLine(lineId)
                val sessionId = mutableState.value.session?.id
                val latest = sessionId?.let { repository.fetchStocktake(it) }
                mutableState.value = mutableState.value.copy(
                    busyLineId = null, session = latest ?: mutableState.value.session,
                    message = if (result == "stale") "Stock পরিবর্তিত হয়েছে; নতুন count cycle প্রয়োজন।"
                        else "Approved count inventory ledger-এ প্রয়োগ হয়েছে।"
                )
                loadHistory()
                sessionId?.let { loadEvents(it) }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(busyLineId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    busyLineId = null, error = failure.message ?: "Stocktake application সম্পন্ন হয়নি।"
                )
            }
        }
    }

    fun refreshStaleLine(lineId: String) {
        if (lineId.isBlank() || mutableState.value.busyLineId != null) return
        mutableState.value = mutableState.value.copy(busyLineId = lineId, error = null, message = null)
        scope.launch {
            try {
                repository.refreshStaleStocktakeLine(lineId)
                val sessionId = mutableState.value.session?.id
                val latest = sessionId?.let { repository.fetchStocktake(it) }
                mutableState.value = mutableState.value.copy(
                    busyLineId = null, session = latest ?: mutableState.value.session,
                    message = "নতুন snapshot-এ fresh count line তৈরি হয়েছে।"
                )
                loadHistory()
                sessionId?.let { loadEvents(it) }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(busyLineId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    busyLineId = null, error = failure.message ?: "Fresh count cycle তৈরি হয়নি।"
                )
            }
        }
    }

    fun cancelSession(reason: String) {
        val sessionId = mutableState.value.session?.id ?: return
        if (mutableState.value.loading || mutableState.value.busyLineId != null) return
        if (reason.trim().length !in 10..1000) {
            mutableState.value = mutableState.value.copy(error = "Cancellation reason ১০–১০০০ অক্ষরের হতে হবে।")
            return
        }
        mutableState.value = mutableState.value.copy(loading = true, error = null, message = null)
        scope.launch {
            try {
                repository.cancelStocktakeSession(sessionId, reason.trim())
                val latest = repository.fetchStocktake(sessionId)
                val eventPage = repository.fetchStocktakeEvents(sessionId, 100, 0)
                val labels = repository.fetchStocktakeActorLabels(eventPage.events.map { it.actorId }.filter { it.isNotBlank() }.toSet())
                mutableState.value = mutableState.value.copy(
                    loading = false, session = latest, events = eventPage.events, eventsHasMore = eventPage.hasMore, actorLabels = labels,
                    message = "Stocktake session বাতিল হয়েছে।"
                )
                loadHistory()
                sessionId?.let { loadEvents(it) }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false, error = failure.message ?: "Stocktake session বাতিল হয়নি।"
                )
            }
        }
    }

    private fun mutate(lineId: String, successMessage: String, action: suspend () -> Unit) {
        if (lineId.isBlank() || mutableState.value.loading || mutableState.value.busyLineId != null) return
        mutableState.value = mutableState.value.copy(busyLineId = lineId, error = null, message = null)
        scope.launch {
            try {
                action()
                val sessionId = mutableState.value.session?.id
                val latest = sessionId?.let { repository.fetchStocktake(it) }
                mutableState.value = mutableState.value.copy(
                    busyLineId = null, session = latest ?: mutableState.value.session, message = successMessage
                )
                loadHistory()
                sessionId?.let { loadEvents(it) }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(busyLineId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    busyLineId = null, error = failure.message ?: "Stocktake action সম্পন্ন হয়নি।"
                )
            }
        }
    }
}
