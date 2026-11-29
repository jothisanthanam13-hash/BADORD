package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * BADORD GPU-accelerated motion tokens and reusable micro-animation primitives.
 * Strictly animates ONLY GPU-composited properties (`graphicsLayer` transforms & alpha)
 * and vector Canvas path segments (`PathMeasure` stroke-dashoffset equivalent).
 * Automatically respects Android's reduced-motion setting (`ANIMATOR_DURATION_SCALE == 0f`).
 */
object BadordEasing {
    // cubic-bezier(0.22, 1, 0.36, 1) — fast, decisive slide deceleration
    val Slide = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    // cubic-bezier(0.34, 1.56, 0.64, 1) — crisp tactile spring pop
    val Pop = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
}

val LocalReducedMotion = compositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

/**
 * Tactile press scale (`active:scale-95`) using strictly GPU `graphicsLayer` scale.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 110, easing = BadordEasing.Slide),
        label = "tactile_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Fast GPU fade + vertical slide entrance (`translateY(8dp) -> 0`, `160ms`).
 * Used for tab screen transitions.
 */
fun Modifier.tabScreenEntrance(
    tabKey: Any,
    offsetY: Dp = 8.dp,
    durationMs: Int = 160
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val offsetPx = with(LocalDensity.current) { offsetY.toPx() }
    val progress = remember(tabKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(tabKey, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = BadordEasing.Slide)
            )
        }
    }

    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * offsetPx
    }
}

/**
 * Fast GPU scale + fade entrance for modals and popovers (`scale(0.96) -> scale(1)`, `150ms`).
 */
fun Modifier.modalPopEntrance(
    triggerKey: Any = Unit,
    durationMs: Int = 150
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val progress = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(triggerKey, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = BadordEasing.Slide)
            )
        }
    }

    this.graphicsLayer {
        val p = progress.value
        val s = 0.96f + 0.04f * p
        scaleX = s
        scaleY = s
        alpha = p
    }
}

/**
 * Nav Icon crisp 180ms micro-pop (`scale(0.88) -> scale(1.1) -> scale(1)`).
 */
fun Modifier.navIconPop(popTrigger: Int): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val scale = remember { Animatable(1f) }

    LaunchedEffect(popTrigger, reducedMotion) {
        if (popTrigger <= 0 || reducedMotion) {
            scale.snapTo(1f)
        } else {
            scale.snapTo(0.88f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 180
                    0.88f at 0
                    1.10f at 95 using BadordEasing.Pop
                    1.00f at 180 using BadordEasing.Slide
                }
            )
        }
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/**
 * Star ("One-Thing" Lock) icon that rotates + pops (`scale(1.25) + rotate(15deg) -> settle`) when starred.
 */
@Composable
fun AnimatedPinStarIcon(
    isPinned: Boolean,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val scaleAnim = remember { Animatable(1f) }
    val rotAnim = remember { Animatable(0f) }
    val initialized = remember { BooleanArray(1) { false } }

    LaunchedEffect(isPinned, reducedMotion) {
        if (!initialized[0]) {
            initialized[0] = true
            return@LaunchedEffect
        }
        if (reducedMotion) {
            scaleAnim.snapTo(1f)
            rotAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (isPinned) {
            scaleAnim.snapTo(0.85f)
            rotAnim.snapTo(-8f)
            scaleAnim.animateTo(
                targetValue = 1.25f,
                animationSpec = tween(durationMillis = 130, easing = BadordEasing.Pop)
            )
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 140, easing = BadordEasing.Slide)
            )
        } else {
            scaleAnim.snapTo(0.92f)
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 120, easing = BadordEasing.Slide)
            )
        }
    }

    LaunchedEffect(isPinned, reducedMotion) {
        if (!initialized[0] || reducedMotion) return@LaunchedEffect
        if (isPinned) {
            rotAnim.animateTo(
                targetValue = 15f,
                animationSpec = tween(durationMillis = 130, easing = BadordEasing.Pop)
            )
            rotAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150, easing = BadordEasing.Slide)
            )
        } else {
            rotAnim.snapTo(0f)
        }
    }

    Icon(
        imageVector = if (isPinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .size(iconSize)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                rotationZ = rotAnim.value
            }
    )
}

