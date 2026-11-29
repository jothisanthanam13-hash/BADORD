package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MistakeEntryEntity
import com.example.ui.components.AnimatedPinStarIcon
import com.example.ui.components.AnimatedStrokeCheckmark
import com.example.ui.components.AudioEqualizerBars
import com.example.ui.components.ScaleXProgressBar
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.viewmodel.BadordUiState

@Composable
fun FocusScreen(
    state: BadordUiState,
    onLaunchFocus3Fullscreen: () -> Unit,
    onQuickReadAloud: () -> Unit,
    isSpeaking: Boolean,
    onIncrementCleanSession: (String) -> Unit,
    onTrainThis: (MistakeEntryEntity) -> Unit,
    onTogglePin: (String) -> Unit,
    onRestoreFromMastered: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onSwitchToLogTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    var showMasteredSection by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("focus_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "focus3_hero") {
            Focus3PreviewCard(
                focus3 = state.focus3Entries,
                isSpeaking = isSpeaking,
                onLaunchFullscreen = onLaunchFocus3Fullscreen,
                onQuickReadAloud = onQuickReadAloud
            )
        }

        item(key = "section_toggle") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (!showMasteredSection) extras.accent else Color.Transparent)
                        .clickable { showMasteredSection = false }
                        .testTag("focus_filter_active"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ACTIVE (${state.activeEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!showMasteredSection) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (showMasteredSection) extras.accent else Color.Transparent)
                        .clickable { showMasteredSection = true }
                        .testTag("focus_filter_mastered"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MASTERED (${state.masteredEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showMasteredSection) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (!showMasteredSection) {
            if (state.activeEntries.isEmpty()) {
                item(key = "empty_active") {
                    SectionBorderCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Court Clear — No Active Errors",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Log a match mistake to build your Focus 3 pre-match cue card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(extras.accent)
                                    .clickable(onClick = onSwitchToLogTab)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("empty_go_to_log_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Go to Log Tab",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                items(state.activeEntries, key = { it.id }) { entry ->
                    ActiveErrorCard(
                        entry = entry,
                        onIncrementClean = { onIncrementCleanSession(entry.id) },
                        onTrainThis = { onTrainThis(entry) },
                        onTogglePin = { onTogglePin(entry.id) },
                        onDelete = { onDeleteEntry(entry.id) }
                    )
                }
            }
        } else {
            if (state.masteredEntries.isEmpty()) {
                item(key = "empty_mastered") {
                    SectionBorderCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No Mastered Mistakes Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Hit +1 Clean Session five times on any active error to graduate it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.masteredEntries, key = { it.id }) { entry ->
                    MasteredErrorCard(
                        entry = entry,
                        onRestore = { onRestoreFromMastered(entry.id) },
                        onDelete = { onDeleteEntry(entry.id) }
                    )
                }
            }
        }

        item(key = "focus_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Focus3PreviewCard(
    focus3: List<MistakeEntryEntity>,
    isSpeaking: Boolean,
    onLaunchFullscreen: () -> Unit,
    onQuickReadAloud: () -> Unit
) {
    val extras = BadordThemeExtras.colors

    SectionBorderCard(highlighted = focus3.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PRE-MATCH MENTAL CUES",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Focus 3",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSpeaking) extras.accent else MaterialTheme.colorScheme.background)
                    .border(
                        1.dp,
                        if (isSpeaking) extras.accent else extras.border,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(enabled = focus3.isNotEmpty(), onClick = onQuickReadAloud)
                    .padding(horizontal = 12.dp)
                    .testTag("focus3_quick_audio_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.action_read_aloud),
                        tint = if (isSpeaking) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    AudioEqualizerBars(
                        isActive = isSpeaking,
                        barColor = Color.White,
                        barHeight = 12.dp
                    )
                    Text(
                        text = if (isSpeaking) "STOP" else "AUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSpeaking) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (focus3.isEmpty()) {
            Text(
                text = "Add active mistakes in the Log tab to populate your top 3 match cues.",
                style = MaterialTheme.typography.bodyMedium,
                color = extras.textSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                focus3.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (entry.isPinned) extras.accent else extras.border,
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "0${idx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (entry.isPinned) extras.accent else extras.textMuted
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.cue,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${entry.zone.label} · ${entry.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textMuted
                            )
                        }
                        if (entry.isPinned) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Pinned Main Focus",
                                tint = extras.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onLaunchFullscreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("launch_focus3_fullscreen_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extras.accent,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_launch_focus3),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ActiveErrorCard(
    entry: MistakeEntryEntity,
    onIncrementClean: () -> Unit,
    onTrainThis: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    var drillExpanded by remember { mutableStateOf(entry.isPinned) }

    SectionBorderCard(
        highlighted = entry.isPinned,
        modifier = Modifier.testTag("active_error_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (entry.isPinned) extras.accent else extras.accentSoft)
                        .border(1.dp, extras.accent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = entry.cue.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (entry.isPinned) Color.White else extras.accent
                    )
                }
                if (entry.isPinned) {
                    Text(
                        text = "MAIN FOCUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("focus_pin_${entry.id}")
                ) {
                    AnimatedPinStarIcon(
                        isPinned = entry.isPinned,
                        contentDescription = if (entry.isPinned) stringResource(R.string.action_unpin_focus) else stringResource(R.string.action_pin_focus),
                        tint = if (entry.isPinned) extras.accent else extras.textMuted,
                        iconSize = 20.dp
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("focus_delete_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_entry),
                        tint = extras.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (entry.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.notes,
                style = MaterialTheme.typography.bodySmall,
                color = extras.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetaTag(text = entry.zone.label)
            MetaTag(text = entry.phase.label)
            MetaTag(text = "Energy ${entry.energyLevel}/5")
            if (entry.opponentPlaystyle.isNotBlank()) {
                MetaTag(text = entry.opponentPlaystyle)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CLEAN SESSIONS TO MASTER",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
            Text(
                text = "${entry.cleanSessions} / 5",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            (1..5).forEach { step ->
                val filled = step <= entry.cleanSessions
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            1.dp,
                            if (filled) extras.accent else extras.border,
                            RoundedCornerShape(2.dp)
                        )
                ) {
                    ScaleXProgressBar(
                        progress = if (filled) 1f else 0f,
                        trackColor = extras.subtleSurface,
                        fillColor = extras.accent,
                        height = 6.dp,
                        cornerRadius = 2.dp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                .clickable { drillExpanded = !drillExpanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = extras.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "5-Min Home Drill · ${entry.reps}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = if (drillExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (drillExpanded) "Collapse drill" else "Expand drill",
                tint = extras.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = drillExpanded) {
            Text(
                text = entry.drill,
                style = MaterialTheme.typography.bodySmall,
                color = extras.textSecondary,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Row: "Train This" (opens Drill Interval Timer pre-loaded) + "+1 Clean Session"
        val trainInteraction = remember { MutableInteractionSource() }
        val cleanInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .tactilePressScale(trainInteraction)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(extras.accentSoft)
                    .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = trainInteraction,
                        indication = null,
                        onClick = onTrainThis
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("train_this_button_${entry.id}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = extras.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_train_this),
                        style = MaterialTheme.typography.labelLarge,
                        color = extras.accent
                    )
                }
            }

            val cleanContentColor = if (entry.cleanSessions == 4) Color.White else MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .weight(1f)
                    .tactilePressScale(cleanInteraction)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (entry.cleanSessions == 4) extras.accent else MaterialTheme.colorScheme.onBackground)
                    .clickable(
                        interactionSource = cleanInteraction,
                        indication = null,
                        onClick = onIncrementClean
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("clean_session_button_${entry.id}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entry.cleanSessions > 0) {
                        AnimatedStrokeCheckmark(
                            checked = true,
                            color = cleanContentColor,
                            size = 16.dp,
                            strokeWidth = 2.dp,
                            animateTrigger = entry.cleanSessions
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            tint = cleanContentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = if (entry.cleanSessions == 4) {
                            "Master (4/5)"
                        } else {
                            "${stringResource(R.string.action_clean_session)} (${entry.cleanSessions}/5)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = cleanContentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun MasteredErrorCard(
    entry: MistakeEntryEntity,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = BadordThemeExtras.colors
    SectionBorderCard(modifier = Modifier.testTag("mastered_error_card_${entry.id}")) {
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
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Mastered",
                    tint = extras.mastered,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "MASTERED · 5/5 CLEAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.mastered
                )
            }
            Row {
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier.testTag("restore_mastered_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = "Move back to active focus",
                        tint = extras.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_mastered_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_entry),
                        tint = extras.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${entry.cue} · ${entry.zone.label} · ${entry.reps}",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
    }
}

@Composable
private fun MetaTag(text: String) {
    val extras = BadordThemeExtras.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, extras.border, RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = extras.textSecondary,
            maxLines = 1
        )
    }
}
