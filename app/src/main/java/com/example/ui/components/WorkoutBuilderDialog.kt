package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.catalog.WorkoutCatalog
import com.example.data.model.ExerciseMode
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutRoutine
import com.example.ui.screens.MinimalTextField
import com.example.ui.theme.BadordThemeExtras
import java.util.UUID

private data class ExerciseDraft(
    val id: String = "ex_${UUID.randomUUID()}",
    val name: String = "",
    val mode: ExerciseMode = ExerciseMode.REPS,
    val setsText: String = "3",
    val targetText: String = "12",
    val restText: String = "35",
    val formCue: String = ""
)

@Composable
fun WorkoutBuilderDialog(
    initialRoutine: WorkoutRoutine?,
    onSave: (WorkoutRoutine) -> Unit,
    onDismiss: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    val isEditing = initialRoutine != null

    var routineName by remember(initialRoutine?.id) { mutableStateOf(initialRoutine?.name.orEmpty()) }
    var focusTag by remember(initialRoutine?.id) { mutableStateOf(initialRoutine?.focusTag ?: "First-Step Speed") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val drafts = remember(initialRoutine?.id) {
        mutableStateListOf<ExerciseDraft>().apply {
            if (initialRoutine != null && initialRoutine.exercises.isNotEmpty()) {
                initialRoutine.exercises.forEach { ex ->
                    add(
                        ExerciseDraft(
                            id = ex.id,
                            name = ex.name,
                            mode = ex.mode,
                            setsText = ex.sets.toString(),
                            targetText = ex.targetValue.toString(),
                            restText = ex.restSeconds.toString(),
                            formCue = ex.formCue
                        )
                    )
                }
            } else {
                add(
                    ExerciseDraft(
                        name = "Split-Step Pogo Hops",
                        mode = ExerciseMode.REPS,
                        setsText = "3",
                        targetText = "16",
                        restText = "30",
                        formCue = "Stay light on the balls of your feet."
                    )
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .heightIn(max = 720.dp)
                .modalPopEntrance(durationMs = 150)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, extras.borderStrong, RoundedCornerShape(10.dp))
                .padding(20.dp)
                .testTag("workout_builder_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditing) "EDIT CUSTOM ROUTINE" else "CUSTOM WORKOUT BUILDER",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.accent
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEditing) "Update Routine" else "New Plyo Routine",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("workout_builder_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = extras.border)
            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ROUTINE NAME",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
                MinimalTextField(
                    value = routineName,
                    onValueChange = {
                        routineName = it
                        validationError = null
                    },
                    placeholder = "e.g., Pre-Match Explosive Primer",
                    modifier = Modifier.testTag("workout_builder_name_input")
                )

                Text(
                    text = "FOCUS TAG",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorkoutCatalog.focusTagPresets.forEach { preset ->
                        val selected = focusTag.equals(preset, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) extras.accent else MaterialTheme.colorScheme.background)
                                .border(
                                    1.dp,
                                    if (selected) extras.accent else extras.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { focusTag = preset }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                MinimalTextField(
                    value = focusTag,
                    onValueChange = { focusTag = it },
                    placeholder = "Or enter custom focus tag...",
                    modifier = Modifier.testTag("workout_builder_focus_input")
                )

                HorizontalDivider(thickness = 1.dp, color = extras.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXERCISES (${drafts.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(extras.accentSoft)
                            .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                            .clickable {
                                drafts.add(ExerciseDraft())
                                validationError = null
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("workout_builder_add_exercise_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = extras.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Add Exercise",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.accent
                        )
                    }
                }

                drafts.forEachIndexed { index, draft ->
                    ExerciseDraftEditorCard(
                        index = index,
                        draft = draft,
                        canRemove = drafts.size > 1,
                        onUpdate = { updated ->
                            drafts[index] = updated
                            validationError = null
                        },
                        onRemove = {
                            if (drafts.size > 1) {
                                drafts.removeAt(index)
                            }
                        }
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = extras.border)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("workout_builder_cancel_button"),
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
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(extras.accent)
                        .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
                        .clickable {
                            val cleanName = routineName.trim()
                            if (cleanName.isEmpty()) {
                                validationError = "Enter a routine name."
                                return@clickable
                            }
                            val builtExercises = drafts.mapNotNull { d ->
                                val exName = d.name.trim()
                                if (exName.isEmpty()) return@mapNotNull null
                                WorkoutExercise(
                                    id = d.id,
                                    name = exName,
                                    sets = (d.setsText.toIntOrNull() ?: 3).coerceIn(1, 12),
                                    mode = d.mode,
                                    targetValue = (d.targetText.toIntOrNull() ?: if (d.mode == ExerciseMode.TIMED) 30 else 12)
                                        .coerceIn(1, 600),
                                    restSeconds = (d.restText.toIntOrNull() ?: 30).coerceIn(0, 300),
                                    formCue = d.formCue.trim().ifEmpty { "Stay crisp, balanced, and controlled on every rep." }
                                )
                            }
                            if (builtExercises.isEmpty()) {
                                validationError = "Add at least one named exercise."
                                return@clickable
                            }
                            val routine = WorkoutRoutine(
                                id = initialRoutine?.id ?: "cw_${UUID.randomUUID()}",
                                name = cleanName,
                                focusTag = focusTag.trim().ifEmpty { "Custom" },
                                summary = "Custom routine · ${builtExercises.size} exercises",
                                exercises = builtExercises,
                                isBuiltIn = false,
                                updatedAt = System.currentTimeMillis()
                            )
                            onSave(routine)
                        }
                        .testTag("workout_builder_save_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEditing) "Save Changes" else "Save Routine",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseDraftEditorCard(
    index: Int,
    draft: ExerciseDraft,
    canRemove: Boolean,
    onUpdate: (ExerciseDraft) -> Unit,
    onRemove: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXERCISE ${index + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Mode Toggle: Reps vs Seconds
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                ) {
                    ExerciseMode.entries.forEach { mode ->
                        val active = draft.mode == mode
                        Box(
                            modifier = Modifier
                                .background(if (active) extras.accent else Color.Transparent)
                                .clickable {
                                    val defaultTarget = if (mode == ExerciseMode.TIMED) "40" else "12"
                                    onUpdate(draft.copy(mode = mode, targetText = defaultTarget))
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (canRemove) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                            .clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove exercise",
                            tint = extras.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        MinimalTextField(
            value = draft.name,
            onValueChange = { onUpdate(draft.copy(name = it)) },
            placeholder = "Exercise name (e.g., Skater Bounds)"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactNumberField(
                label = "SETS",
                value = draft.setsText,
                onValueChange = { onUpdate(draft.copy(setsText = it.filter(Char::isDigit).take(2))) },
                modifier = Modifier.weight(1f)
            )
            CompactNumberField(
                label = if (draft.mode == ExerciseMode.TIMED) "SECONDS" else "REPS",
                value = draft.targetText,
                onValueChange = { onUpdate(draft.copy(targetText = it.filter(Char::isDigit).take(3))) },
                modifier = Modifier.weight(1f)
            )
            CompactNumberField(
                label = "REST (S)",
                value = draft.restText,
                onValueChange = { onUpdate(draft.copy(restText = it.filter(Char::isDigit).take(3))) },
                modifier = Modifier.weight(1f)
            )
        }

        MinimalTextField(
            value = draft.formCue,
            onValueChange = { onUpdate(draft.copy(formCue = it)) },
            placeholder = "Short form cue (optional)"
        )
    }
}

@Composable
private fun CompactNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(6.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = extras.accent,
                unfocusedBorderColor = extras.border,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                cursorColor = extras.accent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
