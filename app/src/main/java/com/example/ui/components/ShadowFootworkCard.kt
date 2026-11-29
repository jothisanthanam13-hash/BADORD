package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CourtZone
import com.example.ui.screens.SectionBorderCard
import com.example.ui.theme.BadordThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Shadow-Footwork Audio Caller:
 * Calls out the 6 badminton court zones (Front-Left .. Rear-Right) at an adjustable
 * 1.5s to 5.0s interval using offline Android TextToSpeech, with live visual highlight
 * on the top-down vector court and a "Weakness-Weighted" toggle (2x weight on highest-error zones).
 */
@Composable
fun ShadowFootworkCard(
    zoneErrorCounts: Map<CourtZone, Int>,
    onSpeakZone: (String) -> Unit,
    onStopSpeech: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    var isRunning by remember { mutableStateOf(false) }
    var intervalSeconds by remember { mutableFloatStateOf(2.5f) }
    var weaknessWeighted by remember { mutableStateOf(false) }
    var activeZone by remember { mutableStateOf<CourtZone?>(null) }
    var callCount by remember { mutableIntStateOf(0) }
    val intervalProgress = remember { Animatable(0f) }

    // Identify highest-error zones from logged history (boosted 2x when Weakness-Weighted is ON)
    val maxErrorCount = remember(zoneErrorCounts) { zoneErrorCounts.values.maxOrNull() ?: 0 }
    val boostedZones = remember(zoneErrorCounts, maxErrorCount) {
        if (maxErrorCount <= 0) {
            emptySet()
        } else {
            zoneErrorCounts.filterValues { it == maxErrorCount }.keys
        }
    }

    // Stop speech cleanly if this composable leaves composition (e.g., tab switch)
    DisposableEffect(Unit) {
        onDispose {
            isRunning = false
            onStopSpeech()
        }
    }

    // Main caller loop
    LaunchedEffect(isRunning, intervalSeconds, weaknessWeighted, boostedZones) {
        if (!isRunning) {
            intervalProgress.snapTo(0f)
            return@LaunchedEffect
        }
        while (isActive && isRunning) {
            val picked = pickWeightedCourtZone(
                boostedZones = if (weaknessWeighted) boostedZones else emptySet()
            )
            activeZone = picked
            callCount++
            onSpeakZone(picked.spokenLabel)

            val delayMs = (intervalSeconds * 1000f).roundToInt().coerceIn(1500, 5000)
            intervalProgress.snapTo(0f)
            intervalProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = delayMs, easing = LinearEasing)
            )
        }
    }

    val formattedInterval = remember(intervalSeconds) {
        String.format("%.1fs", (intervalSeconds * 10f).roundToInt() / 10f)
    }

    SectionBorderCard(
        highlighted = isRunning,
        modifier = modifier.testTag("shadow_footwork_card")
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = extras.accent,
                    modifier = Modifier.size(18.dp)
                )
                AudioEqualizerBars(
                    isActive = isRunning,
                    barColor = extras.accent,
                    barHeight = 13.dp
                )
                Column {
                    Text(
                        text = "AUDIO FOOTWORK DRILL",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                    Text(
                        text = "Shadow-Footwork Caller",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (callCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$callCount CALLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Active Callout Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (isRunning && activeZone != null) extras.accentSoft else MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (isRunning && activeZone != null) extras.accent else extras.border,
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isRunning) "LIVE CALL" else "NEXT CALL READY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isRunning) extras.accent else extras.textMuted
                )
                Text(
                    text = activeZone?.spokenLabel?.uppercase() ?: "TAP START TO CALL ZONES",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isRunning && activeZone != null) extras.accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("shadow_active_zone_label")
                )
            }
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(extras.accent)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formattedInterval,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Subtle interval pacing hairline (strictly GPU scaleX transform)
        if (isRunning) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(extras.border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = intervalProgress.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(extras.accent)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Highlight Vector Badminton Court
        ShadowCourtDisplay(
            activeZone = activeZone,
            isRunning = isRunning,
            weaknessWeighted = weaknessWeighted,
            boostedZones = boostedZones,
            zoneErrorCounts = zoneErrorCounts
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Interval Slider (1.5s to 5.0s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CALL INTERVAL",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )
            Text(
                text = formattedInterval,
                style = MaterialTheme.typography.labelLarge,
                color = extras.accent,
                modifier = Modifier.testTag("shadow_interval_value")
            )
        }

        Slider(
            value = intervalSeconds,
            onValueChange = { raw ->
                val snapped = (raw * 10f).roundToInt() / 10f
                intervalSeconds = snapped.coerceIn(1.5f, 5.0f)
            },
            valueRange = 1.5f..5.0f,
            colors = SliderDefaults.colors(
                thumbColor = extras.accent,
                activeTrackColor = extras.accent,
                inactiveTrackColor = extras.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shadow_interval_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "1.5s · Fast", style = MaterialTheme.typography.labelSmall, color = extras.textMuted)
            Text(text = "5.0s · Recovery", style = MaterialTheme.typography.labelSmall, color = extras.textMuted)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Weakness-Weighted 2x Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (weaknessWeighted) extras.accentSoft else MaterialTheme.colorScheme.background)
                .border(
                    1.dp,
                    if (weaknessWeighted) extras.accent else extras.border,
                    RoundedCornerShape(6.dp)
                )
                .clickable { weaknessWeighted = !weaknessWeighted }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("weakness_weighted_row"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weakness-Weighted (2×)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val boostSummary = if (boostedZones.isEmpty()) {
                    "Log mistakes to weight your weakest zones 2× more often"
                } else {
                    "2× priority: ${boostedZones.joinToString(", ") { it.label }} ($maxErrorCount logged)"
                }
                Text(
                    text = boostSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (weaknessWeighted && boostedZones.isNotEmpty()) extras.accent else extras.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = weaknessWeighted,
                onCheckedChange = { weaknessWeighted = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = extras.accent,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
                    uncheckedTrackColor = extras.subtleSurface,
                    uncheckedBorderColor = extras.border
                ),
                modifier = Modifier.testTag("weakness_weighted_switch")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Start / Stop Button
        Button(
            onClick = {
                if (isRunning) {
                    isRunning = false
                    onStopSpeech()
                } else {
                    callCount = 0
                    isRunning = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("shadow_caller_start_stop_button"),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) MaterialTheme.colorScheme.onBackground else extras.accent,
                contentColor = if (isRunning) MaterialTheme.colorScheme.background else Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
        ) {
            androidx.compose.material3.Icon(
                imageVector = if (isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isRunning) "Stop Audio Caller" else "Start Audio Caller",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private fun pickWeightedCourtZone(boostedZones: Set<CourtZone>): CourtZone {
    val weightedPool = mutableListOf<CourtZone>()
    CourtZone.entries.forEach { zone ->
        weightedPool.add(zone)
        if (boostedZones.contains(zone)) {
            // Exact 2x frequency weight for highest-error zones
            weightedPool.add(zone)
        }
    }
    return weightedPool[Random.nextInt(weightedPool.size)]
}

@Composable
private fun ShadowCourtDisplay(
    activeZone: CourtZone?,
    isRunning: Boolean,
    weaknessWeighted: Boolean,
    boostedZones: Set<CourtZone>,
    zoneErrorCounts: Map<CourtZone, Int>
) {
    val extras = BadordThemeExtras.colors
    val desc = stringResource(R.string.cd_shadow_court)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.18f)
            .clip(RoundedCornerShape(8.dp))
            .background(extras.courtSurface)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .semantics { contentDescription = desc }
            .testTag("shadow_court_svg")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = size.width * 0.06f
            val padTop = size.height * 0.10f
            val padBottom = size.height * 0.06f
            val courtLeft = padX
            val courtTop = padTop
            val courtW = size.width - padX * 2f
            val courtH = size.height - padTop - padBottom
            val courtRight = courtLeft + courtW
            val courtBottom = courtTop + courtH
            val zoneW = courtW / 2f
            val zoneH = courtH / 3f

            // Subtle border highlight on weakness-boosted zones when enabled
            if (weaknessWeighted) {
                boostedZones.forEach { z ->
                    val zl = courtLeft + z.colIndex * zoneW
                    val zt = courtTop + z.rowIndex * zoneH
                    drawRect(
                        color = extras.accent.copy(alpha = 0.08f),
                        topLeft = Offset(zl, zt),
                        size = Size(zoneW, zoneH)
                    )
                }
            }

            // Active called zone strong highlight
            if (activeZone != null) {
                val al = courtLeft + activeZone.colIndex * zoneW
                val at = courtTop + activeZone.rowIndex * zoneH
                drawRect(
                    color = if (isRunning) extras.accent.copy(alpha = 0.28f) else extras.accentSoft,
                    topLeft = Offset(al, at),
                    size = Size(zoneW, zoneH)
                )
                drawRect(
                    color = extras.accent,
                    topLeft = Offset(al, at),
                    size = Size(zoneW, zoneH),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Target indicator dot in center of called zone
                val cx = al + zoneW / 2f
                val cy = at + zoneH / 2f
                drawCircle(
                    color = extras.accent.copy(alpha = 0.22f),
                    radius = 16.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = extras.accent,
                    radius = 5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            val lineStroke = 1.dp.toPx()
            val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Outer boundary
            drawRect(
                color = extras.courtLine,
                topLeft = Offset(courtLeft, courtTop),
                size = Size(courtW, courtH),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Net line + posts
            drawLine(
                color = extras.accent,
                start = Offset(courtLeft - 5.dp.toPx(), courtTop),
                end = Offset(courtRight + 5.dp.toPx(), courtTop),
                strokeWidth = 2.2.dp.toPx()
            )
            drawCircle(color = extras.accent, radius = 3.dp.toPx(), center = Offset(courtLeft - 5.dp.toPx(), courtTop))
            drawCircle(color = extras.accent, radius = 3.dp.toPx(), center = Offset(courtRight + 5.dp.toPx(), courtTop))

            // Singles tramlines
            val tramInset = courtW * 0.08f
            drawLine(
                color = extras.courtLine.copy(alpha = 0.5f),
                start = Offset(courtLeft + tramInset, courtTop),
                end = Offset(courtLeft + tramInset, courtBottom),
                strokeWidth = lineStroke
            )
            drawLine(
                color = extras.courtLine.copy(alpha = 0.5f),
                start = Offset(courtRight - tramInset, courtTop),
                end = Offset(courtRight - tramInset, courtBottom),
                strokeWidth = lineStroke
            )

            // Short service line + center line + zone dividers
            val shortServiceY = courtTop + courtH * 0.30f
            val centerX = courtLeft + courtW / 2f
            drawLine(color = extras.courtLine, start = Offset(courtLeft, shortServiceY), end = Offset(courtRight, shortServiceY), strokeWidth = lineStroke)
            drawLine(color = extras.courtLine, start = Offset(centerX, shortServiceY), end = Offset(centerX, courtBottom), strokeWidth = lineStroke)
            drawLine(color = extras.courtLine.copy(alpha = 0.55f), start = Offset(centerX, courtTop), end = Offset(centerX, shortServiceY), strokeWidth = lineStroke, pathEffect = dashed)
            drawLine(color = extras.courtLine.copy(alpha = 0.5f), start = Offset(courtLeft, courtTop + zoneH), end = Offset(courtRight, courtTop + zoneH), strokeWidth = lineStroke, pathEffect = dashed)
            drawLine(color = extras.courtLine.copy(alpha = 0.5f), start = Offset(courtLeft, courtTop + zoneH * 2f), end = Offset(courtRight, courtTop + zoneH * 2f), strokeWidth = lineStroke, pathEffect = dashed)
        }

        Text(
            text = "NET",
            style = MaterialTheme.typography.labelSmall,
            color = extras.accent,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        )

        // 6 Zone Labels + Optional 2x Weakness Tag
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
                .padding(top = 30.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(
                CourtZone.FRONT_L to CourtZone.FRONT_R,
                CourtZone.MID_L to CourtZone.MID_R,
                CourtZone.REAR_L to CourtZone.REAR_R
            ).forEach { (leftZ, rightZ) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShadowZoneCellLabel(
                        zone = leftZ,
                        isActive = activeZone == leftZ,
                        isBoosted = weaknessWeighted && boostedZones.contains(leftZ),
                        errorCount = zoneErrorCounts[leftZ] ?: 0,
                        modifier = Modifier.weight(1f)
                    )
                    ShadowZoneCellLabel(
                        zone = rightZ,
                        isActive = activeZone == rightZ,
                        isBoosted = weaknessWeighted && boostedZones.contains(rightZ),
                        errorCount = zoneErrorCounts[rightZ] ?: 0,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShadowZoneCellLabel(
    zone: CourtZone,
    isActive: Boolean,
    isBoosted: Boolean,
    errorCount: Int,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = zone.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) extras.accent else extras.courtZoneLabel
        )
        if (isBoosted) {
            Text(
                text = "2× ($errorCount)",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent
            )
        } else if (errorCount > 0) {
            Text(
                text = "$errorCount err",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
        }
    }
}
