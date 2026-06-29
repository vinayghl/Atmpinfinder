package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.PreferencesRepository
import com.example.data.dataStore
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.ViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val repository = PreferencesRepository(dataStore)
        val factory = ViewModelFactory(repository)

        setContent {
            val appViewModel: AppViewModel = viewModel(factory = factory)
            val settings by appViewModel.settings.collectAsState()
            val stats by appViewModel.stats.collectAsState()

            MyApplicationTheme(darkTheme = settings?.darkMode ?: false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val gameViewModel: GameViewModel = viewModel(factory = factory)

                    NavHost(navController = navController, startDestination = Routes.HOME) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                onPlayClick = { navController.navigate(Routes.DIFFICULTY) },
                                onHowToPlayClick = { navController.navigate(Routes.HOW_TO_PLAY) },
                                onStatsClick = { navController.navigate(Routes.STATS) },
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) }
                            )
                        }
                        composable(Routes.DIFFICULTY) {
                            DifficultyScreen(
                                onBackClick = { navController.popBackStack() },
                                onDifficultySelected = { diff ->
                                    gameViewModel.startGame(diff)
                                    navController.navigate(Routes.GAME) {
                                        popUpTo(Routes.HOME)
                                    }
                                }
                            )
                        }
                        composable(Routes.HOW_TO_PLAY) {
                            HowToPlayScreen(onBackClick = { navController.popBackStack() })
                        }
                        composable(Routes.STATS) {
                            stats?.let {
                                StatsScreen(stats = it, onBackClick = { navController.popBackStack() })
                            }
                        }
                        composable(Routes.SETTINGS) {
                            settings?.let {
                                SettingsScreen(
                                    settings = it,
                                    onBackClick = { navController.popBackStack() },
                                    onDarkModeToggle = { appViewModel.setDarkMode(it) },
                                    onSoundToggle = { appViewModel.setSound(it) },
                                    onVibrationToggle = { appViewModel.setVibration(it) },
                                    onResetStats = { appViewModel.resetStats() }
                                )
                            }
                        }
                        composable(Routes.GAME) {
                            val gameState by gameViewModel.uiState.collectAsState()
                            GameScreen(
                                state = gameState,
                                soundEnabled = settings?.soundEnabled ?: true,
                                onInputDigit = gameViewModel::inputDigit,
                                onClearInput = gameViewModel::clearInput,
                                onSubmitGuess = gameViewModel::submitGuess,
                                onNewGame = {
                                    gameViewModel.startGame(gameState.difficulty)
                                },
                                onHomeClick = {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.HOME) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