/**
 * Voice Mic Icon with concentric GPU expanding rings (`scale(1) -> scale(1.6)` + `opacity: 0`)
 * while actively listening.
 */
@Composable
fun VoiceMicIconWithRings(
    isListening: Boolean,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 16.dp
) {
    val reducedMotion = LocalReducedMotion.current

    Box(
        modifier = modifier.size(iconSize + 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isListening && !reducedMotion) {
            val infinite = rememberInfiniteTransition(label = "mic_rings")
            val ring1Progress by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 950, easing = BadordEasing.Slide),
                    repeatMode = RepeatMode.Restart
                ),
                label = "mic_ring_1"
            )
            val ring2Progress by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 950, delayMillis = 450, easing = BadordEasing.Slide),
                    repeatMode = RepeatMode.Restart
                ),
                label = "mic_ring_2"
            )

            Box(
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val s = 1f + 0.6f * ring1Progress
                        scaleX = s
                        scaleY = s
                        alpha = (1f - ring1Progress) * 0.75f
                    }
                    .border(1.2.dp, tint, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val s = 1f + 0.6f * ring2Progress
                        scaleX = s
                        scaleY = s
                        alpha = (1f - ring2Progress) * 0.65f
                    }
                    .border(1.2.dp, tint, CircleShape)
            )
        }

        Icon(
            imageVector = Icons.Filled.Mic,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * 3 tiny vertical equalizer bars animated strictly via GPU `scaleY` with bottom transform origin
 * while SpeechSynthesis / TTS is actively speaking.
 */
@Composable
fun AudioEqualizerBars(
    isActive: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier,
    barHeight: Dp = 12.dp
) {
    val reducedMotion = LocalReducedMotion.current
    if (!isActive) return

    val b1: Float
    val b2: Float
    val b3: Float

    if (reducedMotion) {
        b1 = 0.55f
        b2 = 0.95f
        b3 = 0.70f
    } else {
        val infinite = rememberInfiniteTransition(label = "audio_eq")
        val v1 by infinite.animateFloat(
            initialValue = 0.28f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq_bar_1"
        )
        val v2 by infinite.animateFloat(
            initialValue = 0.95f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 270, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq_bar_2"
        )
        val v3 by infinite.animateFloat(
            initialValue = 0.40f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 410, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq_bar_3"
        )
        b1 = v1
        b2 = v2
        b3 = v3
    }

    Row(
        modifier = modifier.height(barHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(b1, b2, b3).forEach { scale ->
            Box(
                modifier = Modifier
                    .size(width = 2.5.dp, height = barHeight)
                    .graphicsLayer {
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(1.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * Animated SVG-style vector checkmark drawn via `PathMeasure` (`stroke-dashoffset` equivalent).
 */
@Composable
fun AnimatedStrokeCheckmark(
    checked: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    strokeWidth: Dp = 2.dp,
    animateTrigger: Int = 0
) {
    val reducedMotion = LocalReducedMotion.current
    val drawProgress = remember { Animatable(if (checked) 1f else 0f) }

    LaunchedEffect(checked, animateTrigger, reducedMotion) {
        if (!checked) {
            drawProgress.snapTo(0f)
        } else if (reducedMotion) {
            drawProgress.snapTo(1f)
        } else {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = BadordEasing.Slide)
            )
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val p = drawProgress.value
        if (p <= 0.01f) return@Canvas
        val w = this.size.width
        val h = this.size.height

        val fullPath = Path().apply {
            moveTo(w * 0.16f, h * 0.54f)
            lineTo(w * 0.41f, h * 0.78f)
            lineTo(w * 0.85f, h * 0.24f)
        }
        val measure = PathMeasure()
        measure.setPath(fullPath, false)
        val segment = Path()
        measure.getSegment(0f, measure.length * p, segment, true)

        drawPath(
            path = segment,
            color = color,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * GPU-accelerated horizontal progress bar animating strictly via `graphicsLayer { scaleX = ... }`
 * from left origin (never animates width!).
 */
@Composable
fun ScaleXProgressBar(
    progress: Float,
    trackColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    cornerRadius: Dp = 2.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 240, easing = BadordEasing.Slide),
        label = "scalex_progress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animatedProgress
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .background(fillColor)
        )
    }
}
