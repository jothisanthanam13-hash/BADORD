package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.WorkoutRoutine
import com.example.ui.components.DailyRepsChecklistCard
import com.example.ui.components.DrillIntervalTimerCard
import com.example.ui.components.PlyoWorkoutsSection
import com.example.ui.components.ShadowFootworkCard
import com.example.ui.components.WorkoutBuilderDialog
import com.example.ui.components.WorkoutRunnerModal
import com.example.ui.components.tabScreenEntrance
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.viewmodel.BadordUiState
import com.example.ui.viewmodel.TrainSubTab
import com.example.util.ToneBeepEngine

@Composable
fun TrainScreen(
    state: BadordUiState,
    beepEngine: ToneBeepEngine,
    onSelectSubTab: (TrainSubTab) -> Unit,
    onSpeakZone: (String) -> Unit,
    onSpeakWorkoutCue: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onClearPreloadedDrill: () -> Unit,
    onToggleDailyRep: (String) -> Unit,
    onResetDailyChecklist: () -> Unit,
    onSaveCustomWorkout: (WorkoutRoutine) -> Unit,
    onDeleteCustomWorkout: (String) -> Unit,
    onLogCompletedWorkout: (
        routine: WorkoutRoutine,
        durationSeconds: Int,
        effortRating: Int,
        completedSets: Int,
        totalSets: Int
    ) -> Unit,
    onDeleteWorkoutLog: (String) -> Unit,
    onSwitchToLogTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val listState = rememberLazyListState()
    val selectedSubTab = state.trainNav.selectedSubTab

    var activeRunnerRoutine by remember { mutableStateOf<WorkoutRoutine?>(null) }
    var showBuilderDialog by remember { mutableStateOf(false) }
    var editingCustomRoutine by remember { mutableStateOf<WorkoutRoutine?>(null) }

    // Ensure all speech stops cleanly if the user switches Train sub-tabs or leaves TrainScreen
    LaunchedEffect(selectedSubTab) {
        onStopSpeech()
        listState.scrollToItem(0)
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopSpeech()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("train_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "train_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "OFFLINE HOME TRAINING",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Train & Drill",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    val rightBadge = when (selectedSubTab) {
                        TrainSubTab.PLYO -> "${state.workoutLogs.size} WORKOUTS"
                        else -> {
                            val doneCount = state.dailyRepItems.count { it.isChecked }
                            "$doneCount/${state.dailyRepItems.size} REPS DONE"
                        }
                    }
                    Text(
                        text = rightBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                }
            }

            item(key = "train_segmented_switcher") {
                TrainSegmentedSwitcher(
                    selectedSubTab = selectedSubTab,
                    expandEvenly = isWide,
                    onSelect = { next ->
                        if (next != selectedSubTab) {
                            onStopSpeech()
                            onSelectSubTab(next)
                        }
                    }
                )
            }

            when (selectedSubTab) {
                TrainSubTab.FOOTWORK -> {
                    item(key = "subtab_footwork") {
                        ShadowFootworkCard(
                            zoneErrorCounts = state.zoneErrorCounts,
                            onSpeakZone = onSpeakZone,
                            onStopSpeech = onStopSpeech,
                            modifier = Modifier.tabScreenEntrance(selectedSubTab)
                        )
                    }
                }

                TrainSubTab.PLYO -> {
                    item(key = "subtab_plyo") {
                        PlyoWorkoutsSection(
                            customWorkouts = state.customWorkouts,
                            workoutLogs = state.workoutLogs,
                            onStartWorkout = { routine ->
                                onStopSpeech()
                                activeRunnerRoutine = routine
                            },
                            onOpenCreateWorkout = {
                                editingCustomRoutine = null
                                showBuilderDialog = true
                            },
                            onEditCustomWorkout = { routine ->
                                editingCustomRoutine = routine
                                showBuilderDialog = true
                            },
                            onDeleteCustomWorkout = onDeleteCustomWorkout,
                            onDeleteWorkoutLog = onDeleteWorkoutLog,
                            modifier = Modifier.tabScreenEntrance(selectedSubTab)
                        )
                    }
                }

                TrainSubTab.TIMER -> {
                    item(key = "subtab_timer") {
                        DrillIntervalTimerCard(
                            preloadedDrill = state.trainNav.preloadedDrill,
                            focusRequestId = state.trainNav.focusTimerRequestId,
                            beepEngine = beepEngine,
                            onClearPreloadedDrill = onClearPreloadedDrill,
                            modifier = Modifier.tabScreenEntrance(selectedSubTab)
                        )
                    }
                }

                TrainSubTab.REPS -> {
                    item(key = "subtab_reps") {
                        DailyRepsChecklistCard(
                            items = state.dailyRepItems,
                            onToggleItem = onToggleDailyRep,
                            onResetChecklist = onResetDailyChecklist,
                            onGoToLogTab = onSwitchToLogTab,
                            modifier = Modifier.tabScreenEntrance(selectedSubTab)
                        )
                    }
                }
            }

            item(key = "train_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showBuilderDialog) {
        WorkoutBuilderDialog(
            initialRoutine = editingCustomRoutine,
            onSave = { routine ->
                onSaveCustomWorkout(routine)
                showBuilderDialog = false
                editingCustomRoutine = null
            },
            onDismiss = {
                showBuilderDialog = false
                editingCustomRoutine = null
            }
        )
    }

    activeRunnerRoutine?.let { routine ->
        WorkoutRunnerModal(
            routine = routine,
            beepEngine = beepEngine,
            onSpeakCue = onSpeakWorkoutCue,
            onStopSpeech = onStopSpeech,
            onCompleteAndLog = { durationSeconds, effortRating, completedSets, totalSets ->
                onLogCompletedWorkout(
                    routine,
                    durationSeconds,
                    effortRating,
                    completedSets,
                    totalSets
                )
                activeRunnerRoutine = null
            },
            onDismiss = {
                onStopSpeech()
                activeRunnerRoutine = null
            }
        )
    }
}

@Composable
private fun TrainSegmentedSwitcher(
    selectedSubTab: TrainSubTab,
    expandEvenly: Boolean,
    onSelect: (TrainSubTab) -> Unit
) {
    val extras = BadordThemeExtras.colors
    val rowModifier = if (expandEvenly) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .padding(4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .horizontalScroll(rememberScrollState())
            .padding(4.dp)
    }

    Row(
        modifier = rowModifier.testTag("train_segmented_switcher"),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TrainSubTab.entries.forEach { tab ->
            val selected = tab == selectedSubTab
            Box(
                modifier = (if (expandEvenly) Modifier.weight(1f) else Modifier)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) extras.accent else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("train_subtab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else extras.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
