package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LandingMode
import com.example.data.model.MatchPhase
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.PlayerProfile
import com.example.data.model.ShuttleLandingZone
import com.example.data.model.StatsTimeRange
import com.example.ui.components.BadordLogo
import com.example.ui.components.CourtHeatmapCard
import com.example.ui.components.ScaleXProgressBar
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.viewmodel.BadordUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    state: BadordUiState,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    var selectedRange by remember { mutableStateOf(StatsTimeRange.DAYS_30) }

    val filteredEntries = remember(state.allEntries, selectedRange) {
        val days = selectedRange.days
        if (days == null) {
            state.allEntries
        } else {
            val cutoff = System.currentTimeMillis() - days.toLong() * 24L * 60L * 60L * 1000L
            state.allEntries.filter { it.createdAt >= cutoff }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("stats_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "stats_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "PERFORMANCE ANALYTICS",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Court Insights",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "${state.allEntries.size} TOTAL LOGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                }
            }

            if (isWide) {
                item(key = "wide_stats_grid") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CourtHeatmapCard(
                                entries = filteredEntries,
                                selectedRange = selectedRange,
                                onSelectRange = { selectedRange = it }
                            )
                            TopLandingSpotsCard(
                                entries = filteredEntries,
                                rangeLabel = selectedRange.label
                            )
                            EnergyVsErrorsCard(entries = filteredEntries)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WeeklyReportCard(
                                profile = state.playerProfile,
                                customLogoPath = state.customLogoPath,
                                allEntries = state.allEntries,
                                masteredCount = state.masteredEntries.size,
                                sessionsThisWeek = state.sessionsThisWeekCount,
                                streakCount = state.streakCount
                            )
                            MatchPhaseBreakdownCard(
                                entries = filteredEntries,
                                rangeLabel = selectedRange.label
                            )
                        }
                    }
                }
            } else {
                item(key = "heatmap") {
                    CourtHeatmapCard(
                        entries = filteredEntries,
                        selectedRange = selectedRange,
                        onSelectRange = { selectedRange = it }
                    )
                }

                item(key = "top_landing_spots") {
                    TopLandingSpotsCard(
                        entries = filteredEntries,
                        rangeLabel = selectedRange.label
                    )
                }

                item(key = "phase_breakdown") {
                    MatchPhaseBreakdownCard(
                        entries = filteredEntries,
                        rangeLabel = selectedRange.label
                    )
                }

                item(key = "energy_vs_errors") {
                    EnergyVsErrorsCard(entries = filteredEntries)
                }

                item(key = "weekly_report") {
                    WeeklyReportCard(
                        profile = state.playerProfile,
                        customLogoPath = state.customLogoPath,
                        allEntries = state.allEntries,
                        masteredCount = state.masteredEntries.size,
                        sessionsThisWeek = state.sessionsThisWeekCount,
                        streakCount = state.streakCount
                    )
                }
            }

            item(key = "stats_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TopLandingSpotsCard(
    entries: List<MistakeEntryEntity>,
    rangeLabel: String
) {
    val extras = BadordThemeExtras.colors
    val total = entries.size

    val myShotCount = remember(entries) { entries.count { it.mode == LandingMode.MY_SHOT } }
    val mySideCount = remember(entries) { entries.count { it.mode == LandingMode.MY_SIDE } }

    val rankedSpots = remember(entries) {
        entries
            .groupingBy { it.landingZone }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<ShuttleLandingZone, Int>> { it.value }.thenBy { it.key.ordinal })
            .take(6)
    }

    val topCount = rankedSpots.firstOrNull()?.value ?: 0

    SectionBorderCard(modifier = Modifier.testTag("top_landing_spots_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "LANDING RECOGNITION · $rangeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
                Text(
                    text = "Top Error Landing Spots",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "$total LOGS",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mode split summary: Unforced ("My Shot Landed") vs Missed Recovery ("On My Side")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (myShotCount >= mySideCount && total > 0) extras.accentSoft else MaterialTheme.colorScheme.background)
                    .border(
                        1.dp,
                        if (myShotCount >= mySideCount && total > 0) extras.accent else extras.border,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MY SHOT LANDED",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = extras.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$myShotCount",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (myShotCount >= mySideCount && total > 0) extras.accent else MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (mySideCount > myShotCount && total > 0) extras.accentSoft else MaterialTheme.colorScheme.background)
                    .border(
                        1.dp,
                        if (mySideCount > myShotCount && total > 0) extras.accent else extras.border,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ON MY SIDE",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = extras.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$mySideCount",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (mySideCount > myShotCount && total > 0) extras.accent else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (rankedSpots.isEmpty()) {
            Text(
                text = "Log mistakes on the court or error boundary strips to reveal where rallies end most often.",
                style = MaterialTheme.typography.bodySmall,
                color = extras.textSecondary
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rankedSpots.forEachIndexed { idx, (spot, count) ->
                    val pct = if (total > 0) (count * 100f / total) else 0f
                    val isPeak = idx == 0 && topCount > 0
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = spot.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isPeak) extras.accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (spot.isBoundary) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isPeak) extras.accentSoft else MaterialTheme.colorScheme.background)
                                            .border(
                                                1.dp,
                                                if (isPeak) extras.accent else extras.border,
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "OUT / NET",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (isPeak) extras.accent else extras.textMuted
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${pct.toInt()}% ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPeak) extras.accent else extras.textSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, extras.border, RoundedCornerShape(3.dp))
                        ) {
                            ScaleXProgressBar(
                                progress = if (pct > 0f) (pct / 100f).coerceIn(0.04f, 1f) else 0f,
                                trackColor = MaterialTheme.colorScheme.background,
                                fillColor = if (isPeak) extras.accent else MaterialTheme.colorScheme.onSurface,
                                height = 9.dp,
                                cornerRadius = 3.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchPhaseBreakdownCard(
    entries: List<MistakeEntryEntity>,
    rangeLabel: String
) {
    val extras = BadordThemeExtras.colors
    val total = entries.size

    SectionBorderCard(modifier = Modifier.testTag("match_phase_breakdown_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ERROR TIMING · $rangeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
                Text(
                    text = "Match Phase Breakdown",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "$total LOGS",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val countsByPhase = MatchPhase.entries.map { phase ->
            val count = entries.count { it.phase == phase }
            val pct = if (total > 0) (count * 100f / total) else 0f
            Triple(phase, count, pct)
        }
        val maxCount = countsByPhase.maxOfOrNull { it.second } ?: 0

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            countsByPhase.forEach { (phase, count, pct) ->
                val isPeak = maxCount > 0 && count == maxCount
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = phase.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isPeak) extras.accent else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${pct.toInt()}% ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPeak) extras.accent else extras.textSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, extras.border, RoundedCornerShape(3.dp))
                    ) {
                        ScaleXProgressBar(
                            progress = if (pct > 0f) (pct / 100f).coerceIn(0.03f, 1f) else 0f,
                            trackColor = MaterialTheme.colorScheme.background,
                            fillColor = if (isPeak) extras.accent else MaterialTheme.colorScheme.onSurface,
                            height = 10.dp,
                            cornerRadius = 3.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnergyVsErrorsCard(
    entries: List<MistakeEntryEntity>
) {
    val extras = BadordThemeExtras.colors
    val dayFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val lowEntries = entries.filter { it.energyLevel in 1..2 }
    val highEntries = entries.filter { it.energyLevel in 4..5 }

    val lowDayCount = lowEntries.map { dayFormat.format(Date(it.createdAt)) }.distinct().size
    val highDayCount = highEntries.map { dayFormat.format(Date(it.createdAt)) }.distinct().size

    val lowAvg = if (lowDayCount > 0) lowEntries.size.toFloat() / lowDayCount else 0f
    val highAvg = if (highDayCount > 0) highEntries.size.toFloat() / highDayCount else 0f

    SectionBorderCard(modifier = Modifier.testTag("energy_vs_errors_card")) {
        Text(
            text = "FATIGUE CORRELATION",
            style = MaterialTheme.typography.labelSmall,
            color = extras.accent
        )
        Text(
            text = "Energy vs. Errors",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EnergyComparisonTile(
                title = "LOW ENERGY (1–2)",
                avgValue = if (lowDayCount > 0) String.format(Locale.US, "%.1f", lowAvg) else "—",
                subtitle = "$lowDayCount ${if (lowDayCount == 1) "day" else "days"} · ${lowEntries.size} errors",
                accentHighlight = lowDayCount > 0 && lowAvg >= highAvg,
                modifier = Modifier.weight(1f)
            )
            EnergyComparisonTile(
                title = "HIGH ENERGY (4–5)",
                avgValue = if (highDayCount > 0) String.format(Locale.US, "%.1f", highAvg) else "—",
                subtitle = "$highDayCount ${if (highDayCount == 1) "day" else "days"} · ${highEntries.size} errors",
                accentHighlight = highDayCount > 0 && highAvg > lowAvg,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val insight = when {
            lowDayCount == 0 && highDayCount == 0 ->
                "Log sessions across low (1–2) and high (4–5) energy days to measure fatigue impact."
            lowDayCount == 0 ->
                "No low-energy sessions logged yet. Keep tracking energy 1–2 days to compare."
            highDayCount == 0 ->
                "No high-energy sessions logged yet. Log energy 4–5 days to complete the comparison."
            lowAvg > highAvg ->
                "Low-energy days average ${String.format(Locale.US, "%.1f", lowAvg)} errors/day vs ${String.format(Locale.US, "%.1f", highAvg)} on high-energy days."
            lowAvg < highAvg ->
                "High-energy days show more logged errors (${String.format(Locale.US, "%.1f", highAvg)}/day) — likely higher pace or riskier shot selection."
            else ->
                "Error rate is steady across both low and high energy days (${String.format(Locale.US, "%.1f", lowAvg)}/day)."
        }

        Text(
            text = insight,
            style = MaterialTheme.typography.bodySmall,
            color = extras.textSecondary
        )
    }
}

@Composable
private fun EnergyComparisonTile(
    title: String,
    avgValue: String,
    subtitle: String,
    accentHighlight: Boolean,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (accentHighlight) extras.accentSoft else MaterialTheme.colorScheme.background)
            .border(
                1.dp,
                if (accentHighlight) extras.accent else extras.border,
                RoundedCornerShape(6.dp)
            )
            .padding(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (accentHighlight) extras.accent else extras.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = avgValue,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (avgValue != "—") {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "/day",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = extras.textSecondary
        )
    }
}

@Composable
private fun WeeklyReportCard(
    profile: PlayerProfile,
    customLogoPath: String?,
    allEntries: List<MistakeEntryEntity>,
    masteredCount: Int,
    sessionsThisWeek: Int,
    streakCount: Int
) {
    val extras = BadordThemeExtras.colors
    val sevenDaysCutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
    val weekEntries = allEntries.filter { it.createdAt >= sevenDaysCutoff }
    val sourceForTopError = weekEntries.ifEmpty { allEntries }

    val mostRepeated = sourceForTopError
        .groupBy { it.title }
        .maxByOrNull { it.value.size }

    val goal = profile.weeklyGoalDays.coerceIn(1, 7)
    val goalReached = sessionsThisWeek >= goal
    val goalProgress = (sessionsThisWeek.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
            .padding(18.dp)
            .testTag("weekly_report_card")
    ) {
        // Editorial Masthead: BADORD Logo + Weekly Report stamp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadordLogo(size = 32.dp, customLogoPath = customLogoPath)
                Column {
                    Text(
                        text = "BADORD",
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "WEEKLY REPORT CARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (goalReached) extras.accent else MaterialTheme.colorScheme.background)
                    .border(1.dp, if (goalReached) extras.accent else extras.border, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (goalReached) "GOAL HIT" else "IN PROGRESS",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (goalReached) androidx.compose.ui.graphics.Color.White else extras.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = extras.border)
        Spacer(modifier = Modifier.height(14.dp))

        // Player Identity Block
        Text(
            text = profile.displayName,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("weekly_report_player_name")
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "${profile.dominantHand.label}-Handed · ${profile.primaryFormat.label} · ${profile.skillLevel.label}",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        if (profile.focusAreas.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Focus: ${profile.focusAreas.joinToString(" & ") { it.label }}",
                style = MaterialTheme.typography.bodySmall,
                color = extras.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Sessions vs. Weekly Goal bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SESSIONS VS. WEEKLY GOAL",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
            Text(
                text = "$sessionsThisWeek / $goal days",
                style = MaterialTheme.typography.labelMedium,
                color = extras.accent,
                modifier = Modifier.testTag("weekly_report_goal_progress")
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, extras.border, RoundedCornerShape(3.dp))
        ) {
            ScaleXProgressBar(
                progress = goalProgress,
                trackColor = MaterialTheme.colorScheme.background,
                fillColor = extras.accent,
                height = 8.dp,
                cornerRadius = 3.dp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Key Metrics Grid: Mastered Count & Current Streak
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReportMetricCell(
                label = "MASTERED",
                value = "$masteredCount",
                modifier = Modifier.weight(1f)
            )
            ReportMetricCell(
                label = "CURRENT STREAK",
                value = "${streakCount}d",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Most Repeated Error block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                text = "MOST REPEATED ERROR",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (mostRepeated != null) {
                val sample = mostRepeated.value.first()
                Text(
                    text = mostRepeated.key,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${mostRepeated.value.size}× logged · Cue: ${sample.cue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
            } else {
                Text(
                    text = "No mistakes logged yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extras.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ReportMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, extras.border, RoundedCornerShape(6.dp))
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
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
