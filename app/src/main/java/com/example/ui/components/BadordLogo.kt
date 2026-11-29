package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricBlue
import java.io.File

/**
 * Top-level shared custom logo path provided by BadordApp so every BadordLogo
 * instance (Header, Sidebar, Splash Screen, Weekly Report Card, Settings, Onboarding)
 * stays immediately synchronized when the user uploads or resets a custom logo.
 */
val LocalCustomLogoPath = compositionLocalOf<String?> { null }

/**
 * Custom BADORD vector brand logo:
 * - Stylized bold letter "B" shaped like a badminton racket (upper racket head loop + Y-throat + angled handle + lower crescent bowl)
 * - Electric Blue (#007BFF) 3-feather shuttlecock positioned at the top-right
 * Supports rendering a user-uploaded compressed custom logo image immediately with ContentScale.Fit.
 */
@Composable
fun BadordLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    customLogoPath: String? = LocalCustomLogoPath.current,
    forceWhiteMonogram: Boolean = false
) {
    val resolvedPath = customLogoPath ?: LocalCustomLogoPath.current
    val customBitmap = remember(resolvedPath) {
        resolvedPath
            ?.takeIf { it.isNotBlank() }
            ?.let { path ->
                val file = File(path)
                if (file.exists() && file.length() > 0L) {
                    runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
                } else {
                    null
                }
            }
    }
    val customDesc = stringResource(R.string.cd_custom_logo)
    val defaultDesc = stringResource(R.string.cd_brand_logo)

    if (customBitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = customBitmap,
                contentDescription = customDesc,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val racketColor = if (forceWhiteMonogram) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onBackground
        val shuttleColor = ElectricBlue

        Canvas(
            modifier = modifier
                .size(size)
                .semantics { contentDescription = defaultDesc }
        ) {
            val w = this.size.width
            val h = this.size.height

            fun x(v: Float) = w * v
            fun y(v: Float) = h * v

            // -----------------------------------------------------------------
            // 1. Upper "B" loop + Badminton Racket Throat & Angled Handle
            //    Uses PathFillType.EvenOdd so the inner head window and Y-throat
            //    triangle cut out cleanly against any background theme.
            // -----------------------------------------------------------------
            val racketUpperBPath = Path().apply {
                fillType = PathFillType.EvenOdd

                // Outer silhouette: starts at sharp top-left corner of "B"
                moveTo(x(0.136f), y(0.195f))
                lineTo(x(0.356f), y(0.195f))
                // Bold rounded upper-right arc of the "B" / racket head
                cubicTo(
                    x(0.498f), y(0.195f),
                    x(0.556f), y(0.285f),
                    x(0.544f), y(0.398f)
                )
                cubicTo(
                    x(0.537f), y(0.462f),
                    x(0.506f), y(0.514f),
                    x(0.464f), y(0.556f)
                )
                // Diagonal right side of throat & shaft flowing down-left at ~45 deg
                lineTo(x(0.220f), y(0.806f))
                cubicTo(
                    x(0.200f), y(0.826f),
                    x(0.186f), y(0.854f),
                    x(0.168f), y(0.876f)
                )
                // Slight flare of the racket grip + rounded handle butt cap
                lineTo(x(0.114f), y(0.934f))
                cubicTo(
                    x(0.095f), y(0.954f),
                    x(0.072f), y(0.955f),
                    x(0.055f), y(0.938f)
                )
                lineTo(x(0.036f), y(0.919f))
                cubicTo(
                    x(0.020f), y(0.902f),
                    x(0.021f), y(0.878f),
                    x(0.041f), y(0.858f)
                )
                lineTo(x(0.098f), y(0.802f))
                // Left edge of shaft curving smoothly up into the left throat leg
                cubicTo(
                    x(0.124f), y(0.774f),
                    x(0.144f), y(0.736f),
                    x(0.160f), y(0.692f)
                )
                cubicTo(
                    x(0.178f), y(0.642f),
                    x(0.188f), y(0.602f),
                    x(0.192f), y(0.568f)
                )
                // Short horizontal step out to the left vertical stem of "B"
                lineTo(x(0.136f), y(0.568f))
                close()

                // Cutout A: Inner D-shaped racket head window
                moveTo(x(0.234f), y(0.292f))
                lineTo(x(0.350f), y(0.292f))
                cubicTo(
                    x(0.422f), y(0.292f),
                    x(0.456f), y(0.338f),
                    x(0.449f), y(0.402f)
                )
                cubicTo(
                    x(0.444f), y(0.444f),
                    x(0.418f), y(0.478f),
                    x(0.382f), y(0.514f)
                )
                lineTo(x(0.338f), y(0.556f))
                cubicTo(
                    x(0.312f), y(0.574f),
                    x(0.270f), y(0.570f),
                    x(0.246f), y(0.544f)
                )
                cubicTo(
                    x(0.237f), y(0.533f),
                    x(0.234f), y(0.518f),
                    x(0.234f), y(0.502f)
                )
                close()

                // Cutout B: Inner Y-throat triangle between head bottom and diagonal shaft
                moveTo(x(0.234f), y(0.586f))
                cubicTo(
                    x(0.268f), y(0.608f),
                    x(0.312f), y(0.614f),
                    x(0.352f), y(0.606f)
                )
                lineTo(x(0.182f), y(0.778f))
                cubicTo(
                    x(0.205f), y(0.720f),
                    x(0.224f), y(0.654f),
                    x(0.234f), y(0.586f)
                )
                close()
            }
            drawPath(path = racketUpperBPath, color = racketColor)

            // -----------------------------------------------------------------
            // 2. Detached Lower "B" Bowl with crisp diagonal gap beside handle
            // -----------------------------------------------------------------
            val lowerBowlPath = Path().apply {
                // Starts at upper-right waist cut of lower bowl
                moveTo(x(0.568f), y(0.475f))
                // Sweeps outward into the bold lower "B" belly
                cubicTo(
                    x(0.678f), y(0.520f),
                    x(0.728f), y(0.608f),
                    x(0.719f), y(0.712f)
                )
                cubicTo(
                    x(0.710f), y(0.838f),
                    x(0.618f), y(0.954f),
                    x(0.470f), y(0.954f)
                )
                // Flat bottom baseline running left to the 45-degree bevel tip
                lineTo(x(0.158f), y(0.954f))
                // Crisp 45-degree diagonal cut parallel to the racket handle
                lineTo(x(0.252f), y(0.858f))
                // Inner flat bottom edge
                lineTo(x(0.464f), y(0.858f))
                // Inner curve sweeping smoothly back up to the waist
                cubicTo(
                    x(0.564f), y(0.858f),
                    x(0.624f), y(0.790f),
                    x(0.624f), y(0.706f)
                )
                cubicTo(
                    x(0.624f), y(0.634f),
                    x(0.584f), y(0.582f),
                    x(0.517f), y(0.558f)
                )
                close()
            }
            drawPath(path = lowerBowlPath, color = racketColor)

            // -----------------------------------------------------------------
            // 3. Electric Blue (#007BFF) 3-Feather Shuttlecock at Top-Right
            // -----------------------------------------------------------------

            // Rounded dome cork pointing down-left toward the waist of the "B"
            val corkPath = Path().apply {
                moveTo(x(0.637f), y(0.290f))
                lineTo(x(0.715f), y(0.368f))
                lineTo(x(0.692f), y(0.391f))
                cubicTo(
                    x(0.658f), y(0.422f),
                    x(0.606f), y(0.408f),
                    x(0.601f), y(0.360f)
                )
                cubicTo(
                    x(0.598f), y(0.336f),
                    x(0.610f), y(0.314f),
                    x(0.637f), y(0.290f)
                )
                close()
            }
            drawPath(path = corkPath, color = shuttleColor)

            // Feather 1 (Top-left steep feather)
            val feather1 = Path().apply {
                moveTo(x(0.659f), y(0.264f))
                lineTo(x(0.731f), y(0.056f))
                cubicTo(
                    x(0.744f), y(0.018f),
                    x(0.794f), y(0.018f),
                    x(0.805f), y(0.056f)
                )
                cubicTo(
                    x(0.810f), y(0.072f),
                    x(0.805f), y(0.090f),
                    x(0.794f), y(0.106f)
                )
                lineTo(x(0.680f), y(0.283f))
                close()
            }

            // Feather 2 (Center 45-degree primary feather)
            val feather2 = Path().apply {
                moveTo(x(0.692f), y(0.293f))
                lineTo(x(0.822f), y(0.105f))
                cubicTo(
                    x(0.846f), y(0.072f),
                    x(0.896f), y(0.088f),
                    x(0.902f), y(0.128f)
                )
                cubicTo(
                    x(0.905f), y(0.148f),
                    x(0.895f), y(0.168f),
                    x(0.878f), y(0.184f)
                )
                lineTo(x(0.713f), y(0.314f))
                close()
            }

            // Feather 3 (Right-most wide-angle feather)
            val feather3 = Path().apply {
                moveTo(x(0.725f), y(0.326f))
                lineTo(x(0.902f), y(0.194f))
                cubicTo(
                    x(0.934f), y(0.170f),
                    x(0.976f), y(0.196f),
                    x(0.972f), y(0.234f)
                )
                cubicTo(
                    x(0.970f), y(0.252f),
                    x(0.958f), y(0.266f),
                    x(0.936f), y(0.276f)
                )
                lineTo(x(0.742f), y(0.345f))
                close()
            }

            drawPath(path = feather1, color = shuttleColor)
            drawPath(path = feather2, color = shuttleColor)
            drawPath(path = feather3, color = shuttleColor)
        }
    }
}
