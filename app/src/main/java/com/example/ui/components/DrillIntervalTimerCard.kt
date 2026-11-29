package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DrillTimerPhase
import com.example.data.model.PreloadedDrill
import com.example.ui.screens.SectionBorderCard
import com.example.ui.theme.BadordThemeExtras
import com.example.util.ToneBeepEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Drill Interval Timer with configurable Rounds, Work seconds, and Rest seconds,
 * powered by offline synthesized oscillator beeps (countdown, work, rest, complete),
 * and supporting pre-loaded home drills launched from Focus tab "Train This" cards.
 */
@Composable
fun DrillIntervalTimerCard(
    preloadedDrill: PreloadedDrill?,
    focusRequestId: Int,
    beepEngine: ToneBeepEngine,
    onClearPreloadedDrill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors

    var totalRounds by remember { mutableIntStateOf(5) }
    var workSeconds by remember { mutableIntStateOf(40) }
    var restSeconds by remember { mutableIntStateOf(20) }

    var phase by remember { mutableStateOf(DrillTimerPhase.IDLE) }
    var currentRound by remember { mutableIntStateOf(1) }
    var secondsRemaining by remember { mutableIntStateOf(workSeconds) }
    var isRunning by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }

    // Whenever a new Focus card drill is sent via "Train This", reset timer cleanly and configure sensible defaults
    LaunchedEffect(focusRequestId) {
        if (focusRequestId > 0 && preloadedDrill != null) {
            isRunning = false
            phase = DrillTimerPhase.IDLE
            currentRound = 1
            // Parse "4 × 45s" style reps if present, otherwise default to 5 rounds × 45s work / 15s rest (5-min home drill)
            val parsedMatch = Regex("""(\d+)\s*[×xX]\s*(\d+)\s*s""", RegexOption.IGNORE_CASE)
                .find(preloadedDrill.reps)
            if (parsedMatch != null) {
                totalRounds = (parsedMatch.groupValues[1].toIntOrNull() ?: 4).coerceIn(1, 20)
                workSeconds = (parsedMatch.groupValues[2].toIntOrNull() ?: 45).coerceIn(5, 180)
                restSeconds = 15
            } else {
                totalRounds = 5
                workSeconds = 45
                restSeconds = 15
            }
            secondsRemaining = workSeconds
        }
    }

    // Pause cleanly if leaving Train tab
    DisposableEffect(Unit) {
        onDispose {
            isRunning = false
        }
    }

    // Core 1-second interval tick engine with synthesized oscillator beeps
    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect

        if (phase == DrillTimerPhase.IDLE || phase == DrillTimerPhase.COMPLETE) {
            currentRound = 1
            phase = DrillTimerPhase.COUNTDOWN
            secondsRemaining = 3
            if (!isMuted) beepEngine.playCountdownBeep()
        }

        while (isActive && isRunning) {
            delay(1000L)
            if (!isRunning) break

            if (secondsRemaining > 1) {
                secondsRemaining -= 1
                // Play countdown oscillator beep during 3-2-1 countdown and last 3 seconds of Work/Rest
                if (!isMuted && (phase == DrillTimerPhase.COUNTDOWN || secondsRemaining in 1..3)) {
                    beepEngine.playCountdownBeep()
                }
            } else {
                // Phase transition
                when (phase) {
                    DrillTimerPhase.COUNTDOWN -> {
                        phase = DrillTimerPhase.WORK
                        secondsRemaining = workSeconds
                        if (!isMuted) beepEngine.playWorkStartBeep()
                    }
                    DrillTimerPhase.WORK -> {
                        if (currentRound >= totalRounds) {
                            phase = DrillTimerPhase.COMPLETE
                            secondsRemaining = 0
                            isRunning = false
                            if (!isMuted) beepEngine.playCompleteChime()
                        } else if (restSeconds > 0) {
                            phase = DrillTimerPhase.REST
                            secondsRemaining = restSeconds
                            if (!isMuted) beepEngine.playRestStartBeep()
                        } else {
                            currentRound += 1
                            phase = DrillTimerPhase.WORK
                            secondsRemaining = workSeconds
                            if (!isMuted) beepEngine.playWorkStartBeep()
                        }
                    }
                    DrillTimerPhase.REST -> {
                        currentRound += 1
                        phase = DrillTimerPhase.WORK
                        secondsRemaining = workSeconds
                        if (!isMuted) beepEngine.playWorkStartBeep()
                    }
                    else -> {
                        isRunning = false
                    }
                }
            }
        }
    }

    val phaseDuration = when (phase) {
        DrillTimerPhase.COUNTDOWN -> 3
        DrillTimerPhase.WORK -> workSeconds
        DrillTimerPhase.REST -> restSeconds.coerceAtLeast(1)
        DrillTimerPhase.IDLE -> workSeconds
        DrillTimerPhase.COMPLETE -> 1
    }
    val progressFraction = when (phase) {
        DrillTimerPhase.IDLE -> 0f
        DrillTimerPhase.COMPLETE -> 1f
        else -> (1f - secondsRemaining.toFloat() / phaseDuration.coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    SectionBorderCard(
        highlighted = isRunning || preloadedDrill != null,
        modifier = modifier.testTag("drill_interval_timer_card")
    ) {
        // Header + Mute toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = extras.accent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "OSCILLATOR BEEP TIMER",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                    Text(
                        text = "Drill Interval Timer",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .clickable { isMuted = !isMuted }
                    .testTag("timer_mute_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute timer beeps" else "Mute timer beeps",
                    tint = if (isMuted) extras.textMuted else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Pre-loaded Home Drill Banner (from Focus tab "Train This")
        if (preloadedDrill != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(extras.accentSoft)
                    .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                    .padding(12.dp)
                    .testTag("preloaded_drill_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(extras.accent)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = preloadedDrill.cue.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        Text(
                            text = preloadedDrill.zoneLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.accent
                        )
                    }
                    IconButton(
                        onClick = onClearPreloadedDrill,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("clear_preloaded_drill_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear loaded drill",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preloadedDrill.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = preloadedDrill.drill,
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "TARGET: ${preloadedDrill.reps}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main Timer Display Box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (phase == DrillTimerPhase.WORK) extras.accent else extras.border,
                    RoundedCornerShape(8.dp)
                )
                .padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when (phase) {
                                DrillTimerPhase.WORK -> extras.accent
                                DrillTimerPhase.COMPLETE -> extras.mastered
                                else -> extras.subtleSurface
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = phase.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (phase) {
                            DrillTimerPhase.WORK, DrillTimerPhase.COMPLETE -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.testTag("timer_phase_label")
                    )
                }
                Text(
                    text = "ROUND $currentRound / $totalRounds",
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.textMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val shownSeconds = if (phase == DrillTimerPhase.IDLE) workSeconds else secondsRemaining
            Text(
                text = formatClock(shownSeconds),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 52.sp,
                    lineHeight = 56.sp
                ),
                color = if (phase == DrillTimerPhase.WORK) extras.accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("timer_clock_readout")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 1px hairline GPU scaleX progress bar
            ScaleXProgressBar(
                progress = progressFraction,
                trackColor = extras.border,
                fillColor = if (phase == DrillTimerPhase.COMPLETE) extras.mastered else extras.accent,
                height = 4.dp,
                cornerRadius = 0.dp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Config Steppers: Rounds | Work | Rest
        val canEditConfig = !isRunning && (phase == DrillTimerPhase.IDLE || phase == DrillTimerPhase.COMPLETE)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimerConfigStepper(
                label = "ROUNDS",
                valueText = "$totalRounds",
                enabled = canEditConfig,
                onDecrement = { totalRounds = (totalRounds - 1).coerceAtLeast(1) },
                onIncrement = { totalRounds = (totalRounds + 1).coerceAtMost(20) },
                tagPrefix = "timer_rounds",
                modifier = Modifier.weight(1f)
            )
            TimerConfigStepper(
                label = "WORK",
                valueText = "${workSeconds}s",
                enabled = canEditConfig,
                onDecrement = {
                    workSeconds = (workSeconds - 5).coerceAtLeast(5)
                    if (phase == DrillTimerPhase.IDLE) secondsRemaining = workSeconds
                },
                onIncrement = {
                    workSeconds = (workSeconds + 5).coerceAtMost(180)
                    if (phase == DrillTimerPhase.IDLE) secondsRemaining = workSeconds
                },
                tagPrefix = "timer_work",
                modifier = Modifier.weight(1f)
            )
            TimerConfigStepper(
                label = "REST",
                valueText = "${restSeconds}s",
                enabled = canEditConfig,
                onDecrement = { restSeconds = (restSeconds - 5).coerceAtLeast(0) },
                onIncrement = { restSeconds = (restSeconds + 5).coerceAtMost(120) },
                tagPrefix = "timer_rest",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Start/Pause + Reset Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { isRunning = !isRunning },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("timer_start_pause_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) MaterialTheme.colorScheme.onBackground else extras.accent,
                    contentColor = if (isRunning) MaterialTheme.colorScheme.background else Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isRunning -> "Pause"
                        phase == DrillTimerPhase.IDLE || phase == DrillTimerPhase.COMPLETE -> "Start Timer"
                        else -> "Resume"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .clickable {
                        isRunning = false
                        phase = DrillTimerPhase.IDLE
                        currentRound = 1
                        secondsRemaining = workSeconds
                    }
                    .padding(horizontal = 16.dp)
                    .testTag("timer_reset_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Replay,
                    contentDescription = "Reset timer",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TimerConfigStepper(
    label: String,
    valueText: String,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, extras.border, RoundedCornerShape(6.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else extras.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                    .clickable(enabled = enabled, onClick = onDecrement)
                    .testTag("${tagPrefix}_dec"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Decrease $label",
                    tint = if (enabled) MaterialTheme.colorScheme.onSurface else extras.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                    .clickable(enabled = enabled, onClick = onIncrement)
                    .testTag("${tagPrefix}_inc"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Increase $label",
                    tint = if (enabled) MaterialTheme.colorScheme.onSurface else extras.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format("%02d:%02d", mins, secs)
}
