package edu.kmu.campustaxi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BookingState(
    val from: String = "",
    val to: String = "",
    val date: String = "",
    val time: String = "",
    val passengers: Int = 1,
    val note: String = "",
    val farewon: Int = 0,
    val loading: Boolean = false,
    val message: String? = null
)

class BookingModel : ViewModel() {
    private val mutableState = MutableStateFlow(BookingState())
    val state: StateFlow<BookingState> = mutableState.asStateFlow()
    fun update(from: String = state.value.from, to: String = state.value.to, date: String = state.value.date,
               time: String = state.value.time, passengers: Int = state.value.passengers, note: String = state.value.note) {
        mutableState.value = state.value.copy(from = from, to = to, date = date, time = time,
            passengers = passengers.coerceIn(1, 4), note = note, farewon = estimateFare(from, to))
    }
    fun estimateFare(from: String, to: String): Int = if (from.isBlank() || to.isBlank() || from == to) 0 else Domain.fareWon(3.2, 12)
    fun isValid(): Boolean = Domain.canBook(state.value.from, state.value.to, state.value.date, state.value.time)
    fun setLoading(loading: Boolean) { mutableState.value = state.value.copy(loading = loading) }
    fun setMessage(message: String?) { mutableState.value = state.value.copy(message = message) }
}
