package edu.kmu.campustaxi

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class BookingState(
    val draft: Draft = Draft(),
    val route: Preview? = null,
    val busy: Boolean = false,
    val message: String = "Choose the two places, then preview.",
    val id: String? = null,
    val request: Request? = null,
    val trip: Trip? = null
)

class BookingModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val services = app as TaxiApp
    val uid = requireNotNull(services.auth.currentUser).uid
    private val dao = services.db.dao()
    private val gson = Gson()
    private val routes = Routes()
    private val _state = MutableStateFlow(
        BookingState(
            busy = true,
            draft = saved.get<String>("draft")?.let { gson.fromJson(it, Draft::class.java) } ?: Draft()
        )
    )
    val state = _state.asStateFlow()
    val history = dao.history(uid).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val largeText = app.largeText().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var routeJob: Job? = null
    private var tripJob: Job? = null
    private var revision = 0

    init {
        viewModelScope.launch {
            val pending = dao.pending(uid)
            if (pending != null) {
                _state.update {
                    it.copy(
                        id = pending.id,
                        request = gson.fromJson(pending.requestJson, Request::class.java),
                        message = "Restored request. Retry/reconcile if its outcome is unknown."
                    )
                }
                watch(pending.id)
            }
            _state.update { it.copy(busy = false) }
        }
    }

    fun change(draft: Draft) {
        if (_state.value.id != null || (_state.value.busy && routeJob?.isActive != true)) return
        routeJob?.cancel()
        revision++
        saved["draft"] = gson.toJson(draft)
        _state.update { it.copy(draft = draft, busy = false, route = null, message = "Draft changed. Preview again.") }
    }

    fun preview() {
        if (_state.value.id != null || _state.value.busy) return
        routeJob?.cancel()
        val expectedRevision = ++revision
        val draft = _state.value.draft
        routeJob = viewModelScope.launch {
            _state.update { it.copy(busy = true, route = null, message = "Loading route...") }
            try {
                val route = routes.preview(Catalog.places[draft.pickup], Catalog.places[draft.destination])
                if (expectedRevision == revision) {
                    _state.update {
                        it.copy(
                            busy = false,
                            route = route,
                            message = if (route == null) "No route: choose different places." else "Route ready. Review and book."
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (expectedRevision == revision) {
                    _state.update { it.copy(busy = false, route = null, message = "Route failed. Check connection and retry.") }
                }
            }
        }
    }

    override fun onCleared() {
        routeJob?.cancel()
        tripJob?.cancel()
        super.onCleared()
    }

    fun book() {
        val current = _state.value
        if (current.busy || (current.id == null && current.route == null)) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val draft = current.draft
                val from = Catalog.places[draft.pickup]
                val to = Catalog.places[draft.destination]
                val id = current.id ?: UUID.randomUUID().toString()
                val request = current.request ?: Request(
                    from.label,
                    to.label,
                    rides[draft.ride].id,
                    draft.passengers,
                    from.lat,
                    from.lon,
                    to.lat,
                    to.lon
                )
                dao.savePending(Pending(uid, id, gson.toJson(request)))
                _state.update { it.copy(id = id, request = request) }
                services.cloud.submit(uid, id, request)
                _state.update { it.copy(message = "Request received. Waiting for dispatcher.") }
                watch(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update {
                    it.copy(message = "Outcome uncertain. Check connection/rules, then Retry/reconcile. Do not start another booking.")
                }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    private fun watch(id: String) {
        tripJob?.cancel()
        tripJob = viewModelScope.launch {
            try {
                services.cloud.observe(uid, id).collect { trip ->
                    _state.update { it.copy(trip = trip) }
                    if (trip != null && trip.status in terminalStatuses) {
                        val request = requireNotNull(_state.value.request)
                        val old = dao.find(uid, id)
                        dao.save(
                            HistoryRow(
                                uid,
                                id,
                                gson.toJson(request),
                                gson.toJson(trip),
                                old?.paid ?: false,
                                old?.savedAt ?: System.currentTimeMillis()
                            )
                        )
                        _state.update { it.copy(message = "${trip.status}. Open Activity for the record.") }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(message = "Status unavailable. Last received status may be stale. Retry/reconcile.") }
            }
        }
    }

    fun cancel() {
        val current = _state.value
        val id = current.id ?: return
        if (current.busy || !canCancel(current.trip?.status ?: "SEARCHING")) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                services.cloud.cancel(uid, id)
                _state.update { it.copy(message = "Cancellation requested. Waiting for dispatcher decision.") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(message = "Cancellation uncertain. Retry cancellation with the same trip ID.") }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun newBooking() {
        if (_state.value.trip?.status !in terminalStatuses || _state.value.busy) return
        viewModelScope.launch {
            dao.clearPending(uid)
            tripJob?.cancel()
            _state.value = BookingState(draft = _state.value.draft)
        }
    }

    fun pay(row: HistoryRow, fail: Boolean) {
        if (gson.fromJson(row.tripJson, Trip::class.java).status != "COMPLETED" || row.paid) return
        viewModelScope.launch {
            if (fail) {
                _state.update { it.copy(message = "Demo payment failed. Retry from the same receipt.") }
            } else {
                dao.pay(uid, row.id)
                _state.update { it.copy(message = "Demo payment marked Paid. No money charged.") }
            }
        }
    }

    fun large(enabled: Boolean) {
        viewModelScope.launch { services.saveLargeText(enabled) }
    }
}
