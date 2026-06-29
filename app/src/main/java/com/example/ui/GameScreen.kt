package com.example.ui

import androidx.compose.animation.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.GameState
import com.example.viewmodel.GameStatus
import com.example.viewmodel.Guess
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Home

@Composable
fun GameScreen(
    state: GameState,
    soundEnabled: Boolean,
    onInputDigit: (Int) -> Unit,
    onClearInput: () -> Unit,
    onSubmitGuess: () -> Unit,
    onNewGame: () -> Unit,
    onHomeClick: () -> Unit
) {
    val soundManager = rememberSoundManager()

    LaunchedEffect(state.remainingTimeSeconds) {
        if (state.status == GameStatus.PLAYING) {
            if (state.remainingTimeSeconds in 1..10) {
                soundManager.playWarning(soundEnabled)
            } else if (state.remainingTimeSeconds > 0) {
                soundManager.playTick(soundEnabled)
            }
        }
    }

    LaunchedEffect(state.status) {
        if (state.status == GameStatus.WON) {
            soundManager.playWin(soundEnabled)
        } else if (state.status == GameStatus.LOST) {
            soundManager.playLose(soundEnabled)
        }
    }

    val timerColor by animateColorAsState(
        targetValue = when {
            state.remainingTimeSeconds > state.difficulty.timeLimitSeconds / 2 -> MaterialTheme.colorScheme.primary
            state.remainingTimeSeconds > state.difficulty.timeLimitSeconds / 4 -> Color(0xFFE65100) // Orange
            else -> MaterialTheme.colorScheme.error // Red
        },
        animationSpec = tween(500),
        label = "Timer Color"
    )

    val backgroundGradient = androidx.compose.ui.graphics.Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            MaterialTheme.colorScheme.background
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = backgroundGradient)
            .systemBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onHomeClick,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .size(48.dp)
            ) {
                Icon(androidx.compose.material.icons.Icons.Default.Home, contentDescription = "Home", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(
                        text = "REMAINING TIME",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Text(
                        text = String.format("%02d:%02d", state.remainingTimeSeconds / 60, state.remainingTimeSeconds % 60),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = timerColor
                    )
                }
            }
            
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "DIFFICULTY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Text(
                        text = state.difficulty.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // History
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("GUESS HISTORY", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${state.history.size} ATTEMPTS", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(state.history) { guess ->
                        GuessHistoryItem(guess)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Input Fields (with shake animation)
        val shakeOffset = remember { androidx.compose.animation.core.Animatable(0f) }
        val coroutineScope = rememberCoroutineScope()
        
        LaunchedEffect(state.shakeError) {
            if (state.shakeError) {
                shakeOffset.animateTo(10f, animationSpec = tween(50))
                shakeOffset.animateTo(-10f, animationSpec = tween(50))
                shakeOffset.animateTo(10f, animationSpec = tween(50))
                shakeOffset.animateTo(0f, animationSpec = tween(50))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = shakeOffset.value },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0..3) {
                val digit = state.currentInput.getOrNull(i)?.toString() ?: ""
                val isFilled = digit.isNotEmpty()
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(56.dp, 64.dp)
                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp))
                        .border(
                            2.dp, 
                            if (isFilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, 
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFilled) digit else "_",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFilled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Keypad
        if (state.status == GameStatus.PLAYING) {
            Keypad(
                onDigit = {
                    soundManager.playClick(soundEnabled)
                    onInputDigit(it)
                },
                onClear = {
                    soundManager.playClick(soundEnabled)
                    onClearInput()
                }
            )
            
            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        soundManager.playClick(soundEnabled)
                        onNewGame()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text("New Game", fontWeight = FontWeight.Bold)
                }
                
                Button(
                    onClick = {
                        soundManager.playSubmit(soundEnabled)
                        onSubmitGuess()
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Submit Guess", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // End Game View
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (state.status == GameStatus.WON) "PIN Cracked! 🎉" else "Time's Up! 😢",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (state.status == GameStatus.LOST) {
                    Text("The PIN was: ${state.hiddenPin}", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (state.status == GameStatus.WON) {
                    val timeTaken = state.difficulty.timeLimitSeconds - state.remainingTimeSeconds
                    Text("Time taken: ${timeTaken}s", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(onClick = onHomeClick) {
                        Text("Home")
                    }
                    Button(onClick = onNewGame) {
                        Text("Play Again")
                    }
                }
            }
        }
    }
}

@Composable
fun GuessHistoryItem(guess: Guess) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = guess.digits.map { it }.joinToString(" "),
            fontFamily = FontFamily.Monospace,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Exact: ${guess.correctPosition}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Partial: ${guess.wrongPosition}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
}

@Composable
fun Keypad(
    onDigit: (Int) -> Unit,
    onClear: () -> Unit
) {
    val keys = listOf(
        "1", "2", "3",
        "4", "5", "6",
        "7", "8", "9",
        "CLEAR", "0", "N/A"
    )
    
    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (row in 0..3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (col in 0..2) {
                    val key = keys[row * 3 + col]
                    if (key == "N/A") {
                        Spacer(modifier = Modifier.weight(1f))
                    } else if (key == "CLEAR") {
                        KeypadButton(
                            text = "",
                            icon = Icons.Default.Backspace,
                            onClick = onClear,
                            modifier = Modifier.weight(1f),
                            isSpecial = true
                        )
                    } else {
                        KeypadButton(
                            text = key,
                            onClick = { onDigit(key.toInt()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KeypadButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    isSpecial: Boolean = false
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .background(
                if (isSpecial) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                RoundedCornerShape(16.dp)
            )
            .border(
                if (isSpecial) 0.dp else 1.dp,
                if (isSpecial) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(
                text = text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
