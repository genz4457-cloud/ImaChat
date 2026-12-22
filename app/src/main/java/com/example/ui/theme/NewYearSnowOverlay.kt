package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SnowflakeParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val speedLoops: Int,
    val swayAmplitude: Float,
    val swayCycles: Int,
    val phase: Float,
    val radiusDp: Float,
    val alpha: Float,
    val isCrystal: Boolean
)

/**
 * Understated seasonal snowfall overlay shown on December 30, December 31, January 1, and January 2.
 * Uses gentle depth-layered snowflakes and an optional whisper-soft winter top mist without
 * intercepting touch events or crowding top-bar controls.
 */
@Composable
fun NewYearSnowOverlay(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    showTopMist: Boolean = true,
    intensity: Float = 1f
) {
    val clampedIntensity = intensity.coerceIn(0.4f, 1.2f)
    val flakeCount = (22 * clampedIntensity).toInt().coerceIn(10, 28)

    val flakes = remember(flakeCount) {
        List(flakeCount) { idx ->
            val layer = idx % 3
            SnowflakeParticle(
                xFraction = ((idx * 47 + 13) % 94 + 3) / 100f,
                startYFraction = ((idx * 37 + 9) % 100) / 100f,
                speedLoops = when (layer) {
                    0 -> 1
                    1 -> 2
                    else -> 3
                },
                swayAmplitude = 0.009f + (idx % 4) * 0.0035f,
                swayCycles = 1 + (idx % 2),
                phase = idx * 0.85f,
                radiusDp = when (layer) {
                    0 -> 1.5f + (idx % 2) * 0.3f
                    1 -> 2.1f + (idx % 3) * 0.35f
                    else -> 2.9f + (idx % 2) * 0.45f
                },
                alpha = when (layer) {
                    0 -> 0.28f
                    1 -> 0.44f
                    else -> 0.60f
                },
                isCrystal = layer == 2 && idx % 3 == 0
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "new_year_snowfall")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 32_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowfall_cycle"
    )

    val haloColor = if (darkTheme) Color(0xFFD1FAE5) else Color(0xFF94A3B8)
    val coreColor = if (darkTheme) Color.White else Color(0xFFF8FAFC)
    val crystalStrokeColor = if (darkTheme) Color.White else Color(0xFF64748B)
    val mistColor = if (darkTheme) {
        Color(0xFF34D399).copy(alpha = 0.08f)
    } else {
        Color(0xFF146C43).copy(alpha = 0.06f)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("new_year_snow_overlay")
    ) {
        if (showTopMist) {
            val mistHeight = 46.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(mistColor, Color.Transparent),
                    startY = 0f,
                    endY = mistHeight
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, mistHeight)
            )
        }

        flakes.forEach { flake ->
            val rawY = (flake.startYFraction + cycle * flake.speedLoops) % 1.0f
            val cy = (rawY * 1.12f - 0.06f) * size.height
            val sway = sin(cycle * flake.swayCycles * 2f * PI + flake.phase).toFloat() * flake.swayAmplitude
            val cx = (flake.xFraction + sway).coerceIn(0.015f, 0.985f) * size.width
            val r = flake.radiusDp.dp.toPx()
            val a = (flake.alpha * clampedIntensity).coerceIn(0.15f, 0.72f)

            if (flake.isCrystal) {
                val stroke = 0.95.dp.toPx()
                val branchColor = crystalStrokeColor.copy(alpha = a * (if (darkTheme) 0.62f else 0.42f))
                for (arm in 0 until 3) {
                    val angle = arm * (PI / 3.0) + cycle * PI * 0.45 + flake.phase * 0.25
                    val dx = (cos(angle) * r * 1.28f).toFloat()
                    val dy = (sin(angle) * r * 1.28f).toFloat()
                    drawLine(
                        color = branchColor,
                        start = Offset(cx - dx, cy - dy),
                        end = Offset(cx + dx, cy + dy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = coreColor.copy(alpha = a),
                    radius = r * 0.36f,
                    center = Offset(cx, cy)
                )
            } else {
                drawCircle(
                    color = haloColor.copy(alpha = a * (if (darkTheme) 0.24f else 0.34f)),
                    radius = r * 1.45f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = coreColor.copy(alpha = a),
                    radius = r * 0.78f,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}
