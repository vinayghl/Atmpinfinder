package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pin_finder_prefs")

data class GameStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val bestTimeSeconds: Int = Int.MAX_VALUE,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0
) {
    val winPercentage: Float
        get() = if (gamesPlayed == 0) 0f else (gamesWon.toFloat() / gamesPlayed) * 100
}

data class AppSettings(
    val darkMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)

class PreferencesRepository(private val dataStore: DataStore<Preferences>) {
    private val GAMES_PLAYED = intPreferencesKey("games_played")
    private val GAMES_WON = intPreferencesKey("games_won")
    private val BEST_TIME = intPreferencesKey("best_time")
    private val CURRENT_STREAK = intPreferencesKey("current_streak")
    private val LONGEST_STREAK = intPreferencesKey("longest_streak")
    
    private val DARK_MODE = booleanPreferencesKey("dark_mode")
    private val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    private val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")

    val statsFlow: Flow<GameStats> = dataStore.data.map { prefs ->
        GameStats(
            gamesPlayed = prefs[GAMES_PLAYED] ?: 0,
            gamesWon = prefs[GAMES_WON] ?: 0,
            bestTimeSeconds = prefs[BEST_TIME] ?: Int.MAX_VALUE,
            currentStreak = prefs[CURRENT_STREAK] ?: 0,
            longestStreak = prefs[LONGEST_STREAK] ?: 0
        )
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            darkMode = prefs[DARK_MODE] ?: false,
            soundEnabled = prefs[SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[VIBRATION_ENABLED] ?: true
        )
    }

    suspend fun updateStats(won: Boolean, timeSeconds: Int) {
        dataStore.edit { prefs ->
            val played = (prefs[GAMES_PLAYED] ?: 0) + 1
            prefs[GAMES_PLAYED] = played
            
            if (won) {
                val wonCount = (prefs[GAMES_WON] ?: 0) + 1
                prefs[GAMES_WON] = wonCount
                
                val currentBest = prefs[BEST_TIME] ?: Int.MAX_VALUE
                if (timeSeconds < currentBest) {
                    prefs[BEST_TIME] = timeSeconds
                }
                
                val streak = (prefs[CURRENT_STREAK] ?: 0) + 1
                prefs[CURRENT_STREAK] = streak
                
                val longest = prefs[LONGEST_STREAK] ?: 0
                if (streak > longest) {
                    prefs[LONGEST_STREAK] = streak
                }
            } else {
                prefs[CURRENT_STREAK] = 0
            }
        }
    }

    suspend fun resetStats() {
        dataStore.edit { prefs ->
            prefs[GAMES_PLAYED] = 0
            prefs[GAMES_WON] = 0
            prefs[BEST_TIME] = Int.MAX_VALUE
            prefs[CURRENT_STREAK] = 0
            prefs[LONGEST_STREAK] = 0
        }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[DARK_MODE] = enabled }
    }

    suspend fun updateSound(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[SOUND_ENABLED] = enabled }
    }

    suspend fun updateVibration(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[VIBRATION_ENABLED] = enabled }
    }
}
