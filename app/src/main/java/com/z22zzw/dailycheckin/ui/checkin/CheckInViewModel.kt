package com.z22zzw.dailycheckin.ui.checkin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.z22zzw.dailycheckin.data.db.dao.HabitProgress
import com.z22zzw.dailycheckin.data.repository.CheckInRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CheckInUiState(
    val day: LocalDate = LocalDate.now(),
    val habits: List<HabitProgress> = emptyList(),
    val isLoading: Boolean = true,
    val showAddDialog: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInViewModel(
    private val repository: CheckInRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CheckInUiState())
    val uiState: StateFlow<CheckInUiState> = _uiState.asStateFlow()

    private val today = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.launch {
            today.flatMapLatest { day ->
                repository.observeProgress(day).map { day to it }
            }.collect { (day, habits) ->
                _uiState.update { it.copy(day = day, habits = habits, isLoading = false) }
            }
        }
    }

    fun refreshDate() {
        today.value = LocalDate.now()
    }

    fun checkIn(habitId: Long) {
        viewModelScope.launch {
            refreshDate()
            repository.checkIn(habitId)
        }
    }

    fun addHabit(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createHabit(name.trim())
            _uiState.value = _uiState.value.copy(showAddDialog = false)
        }
    }

    fun showAddDialog() { _uiState.value = _uiState.value.copy(showAddDialog = true) }
    fun dismissAddDialog() { _uiState.value = _uiState.value.copy(showAddDialog = false) }
}
