package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BadordTheme
import com.example.ui.theme.BadordThemeExtras
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private class CircularRevealShape(
    private val origin: Offset,
    private val progress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = if (origin == Offset.Unspecified) size.width * 0.85f else origin.x.coerceIn(0f, size.width)
        val cy = if (origin == Offset.Unspecified) 80f else origin.y.coerceIn(0f, size.height)
        val maxRadius = hypot(
            max(cx, size.width - cx).toDouble(),
            max(cy, size.height - cy).toDouble()
        ).toFloat()
        val radius = maxRadius * progress
        val path = Path().apply {
            addOval(
                Rect(
                    left = cx - radius,
                    top = cy - radius,
                    right = cx + radius,
                    bottom = cy + radius
                )
            )
        }
        return Outline.Generic(path)
    }
}

/**
 * Fullscreen circular expanding reveal wrapper for switching between Dark (#09090B)
 * and Light (#F7F7F5) modes originating from the theme toggle button coordinates.
 */
@Composable
fun CircularRevealThemeHost(
    targetDarkTheme: Boolean,
    revealOrigin: Offset,
    content: @Composable (isDark: Boolean) -> Unit
) {
    var settledDarkTheme by remember { mutableStateOf(targetDarkTheme) }
    val revealProgress = remember { Animatable(1f) }
    var isAnimating by remember { mutableStateOf(false) }

    LaunchedEffect(targetDarkTheme) {
        if (targetDarkTheme != settledDarkTheme) {
            isAnimating = true
            revealProgress.snapTo(0f)
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
            settledDarkTheme = targetDarkTheme
            isAnimating = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Base settled theme layer
        BadordTheme(darkTheme = settledDarkTheme) {
            content(settledDarkTheme)
        }

        // Expanding circular reveal overlay of the incoming theme
        if (isAnimating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircularRevealShape(origin = revealOrigin, progress = revealProgress.value))
            ) {
                BadordTheme(darkTheme = targetDarkTheme) {
                    content(targetDarkTheme)
                }
            }
        }
    }
}

/**
 * Animated Sun-to-Moon theme toggle icon button with 1.dp hairline border
 * that reports its center screen coordinates for the circular expanding reveal.
 */
@Composable
fun ThemeToggleButton(
    isDark: Boolean,
    onToggle: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    var centerInRoot by remember { mutableStateOf(Offset.Unspecified) }
    val morphProgress by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "sun_moon_morph"
    )
    val contentDesc = stringResource(R.string.action_toggle_theme)
    val extraColors = BadordThemeExtras.colors
    val iconColor = MaterialTheme.colorScheme.onBackground
    val bgColor = MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                val topLeft = coords.positionInRoot()
                centerInRoot = Offset(
                    x = topLeft.x + coords.size.width / 2f,
                    y = topLeft.y + coords.size.height / 2f
                )
            }
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, extraColors.border, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) { onToggle(centerInRoot) }
            .semantics { contentDescription = contentDesc }
            .testTag("theme_toggle_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseRadius = size.minDimension * (0.24f + 0.14f * morphProgress)

            rotate(degrees = morphProgress * 45f, pivot = Offset(cx, cy)) {
                // Sun rays fade out and shrink as it becomes Moon
                val rayAlpha = (1f - morphProgress * 1.4f).coerceIn(0f, 1f)
                if (rayAlpha > 0.01f) {
                    val innerR = size.minDimension * 0.34f
                    val outerR = size.minDimension * (0.47f - 0.1f * morphProgress)
                    for (i in 0 until 8) {
                        val angleRad = Math.toRadians(i * 45.0)
                        val sx = cx + (innerR * cos(angleRad)).toFloat()
                        val sy = cy + (innerR * sin(angleRad)).toFloat()
                        val ex = cx + (outerR * cos(angleRad)).toFloat()
                        val ey = cy + (outerR * sin(angleRad)).toFloat()
                        drawLine(
                            color = iconColor.copy(alpha = rayAlpha),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = 1.7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Core disc
                drawCircle(
                    color = iconColor,
                    radius = baseRadius,
                    center = Offset(cx, cy)
                )

                // Crescent cutout circle sliding in to form Moon
                if (morphProgress > 0.05f) {
                    val cutoutOffset = Offset(
                        x = cx + baseRadius * (1.55f - 0.92f * morphProgress),
                        y = cy - baseRadius * (1.25f - 0.85f * morphProgress)
                    )
                    drawCircle(
                        color = bgColor,
                        radius = baseRadius * (0.88f * morphProgress),
                        center = cutoutOffset
                    )
                }
            }
        }
    }
}
