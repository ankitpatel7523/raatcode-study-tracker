package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.alarm.SoundEffectManager
import com.example.data.FunnySound
import com.example.ui.components.PythonQuizCard
import com.example.ui.viewmodel.AlarmOverlayState
import kotlin.random.Random

@Composable
fun AlarmRingingOverlay(
    state: AlarmOverlayState,
    aiQuizLoading: Boolean = false,
    onRefreshQuiz: () -> Unit,
    onGenerateAiQuiz: () -> Unit = {},
    onQuizAttempt: (selectedIndex: Int, correct: Boolean) -> Unit = { _, _ -> },
    onSolvedDismiss: () -> Unit,
    onSnoozeCaught: () -> Unit
) {
    val context = LocalContext.current
    // Keep user solving quiz on back press (play funny cry sound instead of bypassing alarm!)
    BackHandler {
        SoundEffectManager.playWrongAnswer(context, FunnySound.RONA)
    }

    var selectedIndex by remember(state.quiz.id) { mutableStateOf<Int?>(null) }
    var isCorrect by remember(state.quiz.id) { mutableStateOf<Boolean?>(null) }
    var feedback by remember(state.quiz.id) { mutableStateOf<String?>(null) }

    var snoozeDodges by remember { mutableIntStateOf(0) }
    var snoozePosX by remember { mutableStateOf(0.5f) }
    var snoozePosY by remember { mutableStateOf(0.45f) }
    val taunts = remember {
        listOf(
            "Snooze button pakad ke dikhao!",
            "Bhaag gaya! Padhai kar le bhai!",
            "Haha! Itni aasani se neend nahi!",
            "Python quiz solve karo, seedha banda bano!",
            "Snooze bol raha hai: 'Main nahi aaunga!'",
            "Giggle! Almost pakad liya tha!",
            "Bas 1 aur dodge… ya quiz solve kar lo!",
            "Okay thak gaya! Ab tap karo 5 min ke liye!"
        )
    }
    val currentTaunt = taunts[snoozeDodges.coerceAtMost(taunts.lastIndex)]

    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(520),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pulsing Alarm Header
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.22f),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .size(72.dp)
                    .scale(pulseScale)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AlarmOn,
                        contentDescription = "Study alarm ringing",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PADHAI KA ALARM!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Playing: ${state.sound.displayName} (${state.sound.hindiLabel})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = "Alarm band karne ke liye Python quiz sahi solve karo!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Quiz Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    PythonQuizCard(
                        question = state.quiz,
                        selectedIndex = selectedIndex,
                        onSelectOption = { idx ->
                            selectedIndex = idx
                            val ok = idx == state.quiz.correctIndex
                            onQuizAttempt(idx, ok)
                            if (ok) {
                                isCorrect = true
                                feedback = "BOOM! Sahi jawab — ${state.quiz.explanation}"
                                onSolvedDismiss()
                            } else {
                                isCorrect = false
                                feedback = "Galat jawab! Rona band nahi hoga — dobara try karo!"
                                SoundEffectManager.playWrongAnswer(context, FunnySound.RONA)
                            }
                        },
                        feedbackMessage = feedback,
                        isCorrect = isCorrect
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefreshQuiz,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("alarm_new_quiz_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Naya Sawal")
                        }
                        Button(
                            onClick = onGenerateAiQuiz,
                            enabled = !aiQuizLoading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("alarm_ai_quiz_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.tertiary
                            )
                        ) {
                            Text(if (aiQuizLoading) "Loading..." else "AI Fresh Quiz")
                        }
                    }
                }
            }

            // Runaway Snooze Arena
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsRun,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Bhaagne Wala Snooze",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Dodged: $snoozeDodges",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = currentTaunt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerLowest,
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        val density = LocalDensity.current
                        val buttonWidthDp = 152.dp
                        val buttonHeightDp = 50.dp
                        val maxXPx = with(density) { (maxWidth - buttonWidthDp - 12.dp).coerceAtLeast(0.dp).roundToPx() }
                        val maxYPx = with(density) { (maxHeight - buttonHeightDp - 12.dp).coerceAtLeast(0.dp).roundToPx() }

                        val targetOffset = IntOffset(
                            x = (maxXPx * snoozePosX).toInt() + with(density) { 6.dp.roundToPx() },
                            y = (maxYPx * snoozePosY).toInt() + with(density) { 6.dp.roundToPx() }
                        )
                        val animatedOffset by animateIntOffsetAsState(
                            targetValue = targetOffset,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
                            label = "runaway_snooze_offset"
                        )

                        Button(
                            onClick = {
                                if (snoozeDodges < 7) {
                                    snoozeDodges++
                                    // Jump far from current position
                                    val nextX = if (snoozePosX > 0.5f) Random.nextFloat() * 0.35f else 0.65f + Random.nextFloat() * 0.35f
                                    val nextY = if (snoozePosY > 0.5f) Random.nextFloat() * 0.35f else 0.65f + Random.nextFloat() * 0.35f
                                    snoozePosX = nextX.coerceIn(0f, 1f)
                                    snoozePosY = nextY.coerceIn(0f, 1f)
                                    SoundEffectManager.playSnoozeDodge(context)
                                } else {
                                    onSnoozeCaught()
                                }
                            },
                            modifier = Modifier
                                .offset { animatedOffset }
                                .width(buttonWidthDp)
                                .height(buttonHeightDp)
                                .testTag("runaway_snooze_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (snoozeDodges >= 7) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                contentColor = if (snoozeDodges >= 7) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        ) {
                            Text(
                                text = if (snoozeDodges >= 7) "Snooze 5m" else "Snooze (+5m)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
