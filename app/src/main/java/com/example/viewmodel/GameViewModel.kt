package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Difficulty(val title: String, val timeLimitSeconds: Int) {
    EASY("Easy", 360),
    MEDIUM("Medium", 240),
    HARD("Hard", 120)
}

data class Guess(
    val digits: String,
    val correctPosition: Int,
    val wrongPosition: Int
)

enum class GameStatus {
    IDLE, PLAYING, WON, LOST
}

data class GameState(
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val hiddenPin: String = "",
    val currentInput: String = "",
    val history: List<Guess> = emptyList(),
    val remainingTimeSeconds: Int = 0,
    val status: GameStatus = GameStatus.IDLE,
    val shakeError: Boolean = false
)

class GameViewModel(
    private val repository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameState())
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun startGame(difficulty: Difficulty) {
        timerJob?.cancel()
        val pin = (1000..9999).random().toString() // Generates 4-digit PIN
        _uiState.value = GameState(
            difficulty = difficulty,
            hiddenPin = pin,
            remainingTimeSeconds = difficulty.timeLimitSeconds,
            status = GameStatus.PLAYING
        )
        startTimer()
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (_uiState.value.remainingTimeSeconds > 0 && _uiState.value.status == GameStatus.PLAYING) {
                delay(1000)
                _uiState.value = _uiState.value.copy(
                    remainingTimeSeconds = _uiState.value.remainingTimeSeconds - 1
                )
                if (_uiState.value.remainingTimeSeconds <= 0) {
                    endGame(won = false)
                }
            }
        }
    }

    fun inputDigit(digit: Int) {
        val current = _uiState.value.currentInput
        if (current.length < 4 && _uiState.value.status == GameStatus.PLAYING) {
            _uiState.value = _uiState.value.copy(
                currentInput = current + digit,
                shakeError = false
            )
        }
    }

    fun clearInput() {
        if (_uiState.value.status == GameStatus.PLAYING) {
            _uiState.value = _uiState.value.copy(currentInput = "")
        }
    }

    fun submitGuess() {
        val state = _uiState.value
        if (state.status != GameStatus.PLAYING) return
        if (state.currentInput.length != 4) {
            // Trigger shake
            viewModelScope.launch {
                _uiState.value = state.copy(shakeError = true)
                delay(300)
                _uiState.value = _uiState.value.copy(shakeError = false)
            }
            return
        }

        val guessStr = state.currentInput
        val targetStr = state.hiddenPin

        var correctPos = 0
        var wrongPos = 0

        val targetMatched = BooleanArray(4)
        val guessMatched = BooleanArray(4)

        // First pass: correct positions
        for (i in 0..3) {
            if (guessStr[i] == targetStr[i]) {
                correctPos++
                targetMatched[i] = true
                guessMatched[i] = true
            }
        }

        // Second pass: wrong positions
        for (i in 0..3) {
            if (!guessMatched[i]) {
                for (j in 0..3) {
                    if (!targetMatched[j] && guessStr[i] == targetStr[j]) {
                        wrongPos++
                        targetMatched[j] = true
                        break
                    }
                }
            }
        }

        val newGuess = Guess(guessStr, correctPos, wrongPos)
        val newHistory = listOf(newGuess) + state.history

        if (correctPos == 4) {
            _uiState.value = state.copy(
                history = newHistory,
                currentInput = "",
            )
            endGame(won = true)
        } else {
            _uiState.value = state.copy(
                history = newHistory,
                currentInput = ""
            )
        }
    }

    private fun endGame(won: Boolean) {
        timerJob?.cancel()
        val timeTaken = _uiState.value.difficulty.timeLimitSeconds - _uiState.value.remainingTimeSeconds
        _uiState.value = _uiState.value.copy(
            status = if (won) GameStatus.WON else GameStatus.LOST
        )
        viewModelScope.launch {
            repository.updateStats(won = won, timeSeconds = timeTaken)
        }
    }
}
