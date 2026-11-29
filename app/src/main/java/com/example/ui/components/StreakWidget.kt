package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DayStreakStatus
import com.example.ui.theme.BadordThemeExtras

/**
 * Always-visible header streak widget showing the current daily streak count
 * with an anchored 7-day dot tracker popover.
 * Includes a subtle breathing pulse when today's streak is active and a crisp
 * scale bounce whenever the streak increments.
 */
@Composable
fun StreakWidget(
    streakCount: Int,
    last7Days: List<DayStreakStatus>,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val extras = BadordThemeExtras.colors
    val reducedMotion = LocalReducedMotion.current
    val desc = stringResource(R.string.action_streak_details)
    val completedThisWeek = last7Days.count { it.isCompleted }
    val isTodayActive = last7Days.any { it.isToday && it.isCompleted }

    // Subtle breathing pulse when today's streak is active
    val breathScale = if (isTodayActive && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "streak_breath")
        val v by infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "streak_breath_scale"
        )
        v
    } else {
        1f
    }

    // Crisp scale bounce whenever streakCount increments
    var prevCount by remember { mutableIntStateOf(streakCount) }
    val incrementBounce = remember { Animatable(1f) }
    LaunchedEffect(streakCount, reducedMotion) {
        if (streakCount > prevCount && !reducedMotion) {
            incrementBounce.snapTo(0.88f)
            incrementBounce.animateTo(
                targetValue = 1.32f,
                animationSpec = tween(durationMillis = 140, easing = BadordEasing.Pop)
            )
            incrementBounce.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 160, easing = BadordEasing.Slide)
            )
        }
        prevCount = streakCount
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .tactilePressScale(interactionSource)
                .clip(RoundedCornerShape(8.dp))
                .background(if (streakCount > 0) extras.accentSoft else MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = if (streakCount > 0) extras.accent else extras.border,
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button
                ) { expanded = !expanded }
                .padding(horizontal = 10.dp)
                .semantics { contentDescription = desc }
                .testTag("streak_widget_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = if (streakCount > 0) extras.accent else extras.textMuted,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        val s = breathScale * incrementBounce.value
                        scaleX = s
                        scaleY = s
                    }
            )
            Text(
                text = "${streakCount}d",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.graphicsLayer {
                    scaleX = incrementBounce.value
                    scaleY = incrementBounce.value
                }
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .width(276.dp)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                .testTag("streak_popover")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .modalPopEntrance(triggerKey = expanded, durationMs = 150)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DAILY STREAK",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.textMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$streakCount ${if (streakCount == 1) "day" else "days"} active",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(extras.accentSoft)
                            .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$completedThisWeek/7",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 1.dp, color = extras.border)
                Spacer(modifier = Modifier.height(14.dp))

                // 7-day dot tracker row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    last7Days.forEach { day ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            day.isCompleted -> extras.accent
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (day.isToday && !day.isCompleted) 1.5.dp else 1.dp,
                                        color = when {
                                            day.isCompleted -> extras.accent
                                            day.isToday -> MaterialTheme.colorScheme.onSurface
                                            else -> extras.border
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day.isCompleted) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                            Text(
                                text = day.shortDayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (day.isToday) MaterialTheme.colorScheme.onSurface else extras.textMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Log a mistake, workout, or clean session daily to build momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
            }
        }
    }
}
