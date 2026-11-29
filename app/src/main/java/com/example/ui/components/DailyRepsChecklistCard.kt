package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyRepItem
import com.example.ui.screens.SectionBorderCard
import com.example.ui.theme.BadordThemeExtras

/**
 * Daily Practice Reps Checklist:
 * Automatically totals the practice reps from today's logged errors (combining
 * matching exercises) into a persistent checkable home-workout list.
 */
@Composable
fun DailyRepsChecklistCard(
    items: List<DailyRepItem>,
    onToggleItem: (String) -> Unit,
    onResetChecklist: () -> Unit,
    onGoToLogTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val completedCount = items.count { it.isChecked }
    val allDone = items.isNotEmpty() && completedCount == items.size

    SectionBorderCard(
        highlighted = allDone,
        modifier = modifier.testTag("daily_reps_checklist_card")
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
                Icon(
                    imageVector = Icons.Filled.Checklist,
                    contentDescription = null,
                    tint = if (allDone) extras.mastered else extras.accent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "AUTO-TOTALED FROM TODAY'S LOGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (allDone) extras.mastered else extras.accent
                    )
                    Text(
                        text = "Daily Practice Reps",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (items.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (allDone) extras.mastered else extras.accentSoft)
                            .border(
                                1.dp,
                                if (allDone) extras.mastered else extras.accent,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$completedCount / ${items.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allDone) Color.White else extras.accent
                        )
                    }
                    if (completedCount > 0) {
                        IconButton(
                            onClick = onResetChecklist,
                            modifier = Modifier.testTag("daily_reps_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = "Reset today's checklist",
                                tint = extras.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No practice reps queued for today",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Log today's match mistakes to auto-combine their home reps here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(extras.accent)
                        .clickable(onClick = onGoToLogTab)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("daily_reps_go_log_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Log a Mistake",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        } else {
            // GPU scaleX progress hairline
            ScaleXProgressBar(
                progress = completedCount.toFloat() / items.size.coerceAtLeast(1),
                trackColor = extras.border,
                fillColor = if (allDone) extras.mastered else extras.accent,
                height = 4.dp,
                cornerRadius = 2.dp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEachIndexed { idx, item ->
                    val rowInteraction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale(rowInteraction, pressedScale = 0.98f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (item.isChecked) extras.subtleSurface else MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (item.isChecked) extras.accent else extras.border,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = null
                            ) { onToggleItem(item.key) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("daily_rep_item_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (item.isChecked) extras.accent else Color.Transparent)
                                .border(
                                    1.5.dp,
                                    if (item.isChecked) extras.accent else extras.borderStrong,
                                    RoundedCornerShape(4.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedStrokeCheckmark(
                                checked = item.isChecked,
                                color = Color.White,
                                size = 14.dp,
                                strokeWidth = 2.dp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.isChecked) extras.textMuted else MaterialTheme.colorScheme.onSurface
                            )
                            val sourceSummary = if (item.sourceCount > 1) {
                                "Combined from ${item.sourceCount} today's logs: ${item.sourceTitles.joinToString(" · ")}"
                            } else {
                                item.sourceTitles.firstOrNull().orEmpty()
                            }
                            if (sourceSummary.isNotBlank()) {
                                Text(
                                    text = sourceSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
