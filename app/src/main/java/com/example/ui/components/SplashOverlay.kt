package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.DarkTextSecondary
import com.example.ui.theme.ElectricBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Opening 5-second splash screen showing the BADORD logo with smooth fade-in
 * animation, a minimalist countdown hairline, and a Skip button.
 */
@Composable
fun SplashOverlay(
    customLogoPath: String?,
    onFinished: () -> Unit
) {
    val contentAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.92f) }
    val progress = remember { Animatable(0f) }
    var secondsLeft by remember { mutableIntStateOf(5) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 5000, easing = LinearEasing)
            )
        }
        for (sec in 5 downTo 1) {
            secondsLeft = sec
            delay(1000L)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("splash_overlay")
    ) {
        // Top-right Skip button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onFinished)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("splash_skip_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${stringResource(R.string.action_skip)} (${secondsLeft}s)",
                style = MaterialTheme.typography.labelMedium,
                color = DarkTextPrimary
            )
        }

        // Centered brand emblem + wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(contentAlpha.value)
                .scale(logoScale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadordLogo(
                size = 86.dp,
                customLogoPath = customLogoPath,
                forceWhiteMonogram = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.brand_wordmark),
                style = MaterialTheme.typography.displayLarge.copy(
                    letterSpacing = 6.sp
                ),
                color = DarkTextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.brand_tagline),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                color = DarkTextSecondary
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Minimalist 1px-framed progress hairline
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(3.dp)
                    .background(DarkBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = progress.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(ElectricBlue)
                )
            }
        }

        // Bottom offline badge
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .alpha(contentAlpha.value)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ElectricBlue)
            )
            Text(
                text = "OFFLINE TRAINING LOG",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF71717A)
            )
        }
    }
}
