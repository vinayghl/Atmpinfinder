package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val repository: PreferencesRepository
) : ViewModel() {

    val stats = repository.statsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val settings = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun resetStats() {
        viewModelScope.launch {
            repository.resetStats()
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDarkMode(enabled)
        }
    }

    fun setSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSound(enabled)
        }
    }

    fun setVibration(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateVibration(enabled)
        }
    }
}
