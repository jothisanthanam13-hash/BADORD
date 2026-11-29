package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.MistakeEntryEntity
import com.example.ui.theme.BadordThemeExtras

/**
 * Fullscreen "Focus 3" view showing the top 3 active reminder cues in large,
 * court-side legible typography, paired with an offline TTS audio read-aloud button.
 */
@Composable
fun Focus3FullscreenModal(
    focus3: List<MistakeEntryEntity>,
    isSpeaking: Boolean,
    onToggleReadAloud: () -> Unit,
    onDismiss: () -> Unit
) {
    val extras = BadordThemeExtras.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .modalPopEntrance(durationMs = 150)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("focus3_fullscreen_modal"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "BADORD · COURT SIDE",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                    Text(
                        text = "FOCUS 3",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("focus3_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Large Reminder Cues Stack
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (focus3.isEmpty()) {
                    Text(
                        text = "No active focus cues logged yet.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = extras.textSecondary
                    )
                } else {
                    focus3.forEachIndexed { index, entry ->
                        if (index > 0) {
                            Spacer(modifier = Modifier.height(20.dp))
                            HorizontalDivider(thickness = 1.dp, color = extras.border)
                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus3_cue_item_${index + 1}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "0${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (entry.isPinned) extras.accent else extras.textMuted
                                )
                                if (entry.isPinned) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(extras.accentSoft)
                                            .border(1.dp, extras.accent, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = extras.accent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "MAIN FOCUS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.accent
                                        )
                                    }
                                }
                                Text(
                                    text = "${entry.zone.label} · ${entry.cleanSessions}/5 CLEAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.textMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = entry.cue,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 40.sp,
                                    lineHeight = 44.sp
                                ),
                                color = if (entry.isPinned) extras.accent else MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = extras.textSecondary
                            )
                        }
                    }
                }
            }

            // Bottom Read-Aloud Audio Button
            Button(
                onClick = onToggleReadAloud,
                enabled = focus3.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("focus3_fullscreen_audio_button"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSpeaking) MaterialTheme.colorScheme.onBackground else extras.accent,
                    contentColor = if (isSpeaking) MaterialTheme.colorScheme.background else Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                if (isSpeaking) {
                    Spacer(modifier = Modifier.width(8.dp))
                    AudioEqualizerBars(
                        isActive = true,
                        barColor = MaterialTheme.colorScheme.background,
                        barHeight = 14.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isSpeaking) {
                        stringResource(R.string.action_stop_audio)
                    } else {
                        stringResource(R.string.action_read_aloud)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
