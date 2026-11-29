package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ExerciseMode
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutRoutine
import com.example.ui.theme.BadordThemeExtras
import com.example.util.ToneBeepEngine
import kotlinx.coroutines.delay
import java.util.Locale

private enum class RunnerStage {
    ACTIVE_SET,
    REST,
    SUMMARY
}

@Composable
fun WorkoutRunnerModal(
    routine: WorkoutRoutine,
    beepEngine: ToneBeepEngine,
    onSpeakCue: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onCompleteAndLog: (durationSeconds: Int, effortRating: Int, completedSets: Int, totalSets: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    val exercises = routine.exercises
    if (exercises.isEmpty()) {
        onDismiss()
        return
    }

    var stage by remember(routine.id) { mutableStateOf(RunnerStage.ACTIVE_SET) }
    var exerciseIndex by remember(routine.id) { mutableIntStateOf(0) }
    var setNumber by remember(routine.id) { mutableIntStateOf(1) }
    var completedSetKeys by remember(routine.id) { mutableStateOf(emptySet<String>()) }
    var elapsedSeconds by remember(routine.id) { mutableIntStateOf(0) }
    var isPaused by remember(routine.id) { mutableStateOf(false) }
    var voiceCueEnabled by remember(routine.id) { mutableStateOf(true) }
    var timedSetRunning by remember(routine.id) { mutableStateOf(false) }
    var remainingSeconds by remember(routine.id) {
        mutableIntStateOf(
            if (exercises.first().mode == ExerciseMode.TIMED) exercises.first().targetValue else 0
        )
    }
    var effortRating by remember(routine.id) { mutableIntStateOf(4) }
    var showEndEarlyOptions by remember(routine.id) { mutableStateOf(false) }

    val currentExercise = exercises[exerciseIndex.coerceIn(0, exercises.lastIndex)]
    val totalSets = routine.totalSets.coerceAtLeast(1)

    // Compute what comes directly after the current set
    val nextStepPair: Pair<WorkoutExercise, Int>? = remember(exerciseIndex, setNumber, exercises) {
        if (setNumber < currentExercise.sets) {
            currentExercise to (setNumber + 1)
        } else if (exerciseIndex + 1 < exercises.size) {
            exercises[exerciseIndex + 1] to 1
        } else {
            null
        }
    }

    // Always clean up TTS when leaving the runner
    DisposableEffect(Unit) {
        onDispose {
            onStopSpeech()
        }
    }

    // Announce opening exercise when voice cue is on
    LaunchedEffect(routine.id) {
        if (voiceCueEnabled) {
            onSpeakCue("Starting ${routine.name}. First exercise: ${currentExercise.name}.")
        }
    }

    // Total workout elapsed clock
    LaunchedEffect(stage, isPaused) {
        while (stage != RunnerStage.SUMMARY && !isPaused) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    fun advanceFromActiveSet(markCurrentChecked: Boolean) {
        if (markCurrentChecked) {
            completedSetKeys = completedSetKeys + "$exerciseIndex:$setNumber"
        }
        val next = nextStepPair
        if (next == null) {
            stage = RunnerStage.SUMMARY
            timedSetRunning = false
            beepEngine.playCompleteChime()
            if (voiceCueEnabled) {
                onSpeakCue("Workout complete. Great work.")
            }
            return
        }

        val restSec = currentExercise.restSeconds
        if (restSec > 0) {
            stage = RunnerStage.REST
            timedSetRunning = false
            remainingSeconds = restSec
            beepEngine.playRestStartBeep()
            if (voiceCueEnabled) {
                val nextLabel = if (next.first.id == currentExercise.id) {
                    "Set ${next.second} of ${next.first.name}"
                } else {
                    next.first.name
                }
                onSpeakCue("Rest $restSec seconds. Next up: $nextLabel.")
            }
        } else {
            // Zero rest -> jump directly into next set
            val nextExIdx = exercises.indexOfFirst { it.id == next.first.id }.coerceAtLeast(0)
            exerciseIndex = nextExIdx
            setNumber = next.second
            stage = RunnerStage.ACTIVE_SET
            remainingSeconds = if (next.first.mode == ExerciseMode.TIMED) next.first.targetValue else 0
            timedSetRunning = next.first.mode == ExerciseMode.TIMED
            beepEngine.playWorkStartBeep()
            if (voiceCueEnabled) {
                onSpeakCue("${next.first.name}, set ${next.second}.")
            }
        }
    }

    fun startNextSetAfterRest() {
        val next = nextStepPair
        if (next == null) {
            stage = RunnerStage.SUMMARY
            beepEngine.playCompleteChime()
            return
        }
        val nextExIdx = exercises.indexOfFirst { it.id == next.first.id }.coerceAtLeast(0)
        exerciseIndex = nextExIdx
        setNumber = next.second
        stage = RunnerStage.ACTIVE_SET
        remainingSeconds = if (next.first.mode == ExerciseMode.TIMED) next.first.targetValue else 0
        timedSetRunning = next.first.mode == ExerciseMode.TIMED
        beepEngine.playWorkStartBeep()
        if (voiceCueEnabled) {
            onSpeakCue("${next.first.name}, set ${next.second}.")
        }
    }

    // Countdown timer loop for REST and TIMED active sets
    LaunchedEffect(stage, isPaused, timedSetRunning, exerciseIndex, setNumber) {
        val shouldTick = !isPaused && (
            stage == RunnerStage.REST ||
                (stage == RunnerStage.ACTIVE_SET && currentExercise.mode == ExerciseMode.TIMED && timedSetRunning)
            )
        if (!shouldTick) return@LaunchedEffect

        while (remainingSeconds > 0) {
            if (remainingSeconds in 1..3) {
                beepEngine.playCountdownBeep()
            }
            delay(1000L)
            remainingSeconds -= 1
        }

        if (stage == RunnerStage.REST) {
            startNextSetAfterRest()
        } else if (stage == RunnerStage.ACTIVE_SET && currentExercise.mode == ExerciseMode.TIMED) {
            advanceFromActiveSet(markCurrentChecked = true)
        }
    }

    BackHandler {
        if (stage == RunnerStage.SUMMARY) {
            onStopSpeech()
            onDismiss()
        } else {
            showEndEarlyOptions = !showEndEarlyOptions
        }
    }

    Dialog(
        onDismissRequest = {
            if (stage == RunnerStage.SUMMARY) {
                onStopSpeech()
                onDismiss()
            } else {
                showEndEarlyOptions = true
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("workout_runner_modal"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .modalPopEntrance(durationMs = 150)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = routine.focusTag.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.accent
                        )
                        Text(
                            text = routine.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = formatMmSs(elapsedSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Voice Cue Toggle
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (voiceCueEnabled) extras.accentSoft else MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    if (voiceCueEnabled) extras.accent else extras.border,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    voiceCueEnabled = !voiceCueEnabled
                                    if (!voiceCueEnabled) onStopSpeech()
                                }
                                .testTag("runner_voice_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (voiceCueEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (voiceCueEnabled) "Disable voice cues" else "Enable voice cues",
                                tint = if (voiceCueEnabled) extras.accent else extras.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (stage == RunnerStage.SUMMARY) {
                                        onStopSpeech()
                                        onDismiss()
                                    } else {
                                        showEndEarlyOptions = !showEndEarlyOptions
                                    }
                                }
                                .testTag("runner_end_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "End workout",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Overall Set Progress Bar (GPU scaleX)
                val progress = (completedSetKeys.size.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f)
                ScaleXProgressBar(
                    progress = progress,
                    trackColor = extras.border,
                    fillColor = extras.accent,
                    height = 4.dp,
                    cornerRadius = 2.dp
                )

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedVisibility(visible = showEndEarlyOptions && stage != RunnerStage.SUMMARY) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, extras.borderStrong, RoundedCornerShape(8.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "END WORKOUT EARLY?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You have completed ${completedSetKeys.size} of $totalSets sets in ${formatMmSs(elapsedSeconds)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RunnerActionPill(
                                label = "Resume",
                                accent = false,
                                onClick = { showEndEarlyOptions = false },
                                modifier = Modifier.weight(1f)
                            )
                            RunnerActionPill(
                                label = "Finish & Log",
                                accent = true,
                                onClick = {
                                    showEndEarlyOptions = false
                                    stage = RunnerStage.SUMMARY
                                    timedSetRunning = false
                                    onStopSpeech()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("runner_finish_early_log_button")
                            )
                            RunnerActionPill(
                                label = "Discard",
                                accent = false,
                                danger = true,
                                onClick = {
                                    onStopSpeech()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("runner_discard_button")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (stage) {
                        RunnerStage.ACTIVE_SET -> {
                            ActiveSetStageView(
                                exercise = currentExercise,
                                exerciseIndex = exerciseIndex,
                                totalExercises = exercises.size,
                                setNumber = setNumber,
                                completedSetKeys = completedSetKeys,
                                isPaused = isPaused,
                                timedRunning = timedSetRunning,
                                remainingSeconds = remainingSeconds,
                                nextStepPair = nextStepPair,
                                onTogglePause = { isPaused = !isPaused },
                                onToggleTimedRun = {
                                    if (!timedSetRunning) {
                                        isPaused = false
                                        beepEngine.playWorkStartBeep()
                                    }
                                    timedSetRunning = !timedSetRunning
                                },
                                onToggleSetCheck = { tappedSet ->
                                    val key = "$exerciseIndex:$tappedSet"
                                    completedSetKeys = if (completedSetKeys.contains(key)) {
                                        completedSetKeys - key
                                    } else {
                                        completedSetKeys + key
                                    }
                                },
                                onCompleteCurrentSet = { advanceFromActiveSet(markCurrentChecked = true) }
                            )
                        }

                        RunnerStage.REST -> {
                            RestStageView(
                                remainingSeconds = remainingSeconds,
                                isPaused = isPaused,
                                nextStepPair = nextStepPair,
                                onTogglePause = { isPaused = !isPaused },
                                onSkipRest = {
                                    onStopSpeech()
                                    startNextSetAfterRest()
                                }
                            )
                        }

                        RunnerStage.SUMMARY -> {
                            WorkoutSummaryStageView(
                                routine = routine,
                                durationSeconds = elapsedSeconds.coerceAtLeast(1),
                                completedSets = completedSetKeys.size,
                                totalSets = totalSets,
                                effortRating = effortRating,
                                onEffortSelected = { effortRating = it },
                                onSaveAndLog = {
                                    onStopSpeech()
                                    onCompleteAndLog(
                                        elapsedSeconds.coerceAtLeast(1),
                                        effortRating,
                                        completedSetKeys.size,
                                        totalSets
                                    )
                                },
                                onDiscard = {
                                    onStopSpeech()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSetStageView(
    exercise: WorkoutExercise,
    exerciseIndex: Int,
    totalExercises: Int,
    setNumber: Int,
    completedSetKeys: Set<String>,
    isPaused: Boolean,
    timedRunning: Boolean,
    remainingSeconds: Int,
    nextStepPair: Pair<WorkoutExercise, Int>?,
    onTogglePause: () -> Unit,
    onToggleTimedRun: () -> Unit,
    onToggleSetCheck: (Int) -> Unit,
    onCompleteCurrentSet: () -> Unit
) {
    val extras = BadordThemeExtras.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.border, RoundedCornerShape(10.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXERCISE ${exerciseIndex + 1} OF $totalExercises",
                style = MaterialTheme.typography.labelMedium,
                color = extras.accent
            )
            Text(
                text = "SET $setNumber OF ${exercise.sets}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = exercise.name,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Target Display (Timed Countdown vs Reps Target)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (exercise.mode == ExerciseMode.TIMED && timedRunning && !isPaused) extras.accent else extras.border,
                    RoundedCornerShape(8.dp)
                )
                .padding(vertical = 22.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (exercise.mode == ExerciseMode.TIMED) {
                        if (isPaused) "PAUSED" else if (timedRunning) "WORK COUNTDOWN" else "TIMED SET READY"
                    } else {
                        "TARGET REPS"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (timedRunning && !isPaused) extras.accent else extras.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (exercise.mode == ExerciseMode.TIMED) {
                        formatMmSs(remainingSeconds)
                    } else {
                        "${exercise.targetValue} REPS"
                    },
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("runner_target_display")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rest after set: ${exercise.restSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Form Cue Callout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(extras.accentSoft)
                .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "FORM CUE",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = exercise.formCue,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Checkable Set Chips
        Text(
            text = "SETS CHECKLIST",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..exercise.sets).forEach { s ->
                val checked = completedSetKeys.contains("$exerciseIndex:$s")
                val isCurrent = s == setNumber
                val chipInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .tactilePressScale(chipInteraction)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                checked -> extras.accent
                                isCurrent -> extras.accentSoft
                                else -> MaterialTheme.colorScheme.background
                            }
                        )
                        .border(
                            1.dp,
                            if (checked || isCurrent) extras.accent else extras.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable(
                            interactionSource = chipInteraction,
                            indication = null
                        ) { onToggleSetCheck(s) }
                        .testTag("runner_set_chip_$s"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (checked) {
                        AnimatedStrokeCheckmark(
                            checked = true,
                            color = Color.White,
                            size = 13.dp,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = "S$s",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (checked) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (exercise.mode == ExerciseMode.TIMED) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (timedRunning && !isPaused) MaterialTheme.colorScheme.background else extras.accent)
                        .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
                        .clickable {
                            if (isPaused) onTogglePause() else onToggleTimedRun()
                        }
                        .testTag("runner_timed_toggle_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (timedRunning && !isPaused) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = if (timedRunning && !isPaused) extras.accent else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (timedRunning && !isPaused) "Pause" else "Start Timer",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timedRunning && !isPaused) extras.accent else Color.White
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onTogglePause)
                        .padding(horizontal = 14.dp)
                        .testTag("runner_pause_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPaused) "Resume" else "Pause",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val completeInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .weight(1.2f)
                    .tactilePressScale(completeInteraction)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (exercise.mode == ExerciseMode.REPS) extras.accent else MaterialTheme.colorScheme.background)
                    .border(
                        1.dp,
                        if (exercise.mode == ExerciseMode.REPS) extras.accent else extras.border,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(
                        interactionSource = completeInteraction,
                        indication = null,
                        onClick = onCompleteCurrentSet
                    )
                    .testTag("runner_complete_set_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (exercise.mode == ExerciseMode.REPS) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (nextStepPair == null) "Finish Workout" else "Complete Set $setNumber",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (exercise.mode == ExerciseMode.REPS) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    NextUpPreviewCard(nextStepPair = nextStepPair)
}

@Composable
private fun RestStageView(
    remainingSeconds: Int,
    isPaused: Boolean,
    nextStepPair: Pair<WorkoutExercise, Int>?,
    onTogglePause: () -> Unit,
    onSkipRest: () -> Unit
) {
    val extras = BadordThemeExtras.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.accent, RoundedCornerShape(10.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isPaused) "REST PAUSED" else "RECOVERY REST",
            style = MaterialTheme.typography.labelMedium,
            color = extras.accent
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = formatMmSs(remainingSeconds),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("runner_rest_countdown")
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Shake out your calves and reset breathing before the next set.",
            style = MaterialTheme.typography.bodySmall,
            color = extras.textSecondary
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .clickable(onClick = onTogglePause)
                    .testTag("runner_rest_pause_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPaused) "Resume" else "Pause",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .weight(1.1f)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(extras.accent)
                    .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
                    .clickable(onClick = onSkipRest)
                    .testTag("runner_skip_rest_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Skip Rest",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }

    NextUpPreviewCard(nextStepPair = nextStepPair)
}

@Composable
private fun NextUpPreviewCard(
    nextStepPair: Pair<WorkoutExercise, Int>?
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .padding(14.dp)
            .testTag("runner_next_up_card")
    ) {
        Text(
            text = "NEXT UP",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (nextStepPair == null) {
            Text(
                text = "Final Set — Session Complete & Effort Rating",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        } else {
            val (nextEx, nextSet) = nextStepPair
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${nextEx.name} · Set $nextSet/${nextEx.sets}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = nextEx.singleSetLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = nextEx.formCue,
                style = MaterialTheme.typography.bodySmall,
                color = extras.textSecondary
            )
        }
    }
}

@Composable
private fun WorkoutSummaryStageView(
    routine: WorkoutRoutine,
    durationSeconds: Int,
    completedSets: Int,
    totalSets: Int,
    effortRating: Int,
    onEffortSelected: (Int) -> Unit,
    onSaveAndLog: () -> Unit,
    onDiscard: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    val effortLabels = listOf("Easy", "Moderate", "Solid", "Hard", "Max")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.accent, RoundedCornerShape(10.dp))
            .padding(20.dp)
            .testTag("runner_summary_card")
    ) {
        Text(
            text = "SESSION COMPLETE",
            style = MaterialTheme.typography.labelMedium,
            color = extras.accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = routine.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricTile(
                label = "DURATION",
                value = formatMmSs(durationSeconds),
                modifier = Modifier.weight(1f)
            )
            SummaryMetricTile(
                label = "SETS LOGGED",
                value = "$completedSets / $totalSets",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EFFORT RATING (1–5)",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Text(
                text = "$effortRating / 5 · ${effortLabels[(effortRating - 1).coerceIn(0, 4)]}",
                style = MaterialTheme.typography.labelMedium,
                color = extras.accent
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..5).forEach { level ->
                val selected = level == effortRating
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
                        .border(
                            1.dp,
                            if (selected) extras.accent else extras.border,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onEffortSelected(level) }
                        .testTag("runner_effort_$level"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$level",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(extras.accent)
                .clickable(onClick = onSaveAndLog)
                .testTag("runner_save_log_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log Workout & Count Toward Streak",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                .clickable(onClick = onDiscard),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Close Without Logging",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textSecondary
            )
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun RunnerActionPill(
    label: String,
    accent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false
) {
    val extras = BadordThemeExtras.colors
    val bg = when {
        accent -> extras.accent
        else -> MaterialTheme.colorScheme.background
    }
    val borderColor = when {
        accent -> extras.accent
        danger -> MaterialTheme.colorScheme.error
        else -> extras.border
    }
    val textColor = when {
        accent -> Color.White
        danger -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1
        )
    }
}

private fun formatMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
