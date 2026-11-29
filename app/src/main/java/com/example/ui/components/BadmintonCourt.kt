package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.catalog.BadmintonCatalog
import com.example.data.model.BuiltInBadmintonError
import com.example.data.model.CourtZone
import com.example.data.model.LandingMode
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.ShuttleLandingZone
import com.example.ui.theme.BadordThemeExtras
import com.example.util.MistakeEngine
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * 2-Tap Smart Diagnosis Interactive Badminton Half-Court:
 * - Tap 1: Mark where you were standing -> drops monochrome "YOU" pin (`playerStandingZone` + `(x, y)`).
 * - Tap 2: Mark where the shuttle fell / error happened -> drops Electric Blue (`#007BFF`) Shuttle Error pin
 *          across 6 in-court zones + 5 clickable error boundary strips (`Into the Net`, `Short Serve Area`,
 *          `Wide Left`, `Wide Right`, `Long (Back Out)`).
 * - Tap 3 (or "Reset Pins"): Cleanly starts a fresh Step 1 placement.
 * - Draws an animated dashed vector line connecting YOU -> Shuttle Error pin once both pins are placed.
 * - Runs deterministic local `MistakeEngine.recognizeMistake(...)` memoized via `remember` for instant 0-lag diagnosis.
 */
@Composable
fun BadmintonCourtMap(
    selectedLandingZone: ShuttleLandingZone,
    landingMode: LandingMode,
    pinX: Float,
    pinY: Float,
    playerStandingZone: CourtZone?,
    playerStandingX: Float?,
    playerStandingY: Float?,
    hasErrorPin: Boolean,
    selectedErrorId: String,
    isCustomErrorMode: Boolean,
    activeEntries: List<MistakeEntryEntity>,
    onLandingModeChanged: (LandingMode) -> Unit,
    onStandingSpotTapped: (CourtZone, Float, Float) -> Unit,
    onLandingSpotTapped: (ShuttleLandingZone, Float, Float, Float, Float) -> Unit,
    onResetPins: () -> Unit,
    onLandingZonePreset: (ShuttleLandingZone) -> Unit,
    onApplySuggestedMistake: (BuiltInBadmintonError) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val reducedMotion = LocalReducedMotion.current
    val courtDesc = stringResource(R.string.cd_badminton_court)
    val textMeasurer = rememberTextMeasurer()

    val hasStandingPin = playerStandingZone != null && playerStandingX != null && playerStandingY != null
    val hasBothPins = hasStandingPin && hasErrorPin
    val isStep1Active = !hasStandingPin || hasBothPins
    val isStep2Active = hasStandingPin && !hasErrorPin

    var standingAnimSeq by remember { mutableIntStateOf(0) }
    var errorAnimSeq by remember { mutableIntStateOf(0) }
    val standingPopScale = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(1f) }
    val dotPopScale = remember { Animatable(1f) }
    val connectorProgress = remember { Animatable(1f) }

    // Subtle marching-dash animation on the connecting line once both pins are placed
    val dashPhase = if (hasBothPins && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "pin_connector_dash")
        val phase by infiniteTransition.animateFloat(
            initialValue = 28f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dash_phase"
        )
        phase
    } else {
        0f
    }

    // Memoized deterministic diagnosis engine — runs instantaneously on Tap 2 with zero lag
    val diagnosis = remember(playerStandingZone, selectedLandingZone, hasErrorPin, landingMode) {
        if (playerStandingZone != null && hasErrorPin) {
            MistakeEngine.recognizeMistake(
                standingZone = playerStandingZone,
                errorZone = selectedLandingZone,
                landingMode = landingMode,
                kb = BadmintonCatalog.builtInErrors
            )
        } else {
            null
        }
    }

    // Fallback quick-pick list when only an error zone is selected without Step 1
    val quickSuggestions = remember(selectedLandingZone, landingMode, hasErrorPin, playerStandingZone) {
        if (playerStandingZone == null && hasErrorPin) {
            BadmintonCatalog.suggestMistakesForLanding(
                landingZone = selectedLandingZone,
                mode = landingMode,
                limit = 4
            )
        } else {
            emptyList()
        }
    }

    LaunchedEffect(standingAnimSeq, playerStandingX, playerStandingY, reducedMotion) {
        if (standingAnimSeq == 0 || reducedMotion) {
            standingPopScale.snapTo(1f)
            return@LaunchedEffect
        }
        standingPopScale.snapTo(0.45f)
        standingPopScale.animateTo(
            targetValue = 1.18f,
            animationSpec = tween(durationMillis = 120, easing = BadordEasing.Pop)
        )
        standingPopScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 100, easing = BadordEasing.Slide)
        )
    }

    LaunchedEffect(errorAnimSeq, pinX, pinY, reducedMotion) {
        if (errorAnimSeq == 0 || reducedMotion) {
            rippleProgress.snapTo(1f)
            dotPopScale.snapTo(1f)
            return@LaunchedEffect
        }
        rippleProgress.snapTo(0f)
        rippleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = BadordEasing.Slide)
        )
    }

    LaunchedEffect(errorAnimSeq, pinX, pinY, reducedMotion) {
        if (errorAnimSeq == 0 || reducedMotion) {
            dotPopScale.snapTo(1f)
            return@LaunchedEffect
        }
        dotPopScale.snapTo(0.35f)
        dotPopScale.animateTo(
            targetValue = 1.2f,
            animationSpec = tween(durationMillis = 120, easing = BadordEasing.Pop)
        )
        dotPopScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 100, easing = BadordEasing.Slide)
        )
    }

    LaunchedEffect(hasBothPins, playerStandingX, playerStandingY, pinX, pinY, reducedMotion) {
        if (!hasBothPins || reducedMotion) {
            connectorProgress.snapTo(if (hasBothPins) 1f else 0f)
            return@LaunchedEffect
        }
        connectorProgress.snapTo(0f)
        connectorProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = BadordEasing.Slide)
        )
    }

    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        // Section header + Reset Pins button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "2-TAP SMART DIAGNOSIS",
                style = MaterialTheme.typography.labelMedium,
                color = extras.textMuted
            )

            if (hasStandingPin || hasErrorPin) {
                val resetInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .tactilePressScale(resetInteraction)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, extras.border, RoundedCornerShape(4.dp))
                        .clickable(
                            interactionSource = resetInteraction,
                            indication = null,
                            onClick = onResetPins
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("reset_court_pins_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reset pins",
                        tint = extras.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Reset Pins",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Text(
                    text = "YOU → SHUTTLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.accent
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2-Way Mode Toggle: "My Shot Landed" vs "Shuttle Fell On My Side"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LandingMode.entries.forEach { mode ->
                val selected = landingMode == mode
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .tactilePressScale(interaction)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) extras.accent else Color.Transparent)
                        .clickable(
                            interactionSource = interaction,
                            indication = null
                        ) { onLandingModeChanged(mode) }
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag("landing_mode_${mode.code.replace("-", "_")}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) Color.White.copy(alpha = 0.85f) else extras.textMuted,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Crisp 2-Step Status Bar above the court
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("two_tap_status_bar"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StepStatusPill(
                stepNumber = 1,
                title = if (hasStandingPin) "You: ${playerStandingZone!!.label}" else "Tap where you stood",
                isActive = !hasStandingPin,
                isCompleted = hasStandingPin,
                isMonochromeAccent = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("step1_status_pill")
            )
            StepStatusPill(
                stepNumber = 2,
                title = if (hasErrorPin) "Shuttle: ${selectedLandingZone.shortLabel}" else "Tap shuttle / error",
                isActive = isStep2Active,
                isCompleted = hasErrorPin,
                isMonochromeAccent = false,
                modifier = Modifier
                    .weight(1f)
                    .testTag("step2_status_pill")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Expanded Interactive Canvas Court with 2-Tap Pinning & Animated Connecting Vector
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
                .clip(RoundedCornerShape(8.dp))
                .background(extras.courtSurface)
                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                .semantics { contentDescription = courtDesc }
                .testTag("badminton_court_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hasStandingPin, hasErrorPin) {
                        detectTapGestures { offset ->
                            val padX = size.width * 0.13f
                            val padTop = size.height * 0.12f
                            val padBottom = size.height * 0.12f
                            val courtLeft = padX
                            val courtTop = padTop
                            val courtW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val courtH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                            val courtRight = courtLeft + courtW
                            val courtBottom = courtTop + courtH
                            val shortServiceY = courtTop + courtH * 0.30f
                            val shortServeBandHalf = courtH * 0.055f

                            if (!hasStandingPin || hasBothPins) {
                                // Tap 1 (or Tap 3 reset): place monochrome Player Position ("YOU") pin inside court
                                val nx = ((offset.x - courtLeft) / courtW).coerceIn(0.05f, 0.95f)
                                val ny = ((offset.y - courtTop) / courtH).coerceIn(0.05f, 0.95f)
                                val standingZone = CourtZone.fromNormalizedPosition(nx, ny)
                                standingAnimSeq++
                                onStandingSpotTapped(standingZone, nx, ny)
                            } else {
                                // Tap 2: place Electric Blue Shuttle Error pin (in-court OR error boundary)
                                val rawPinX = ((offset.x - courtLeft) / courtW).coerceIn(-0.12f, 1.12f)
                                val rawPinY = ((offset.y - courtTop) / courtH).coerceIn(-0.10f, 1.10f)

                                val detected: ShuttleLandingZone = when {
                                    offset.y < courtTop + courtH * 0.045f -> ShuttleLandingZone.INTO_NET
                                    offset.y > courtBottom -> ShuttleLandingZone.LONG_OUT
                                    offset.x < courtLeft -> ShuttleLandingZone.WIDE_LEFT
                                    offset.x > courtRight -> ShuttleLandingZone.WIDE_RIGHT
                                    kotlin.math.abs(offset.y - shortServiceY) <= shortServeBandHalf -> ShuttleLandingZone.SHORT_SERVE
                                    else -> {
                                        val nx = ((offset.x - courtLeft) / courtW).coerceIn(0.04f, 0.96f)
                                        val ny = ((offset.y - courtTop) / courtH).coerceIn(0.04f, 0.96f)
                                        ShuttleLandingZone.fromCourtZone(CourtZone.fromNormalizedPosition(nx, ny))
                                    }
                                }

                                val courtNormX = ((offset.x - courtLeft) / courtW).coerceIn(0.04f, 0.96f)
                                val courtNormY = ((offset.y - courtTop) / courtH).coerceIn(0.04f, 0.96f)

                                errorAnimSeq++
                                onLandingSpotTapped(detected, rawPinX, rawPinY, courtNormX, courtNormY)
                            }
                        }
                    }
            ) {
                val padX = size.width * 0.13f
                val padTop = size.height * 0.12f
                val padBottom = size.height * 0.12f
                val courtLeft = padX
                val courtTop = padTop
                val courtW = size.width - padX * 2f
                val courtH = size.height - padTop - padBottom
                val courtRight = courtLeft + courtW
                val courtBottom = courtTop + courtH

                val zoneW = courtW / 2f
                val zoneH = courtH / 3f
                val shortServiceY = courtTop + courtH * 0.30f
                val shortServeBandHalf = courtH * 0.052f

                val lineStroke = 1.1.dp.toPx()
                val dashedStroke = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val fineDash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)

                // --- Subtle Error Boundary Strips Around Court ---
                val boundaryTint = extras.courtLine.copy(alpha = 0.05f)

                val isNetSelected = hasErrorPin && selectedLandingZone == ShuttleLandingZone.INTO_NET
                drawRect(
                    color = if (isNetSelected) extras.accentSoft else boundaryTint,
                    topLeft = Offset(courtLeft, 0f),
                    size = Size(courtW, courtTop)
                )
                if (isNetSelected) {
                    drawRect(
                        color = extras.accent,
                        topLeft = Offset(courtLeft, 1.dp.toPx()),
                        size = Size(courtW, courtTop - 1.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                val isWideLeftSelected = hasErrorPin && selectedLandingZone == ShuttleLandingZone.WIDE_LEFT
                drawRect(
                    color = if (isWideLeftSelected) extras.accentSoft else boundaryTint,
                    topLeft = Offset(0f, courtTop),
                    size = Size(courtLeft, courtH)
                )
                if (isWideLeftSelected) {
                    drawRect(
                        color = extras.accent,
                        topLeft = Offset(1.dp.toPx(), courtTop),
                        size = Size(courtLeft - 1.dp.toPx(), courtH),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                val isWideRightSelected = hasErrorPin && selectedLandingZone == ShuttleLandingZone.WIDE_RIGHT
                drawRect(
                    color = if (isWideRightSelected) extras.accentSoft else boundaryTint,
                    topLeft = Offset(courtRight, courtTop),
                    size = Size(size.width - courtRight, courtH)
                )
                if (isWideRightSelected) {
                    drawRect(
                        color = extras.accent,
                        topLeft = Offset(courtRight, courtTop),
                        size = Size(size.width - courtRight - 1.dp.toPx(), courtH),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                val isLongOutSelected = hasErrorPin && selectedLandingZone == ShuttleLandingZone.LONG_OUT
                drawRect(
                    color = if (isLongOutSelected) extras.accentSoft else boundaryTint,
                    topLeft = Offset(courtLeft, courtBottom),
                    size = Size(courtW, size.height - courtBottom)
                )
                if (isLongOutSelected) {
                    drawRect(
                        color = extras.accent,
                        topLeft = Offset(courtLeft, courtBottom),
                        size = Size(courtW, size.height - courtBottom - 1.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // Highlight Player Standing zone softly in monochrome
                if (hasStandingPin) {
                    val sz = playerStandingZone!!
                    val sLeft = courtLeft + sz.colIndex * zoneW
                    val sTop = courtTop + sz.rowIndex * zoneH
                    drawRect(
                        color = onSurfaceColor.copy(alpha = 0.08f),
                        topLeft = Offset(sLeft, sTop),
                        size = Size(zoneW, zoneH)
                    )
                }

                // Highlight selected Shuttle Error zone in Electric Blue
                if (hasErrorPin) {
                    if (!selectedLandingZone.isBoundary) {
                        val cz = selectedLandingZone.fallbackCourtZone
                        val selLeft = courtLeft + cz.colIndex * zoneW
                        val selTop = courtTop + cz.rowIndex * zoneH
                        drawRect(
                            color = extras.accentSoft,
                            topLeft = Offset(selLeft, selTop),
                            size = Size(zoneW, zoneH)
                        )
                        drawRect(
                            color = extras.accent.copy(alpha = 0.7f),
                            topLeft = Offset(selLeft, selTop),
                            size = Size(zoneW, zoneH),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    } else if (selectedLandingZone == ShuttleLandingZone.SHORT_SERVE) {
                        drawRect(
                            color = extras.accentSoft,
                            topLeft = Offset(courtLeft, shortServiceY - shortServeBandHalf),
                            size = Size(courtW, shortServeBandHalf * 2f)
                        )
                        drawRect(
                            color = extras.accent,
                            topLeft = Offset(courtLeft, shortServiceY - shortServeBandHalf),
                            size = Size(courtW, shortServeBandHalf * 2f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                // Subtle dashed guide lines separating out-of-bounds strips
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.28f),
                    start = Offset(0f, courtTop),
                    end = Offset(size.width, courtTop),
                    strokeWidth = 0.8.dp.toPx(),
                    pathEffect = fineDash
                )
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.28f),
                    start = Offset(0f, courtBottom),
                    end = Offset(size.width, courtBottom),
                    strokeWidth = 0.8.dp.toPx(),
                    pathEffect = fineDash
                )

                // Outer doubles court boundary
                drawRect(
                    color = extras.courtLine,
                    topLeft = Offset(courtLeft, courtTop),
                    size = Size(courtW, courtH),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Singles side tramlines (8% inset each side)
                val tramInset = courtW * 0.08f
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.55f),
                    start = Offset(courtLeft + tramInset, courtTop),
                    end = Offset(courtLeft + tramInset, courtBottom),
                    strokeWidth = lineStroke
                )
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.55f),
                    start = Offset(courtRight - tramInset, courtTop),
                    end = Offset(courtRight - tramInset, courtBottom),
                    strokeWidth = lineStroke
                )

                // Net line at top with net posts
                drawLine(
                    color = extras.accent,
                    start = Offset(courtLeft - 5.dp.toPx(), courtTop),
                    end = Offset(courtRight + 5.dp.toPx(), courtTop),
                    strokeWidth = 2.4.dp.toPx()
                )
                drawCircle(
                    color = extras.accent,
                    radius = 3.2.dp.toPx(),
                    center = Offset(courtLeft - 5.dp.toPx(), courtTop)
                )
                drawCircle(
                    color = extras.accent,
                    radius = 3.2.dp.toPx(),
                    center = Offset(courtRight + 5.dp.toPx(), courtTop)
                )

                // Short service line (30% from net)
                drawLine(
                    color = if (hasErrorPin && selectedLandingZone == ShuttleLandingZone.SHORT_SERVE) extras.accent else extras.courtLine,
                    start = Offset(courtLeft, shortServiceY),
                    end = Offset(courtRight, shortServiceY),
                    strokeWidth = if (hasErrorPin && selectedLandingZone == ShuttleLandingZone.SHORT_SERVE) 2.dp.toPx() else lineStroke
                )

                // Doubles back service line (89% from net)
                val doublesBackY = courtTop + courtH * 0.89f
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.55f),
                    start = Offset(courtLeft, doublesBackY),
                    end = Offset(courtRight, doublesBackY),
                    strokeWidth = lineStroke
                )

                // Center service line
                val centerX = courtLeft + courtW / 2f
                drawLine(
                    color = extras.courtLine,
                    start = Offset(centerX, shortServiceY),
                    end = Offset(centerX, courtBottom),
                    strokeWidth = lineStroke
                )

                // 6-Zone architectural dividers (dashed)
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.55f),
                    start = Offset(centerX, courtTop),
                    end = Offset(centerX, shortServiceY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashedStroke
                )
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.45f),
                    start = Offset(courtLeft, courtTop + zoneH),
                    end = Offset(courtRight, courtTop + zoneH),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashedStroke
                )
                drawLine(
                    color = extras.courtLine.copy(alpha = 0.45f),
                    start = Offset(courtLeft, courtTop + zoneH * 2f),
                    end = Offset(courtRight, courtTop + zoneH * 2f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashedStroke
                )

                // Historical active mistake pins (subtle background markers)
                activeEntries.forEach { entry ->
                    val lz = entry.landingZone
                    val hx = if (lz.isBoundary) courtLeft + lz.defaultPinX * courtW else courtLeft + entry.tapX * courtW
                    val hy = if (lz.isBoundary) courtTop + lz.defaultPinY * courtH else courtTop + entry.tapY * courtH
                    drawCircle(
                        color = extras.courtLine.copy(alpha = 0.32f),
                        radius = 3.5.dp.toPx(),
                        center = Offset(hx, hy)
                    )
                }

                // Compute exact pixel centers for both pins
                val standingCenter = if (hasStandingPin) {
                    Offset(
                        x = (courtLeft + playerStandingX!! * courtW).coerceIn(14.dp.toPx(), size.width - 14.dp.toPx()),
                        y = (courtTop + playerStandingY!! * courtH).coerceIn(14.dp.toPx(), size.height - 14.dp.toPx())
                    )
                } else null

                val errorCenter = if (hasErrorPin) {
                    Offset(
                        x = (courtLeft + pinX * courtW).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx()),
                        y = (courtTop + pinY * courtH).coerceIn(10.dp.toPx(), size.height - 10.dp.toPx())
                    )
                } else null

                // --- Animated Dashed Vector Connecting Player Position ("YOU") -> Shuttle Error Pin ---
                if (standingCenter != null && errorCenter != null) {
                    val progress = connectorProgress.value.coerceIn(0f, 1f)
                    val dx = errorCenter.x - standingCenter.x
                    val dy = errorCenter.y - standingCenter.y
                    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

                    if (dist > 6.dp.toPx() && progress > 0.02f) {
                        val animatedEnd = Offset(
                            x = standingCenter.x + dx * progress,
                            y = standingCenter.y + dy * progress
                        )
                        val animatedDashEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(10.dp.toPx(), 6.dp.toPx()),
                            phase = dashPhase
                        )
                        drawLine(
                            color = extras.accent.copy(alpha = 0.9f),
                            start = standingCenter,
                            end = animatedEnd,
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = animatedDashEffect
                        )

                        // Directional chevron arrowhead just before Shuttle Error pin once line arrives
                        if (progress > 0.78f && dist > 22.dp.toPx()) {
                            val angle = atan2(dy.toDouble(), dx.toDouble())
                            val tipPullback = 10.dp.toPx()
                            val tipX = errorCenter.x - (cos(angle) * tipPullback).toFloat()
                            val tipY = errorCenter.y - (sin(angle) * tipPullback).toFloat()
                            val headLen = 8.dp.toPx()
                            val spread = 0.48
                            val wing1 = Offset(
                                x = tipX - (cos(angle - spread) * headLen).toFloat(),
                                y = tipY - (sin(angle - spread) * headLen).toFloat()
                            )
                            val wing2 = Offset(
                                x = tipX - (cos(angle + spread) * headLen).toFloat(),
                                y = tipY - (sin(angle + spread) * headLen).toFloat()
                            )
                            val arrowPath = Path().apply {
                                moveTo(wing1.x, wing1.y)
                                lineTo(tipX, tipY)
                                lineTo(wing2.x, wing2.y)
                            }
                            drawPath(
                                path = arrowPath,
                                color = extras.accent,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // --- Pin 1: Monochrome Player Position Pin ("YOU") ---
                if (standingCenter != null) {
                    val sScale = standingPopScale.value
                    // Soft monochrome halo
                    drawCircle(
                        color = onSurfaceColor.copy(alpha = 0.14f),
                        radius = 14.dp.toPx() * sScale,
                        center = standingCenter
                    )
                    // Outer high-contrast ring
                    drawCircle(
                        color = onSurfaceColor,
                        radius = 7.dp.toPx() * sScale,
                        center = standingCenter
                    )
                    // Inner cutout ring
                    drawCircle(
                        color = surfaceColor,
                        radius = 4.2.dp.toPx() * sScale,
                        center = standingCenter
                    )
                    // Core dot
                    drawCircle(
                        color = onSurfaceColor,
                        radius = 2.2.dp.toPx() * sScale,
                        center = standingCenter
                    )

                    // Crisp monochrome "YOU" label pill directly above (or below if near top) the Player pin
                    val youLayout = textMeasurer.measure(
                        text = "YOU",
                        style = TextStyle(
                            color = surfaceColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    )
                    val pillPadH = 5.dp.toPx()
                    val pillPadV = 2.dp.toPx()
                    val pillW = youLayout.size.width + pillPadH * 2f
                    val pillH = youLayout.size.height + pillPadV * 2f
                    val placeBelow = standingCenter.y < courtTop + 26.dp.toPx()
                    val pillLeft = (standingCenter.x - pillW / 2f).coerceIn(6.dp.toPx(), size.width - pillW - 6.dp.toPx())
                    val pillTop = if (placeBelow) {
                        standingCenter.y + 11.dp.toPx()
                    } else {
                        standingCenter.y - pillH - 10.dp.toPx()
                    }

                    drawRoundRect(
                        color = onSurfaceColor,
                        topLeft = Offset(pillLeft, pillTop),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawText(
                        textLayoutResult = youLayout,
                        topLeft = Offset(pillLeft + pillPadH, pillTop + pillPadV)
                    )
                }

                // --- Pin 2: Electric Blue (#007BFF) Shuttle Error Pin + Expanding Ripple ---
                if (errorCenter != null) {
                    val px = errorCenter.x
                    val py = errorCenter.y
                    val crossLen = 11.dp.toPx()
                    val pinScale = dotPopScale.value

                    val rp = rippleProgress.value
                    if (rp < 0.99f) {
                        val rippleRadius = (6.dp.toPx() + 28.dp.toPx() * rp)
                        val rippleAlpha = ((1f - rp) * 0.85f).coerceIn(0f, 1f)
                        drawCircle(
                            color = extras.accent.copy(alpha = rippleAlpha),
                            radius = rippleRadius,
                            center = Offset(px, py),
                            style = Stroke(width = (2.dp.toPx() * (1f - rp * 0.5f)).coerceAtLeast(0.8f))
                        )
                    }

                    drawLine(
                        color = extras.accent.copy(alpha = 0.75f),
                        start = Offset(px - crossLen, py),
                        end = Offset(px + crossLen, py),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawLine(
                        color = extras.accent.copy(alpha = 0.75f),
                        start = Offset(px, py - crossLen),
                        end = Offset(px, py + crossLen),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawCircle(
                        color = extras.accent.copy(alpha = 0.22f),
                        radius = 12.dp.toPx() * pinScale,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = extras.accent,
                        radius = 5.5.dp.toPx() * pinScale,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx() * pinScale,
                        center = Offset(px, py)
                    )
                }
            }

            // Top Boundary Label: INTO THE NET
            Text(
                text = "INTO THE NET",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                color = if (hasErrorPin && selectedLandingZone == ShuttleLandingZone.INTO_NET) extras.accent else extras.courtZoneLabel,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )

            // Bottom Boundary Label: LONG (BACK OUT)
            Text(
                text = "LONG (BACK OUT)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                color = if (hasErrorPin && selectedLandingZone == ShuttleLandingZone.LONG_OUT) extras.accent else extras.courtZoneLabel,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )

            // Left Boundary Label: WIDE L
            Text(
                text = "WIDE L",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = if (hasErrorPin && selectedLandingZone == ShuttleLandingZone.WIDE_LEFT) extras.accent else extras.courtZoneLabel,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .rotate(-90f)
            )

            // Right Boundary Label: WIDE R
            Text(
                text = "WIDE R",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = if (hasErrorPin && selectedLandingZone == ShuttleLandingZone.WIDE_RIGHT) extras.accent else extras.courtZoneLabel,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .rotate(90f)
            )

            // 6 Zone Watermark Labels inside the inner court bounds
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 46.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(
                    ShuttleLandingZone.FRONT_LEFT to ShuttleLandingZone.FRONT_RIGHT,
                    ShuttleLandingZone.MID_LEFT to ShuttleLandingZone.MID_RIGHT,
                    ShuttleLandingZone.REAR_LEFT to ShuttleLandingZone.REAR_RIGHT
                ).forEach { (leftZone, rightZone) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZoneWatermarkLabel(
                            label = leftZone.shortLabel,
                            isSelected = hasErrorPin && selectedLandingZone == leftZone,
                            modifier = Modifier.weight(1f)
                        )
                        ZoneWatermarkLabel(
                            label = rightZone.shortLabel,
                            isSelected = hasErrorPin && selectedLandingZone == rightZone,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- Instant Auto-Recognized Mistake Card (once BOTH pins are placed) ---
        if (diagnosis != null) {
            val primaryError = diagnosis.primary.error
            val isPrimaryApplied = !isCustomErrorMode && selectedErrorId == primaryError.id
            val applyInteraction = remember { MutableInteractionSource() }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, extras.accent, RoundedCornerShape(8.dp))
                    .padding(12.dp)
                    .testTag("auto_recognized_mistake_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = extras.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "AUTO-RECOGNIZED MISTAKE",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.accent
                        )
                    }
                    Text(
                        text = landingMode.shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = extras.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Route badge: Standing: Rear-Left -> Missed: Front-Right
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(extras.accentSoft)
                        .border(1.dp, extras.accent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("diagnosis_route_badge")
                ) {
                    Text(
                        text = diagnosis.routeBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = primaryError.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = diagnosis.summaryReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = primaryError.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textMuted
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textMuted
                    )
                    Text(
                        text = "Cue: ${primaryError.cue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.accent
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 1-Tap "Apply Diagnosis" Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .tactilePressScale(applyInteraction)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isPrimaryApplied) extras.accentSoft else extras.accent)
                        .border(1.dp, extras.accent, RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = applyInteraction,
                            indication = null
                        ) { onApplySuggestedMistake(primaryError) }
                        .testTag("apply_diagnosis_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPrimaryApplied) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = extras.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isPrimaryApplied) "Diagnosis Applied" else "Apply Diagnosis",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isPrimaryApplied) extras.accent else Color.White
                    )
                }

                if (diagnosis.alternatives.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 1.dp, color = extras.border)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "CLOSE VARIATIONS (TAP TO APPLY)",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        diagnosis.alternatives.forEach { alt ->
                            val err = alt.error
                            val isSelected = !isCustomErrorMode && selectedErrorId == err.id
                            val altInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactilePressScale(altInteraction)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) extras.accentSoft else MaterialTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        if (isSelected) extras.accent else extras.border,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable(
                                        interactionSource = altInteraction,
                                        indication = null
                                    ) { onApplySuggestedMistake(err) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("alt_diagnosis_${err.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = err.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${err.category.label} · ${err.cue}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) extras.accent else extras.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Applied",
                                        tint = extras.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Compact step guidance prompt before both pins are placed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isStep2Active) extras.accentSoft else MaterialTheme.colorScheme.background)
                    .border(
                        1.dp,
                        if (isStep2Active) extras.accent else extras.border,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("detected_landing_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = null,
                    tint = if (isStep2Active) extras.accent else extras.textMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isStep2Active) {
                        "Standing: ${playerStandingZone!!.spokenLabel} — Now tap where the shuttle fell or missed."
                    } else {
                        "Step 1: Tap where you were standing inside the court."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isStep2Active) extras.accent else extras.textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (quickSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickSuggestions.forEach { err ->
                        val isSelected = !isCustomErrorMode && selectedErrorId == err.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) extras.accent else MaterialTheme.colorScheme.background)
                                .border(1.dp, if (isSelected) extras.accent else extras.border, RoundedCornerShape(6.dp))
                                .clickable { onApplySuggestedMistake(err) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = err.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Accessible Quick-Select: Error Boundary Zones (always targets Step 2 Shuttle Error)
        Text(
            text = "ERROR BOUNDARIES",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ShuttleLandingZone.boundaryErrorZones.forEach { zone ->
                LandingZoneChip(
                    zone = zone,
                    selected = hasErrorPin && selectedLandingZone == zone,
                    onClick = {
                        errorAnimSeq++
                        onLandingZonePreset(zone)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Accessible Quick-Select: 6 In-Court Zones (Step 1 when Standing not set, Step 2 once Standing is set)
        Text(
            text = if (isStep1Active && !hasBothPins) "IN-COURT ZONES (STEP 1: STANDING)" else "IN-COURT ZONES (STEP 2: SHUTTLE)",
            style = MaterialTheme.typography.labelSmall,
            color = extras.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                ShuttleLandingZone.FRONT_LEFT,
                ShuttleLandingZone.FRONT_RIGHT,
                ShuttleLandingZone.MID_LEFT
            ).forEach { zone ->
                LandingZoneChip(
                    zone = zone,
                    selected = (hasErrorPin && selectedLandingZone == zone) ||
                        (!hasErrorPin && playerStandingZone == zone.fallbackCourtZone),
                    onClick = {
                        if (playerStandingZone == null) standingAnimSeq++ else errorAnimSeq++
                        onLandingZonePreset(zone)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                ShuttleLandingZone.MID_RIGHT,
                ShuttleLandingZone.REAR_LEFT,
                ShuttleLandingZone.REAR_RIGHT
            ).forEach { zone ->
                LandingZoneChip(
                    zone = zone,
                    selected = (hasErrorPin && selectedLandingZone == zone) ||
                        (!hasErrorPin && playerStandingZone == zone.fallbackCourtZone),
                    onClick = {
                        if (playerStandingZone == null) standingAnimSeq++ else errorAnimSeq++
                        onLandingZonePreset(zone)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StepStatusPill(
    stepNumber: Int,
    title: String,
    isActive: Boolean,
    isCompleted: Boolean,
    isMonochromeAccent: Boolean,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    val activeBorder = when {
        isActive -> extras.accent
        isCompleted && !isMonochromeAccent -> extras.accent
        isCompleted && isMonochromeAccent -> MaterialTheme.colorScheme.onSurface
        else -> extras.border
    }
    val containerBg = when {
        isActive -> extras.accentSoft
        isCompleted && !isMonochromeAccent -> extras.accentSoft
        else -> MaterialTheme.colorScheme.background
    }
    val badgeBg = when {
        isActive -> extras.accent
        isCompleted && isMonochromeAccent -> MaterialTheme.colorScheme.onSurface
        isCompleted -> extras.accent
        else -> extras.subtleSurface
    }
    val badgeFg = when {
        isActive -> Color.White
        isCompleted && isMonochromeAccent -> MaterialTheme.colorScheme.surface
        isCompleted -> Color.White
        else -> extras.textMuted
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerBg)
            .border(1.dp, activeBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = "$stepNumber",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = badgeFg
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive || isCompleted) MaterialTheme.colorScheme.onSurface else extras.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ZoneWatermarkLabel(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) extras.accent else extras.courtZoneLabel
        )
    }
}

@Composable
private fun LandingZoneChip(
    zone: ShuttleLandingZone,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) extras.accent else MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (selected) extras.accent else extras.border,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag("zone_chip_${zone.code.replace("-", "_")}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = zone.shortLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
