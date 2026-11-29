package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.catalog.WorkoutCatalog
import com.example.data.model.WorkoutLogEntity
import com.example.data.model.WorkoutRoutine
import com.example.ui.theme.BadordThemeExtras
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PlyoWorkoutsSection(
    customWorkouts: List<WorkoutRoutine>,
    workoutLogs: List<WorkoutLogEntity>,
    onStartWorkout: (WorkoutRoutine) -> Unit,
    onOpenCreateWorkout: () -> Unit,
    onEditCustomWorkout: (WorkoutRoutine) -> Unit,
    onDeleteCustomWorkout: (String) -> Unit,
    onDeleteWorkoutLog: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    var expandedRoutineId by remember { mutableStateOf<String?>(WorkoutCatalog.builtInRoutines.first().id) }
    var pendingDeleteCustom by remember { mutableStateOf<WorkoutRoutine?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section Header + Custom Builder Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PLYOMETRICS & CONDITIONING",
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.textMuted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Equipment-free badminton power & speed routines",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(extras.accentSoft)
                    .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenCreateWorkout)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("plyo_create_custom_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = extras.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Custom",
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.accent
                )
            }
        }

        // Custom Routines (shown cleanly above built-in when user creates any)
        if (customWorkouts.isNotEmpty()) {
            Text(
                text = "YOUR CUSTOM ROUTINES (${customWorkouts.size})",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
            customWorkouts.forEach { routine ->
                WorkoutRoutineCard(
                    routine = routine,
                    expanded = expandedRoutineId == routine.id,
                    onToggleExpand = {
                        expandedRoutineId = if (expandedRoutineId == routine.id) null else routine.id
                    },
                    onStart = { onStartWorkout(routine) },
                    onEdit = { onEditCustomWorkout(routine) },
                    onDelete = { pendingDeleteCustom = routine }
                )
            }
            HorizontalDivider(thickness = 1.dp, color = extras.border)
        }

        // 5 Pre-Built Badminton Plyo Routines
        Text(
            text = "PRE-BUILT ROUTINES (${WorkoutCatalog.builtInRoutines.size})",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )

        WorkoutCatalog.builtInRoutines.forEach { routine ->
            WorkoutRoutineCard(
                routine = routine,
                expanded = expandedRoutineId == routine.id,
                onToggleExpand = {
                    expandedRoutineId = if (expandedRoutineId == routine.id) null else routine.id
                },
                onStart = { onStartWorkout(routine) },
                onEdit = null,
                onDelete = null
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(2.dp))

        // Compact Recent Workouts History
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECENT WORKOUTS",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Text(
                text = "${workoutLogs.size} LOGGED",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
        }

        if (workoutLogs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = extras.textMuted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No completed workouts yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Finish any routine above to log effort, duration, and extend your daily streak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("recent_workouts_list")
            ) {
                workoutLogs.take(10).forEach { log ->
                    RecentWorkoutLogRow(
                        log = log,
                        onDelete = { onDeleteWorkoutLog(log.id) }
                    )
                }
            }
        }
    }

    pendingDeleteCustom?.let { routine ->
        Dialog(onDismissRequest = { pendingDeleteCustom = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, extras.borderStrong, RoundedCornerShape(10.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "DELETE CUSTOM ROUTINE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Delete \"${routine.name}\"?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Past workout logs from this routine will remain in your history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                            .clickable { pendingDeleteCustom = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.error)
                            .clickable {
                                val id = routine.id
                                pendingDeleteCustom = null
                                onDeleteCustomWorkout(id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutRoutineCard(
    routine: WorkoutRoutine,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onStart: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val extras = BadordThemeExtras.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (expanded) extras.borderStrong else extras.border,
                RoundedCornerShape(8.dp)
            )
            .padding(14.dp)
            .testTag("workout_routine_card_${routine.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(extras.accentSoft)
                            .border(1.dp, extras.accent, RoundedCornerShape(4.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = routine.focusTag.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.accent
                        )
                    }
                    if (!routine.isBuiltIn) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, extras.border, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CUSTOM",
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.textMuted
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${routine.exercises.size} exercises · ${routine.totalSets} sets · ~${routine.estimatedMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
            }

            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse routine" else "Expand routine",
                tint = extras.textMuted,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                if (routine.summary.isNotBlank() && routine.isBuiltIn) {
                    Text(
                        text = routine.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                HorizontalDivider(thickness = 1.dp, color = extras.border)
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    routine.exercises.forEachIndexed { idx, ex ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. ${ex.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${ex.targetDisplay} · ${ex.restSeconds}s rest",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.accent
                                )
                            }
                            if (ex.formCue.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = ex.formCue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(extras.accent)
                    .clickable(onClick = onStart)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("start_workout_button_${routine.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start Workout",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }

            if (onEdit != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onEdit)
                        .testTag("edit_custom_workout_${routine.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit custom routine",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (onDelete != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDelete)
                        .testTag("delete_custom_workout_${routine.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete custom routine",
                        tint = extras.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentWorkoutLogRow(
    log: WorkoutLogEntity,
    onDelete: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    val formattedDate = remember(log.dateIso) {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = runCatching { parser.parse(log.dateIso) }.getOrNull()
        if (parsed != null) SimpleDateFormat("MMM d, yyyy", Locale.US).format(parsed) else log.dateIso
    }
    val durationLabel = remember(log.durationSeconds) {
        val m = log.durationSeconds / 60
        val s = log.durationSeconds % 60
        if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("workout_log_row_${log.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formattedDate.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
                Text(
                    text = "· $durationLabel · ${log.completedSets}/${log.totalSets} sets",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = log.routineName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(extras.accentSoft)
                .border(1.dp, extras.accent, RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "RPE ${log.effortRating}/5",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(36.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete workout log",
                tint = extras.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
