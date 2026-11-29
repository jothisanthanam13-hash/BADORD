package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CourtZone
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.StatsTimeRange
import com.example.ui.screens.SectionBorderCard
import com.example.ui.theme.BadordThemeExtras

/**
 * Court Error Heatmap:
 * Renders all filtered logged (tapX, tapY) coordinates over the top-down architectural
 * badminton court using smooth radial density markers, with 7D, 30D, and All Time filters.
 */
@Composable
fun CourtHeatmapCard(
    entries: List<MistakeEntryEntity>,
    selectedRange: StatsTimeRange,
    onSelectRange: (StatsTimeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val heatmapDesc = stringResource(R.string.cd_heatmap_court)

    val zoneCounts = CourtZone.entries.associateWith { z -> entries.count { it.zone == z } }
    val hottestZone = zoneCounts.maxByOrNull { it.value }?.takeIf { it.value > 0 }

    SectionBorderCard(modifier = modifier.testTag("court_heatmap_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SPATIAL DENSITY MAP",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
                Text(
                    text = "Court Error Heatmap",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 7D / 30D / All Time segmented filter
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, extras.border, RoundedCornerShape(6.dp))
            ) {
                StatsTimeRange.entries.forEach { range ->
                    val active = range == selectedRange
                    Box(
                        modifier = Modifier
                            .background(if (active) extras.accent else Color.Transparent)
                            .clickable { onSelectRange(range) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("heatmap_range_${range.name.lowercase()}")
                    ) {
                        Text(
                            text = range.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.08f)
                .clip(RoundedCornerShape(8.dp))
                .background(extras.courtSurface)
                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                .semantics { contentDescription = heatmapDesc }
                .testTag("court_heatmap_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = size.width * 0.06f
                val padTop = size.height * 0.09f
                val padBottom = size.height * 0.06f
                val courtLeft = padX
                val courtTop = padTop
                val courtW = size.width - padX * 2f
                val courtH = size.height - padTop - padBottom
                val courtRight = courtLeft + courtW
                val courtBottom = courtTop + courtH
                val zoneH = courtH / 3f

                val lineStroke = 1.dp.toPx()
                val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                // Architectural court lines underneath density markers
                drawRect(
                    color = extras.courtLine,
                    topLeft = Offset(courtLeft, courtTop),
                    size = Size(courtW, courtH),
                    style = Stroke(width = 1.4.dp.toPx())
                )
                val tramInset = courtW * 0.08f
                drawLine(color = extras.courtLine.copy(alpha = 0.45f), start = Offset(courtLeft + tramInset, courtTop), end = Offset(courtLeft + tramInset, courtBottom), strokeWidth = lineStroke)
                drawLine(color = extras.courtLine.copy(alpha = 0.45f), start = Offset(courtRight - tramInset, courtTop), end = Offset(courtRight - tramInset, courtBottom), strokeWidth = lineStroke)

                val shortServiceY = courtTop + courtH * 0.30f
                val doublesBackY = courtTop + courtH * 0.89f
                val centerX = courtLeft + courtW / 2f
                drawLine(color = extras.courtLine, start = Offset(courtLeft, shortServiceY), end = Offset(courtRight, shortServiceY), strokeWidth = lineStroke)
                drawLine(color = extras.courtLine.copy(alpha = 0.45f), start = Offset(courtLeft, doublesBackY), end = Offset(courtRight, doublesBackY), strokeWidth = lineStroke)
                drawLine(color = extras.courtLine, start = Offset(centerX, shortServiceY), end = Offset(centerX, courtBottom), strokeWidth = lineStroke)
                drawLine(color = extras.courtLine.copy(alpha = 0.5f), start = Offset(centerX, courtTop), end = Offset(centerX, shortServiceY), strokeWidth = lineStroke, pathEffect = dashed)
                drawLine(color = extras.courtLine.copy(alpha = 0.45f), start = Offset(courtLeft, courtTop + zoneH), end = Offset(courtRight, courtTop + zoneH), strokeWidth = lineStroke, pathEffect = dashed)
                drawLine(color = extras.courtLine.copy(alpha = 0.45f), start = Offset(courtLeft, courtTop + zoneH * 2f), end = Offset(courtRight, courtTop + zoneH * 2f), strokeWidth = lineStroke, pathEffect = dashed)

                // Net line
                drawLine(
                    color = extras.accent,
                    start = Offset(courtLeft - 5.dp.toPx(), courtTop),
                    end = Offset(courtRight + 5.dp.toPx(), courtTop),
                    strokeWidth = 2.2.dp.toPx()
                )

                // Smooth radial density markers for each logged (tapX, tapY) coordinate
                val densityRadius = (courtW * 0.17f).coerceAtLeast(28f)
                entries.forEach { entry ->
                    val px = courtLeft + entry.tapX.coerceIn(0.04f, 0.96f) * courtW
                    val py = courtTop + entry.tapY.coerceIn(0.04f, 0.96f) * courtH
                    val center = Offset(px, py)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to extras.accent.copy(alpha = 0.46f),
                                0.45f to extras.accent.copy(alpha = 0.22f),
                                1.0f to Color.Transparent
                            ),
                            center = center,
                            radius = densityRadius
                        ),
                        radius = densityRadius,
                        center = center
                    )

                    // Crisp pinpoint coordinate core
                    drawCircle(
                        color = extras.accent,
                        radius = 3.2.dp.toPx(),
                        center = center
                    )
                }
            }

            Text(
                text = "NET",
                style = MaterialTheme.typography.labelSmall,
                color = extras.accent,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            )

            // Zone watermark counts
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .padding(top = 32.dp, bottom = 16.dp),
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
                        HeatmapZoneBadge(leftZ.label, zoneCounts[leftZ] ?: 0, Modifier.weight(1f))
                        HeatmapZoneBadge(rightZ.label, zoneCounts[rightZ] ?: 0, Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entries.size} logged points (${selectedRange.label})",
                style = MaterialTheme.typography.labelSmall,
                color = extras.textMuted
            )
            Text(
                text = if (hottestZone != null) {
                    "HOTTEST ZONE: ${hottestZone.key.label} (${hottestZone.value})"
                } else {
                    "NO POINTS IN RANGE"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (hottestZone != null) extras.accent else extras.textMuted
            )
        }
    }
}

@Composable
private fun HeatmapZoneBadge(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = extras.courtZoneLabel
        )
        if (count > 0) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
