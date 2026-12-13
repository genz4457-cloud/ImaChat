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
    val isCrystal: Boolean,
    val layer: Int
)

/**
 * Ambient falling-snow overlay shown on January 1st for the New Year Snow Theme.
 * Uses a non-interactive Canvas so all touch events pass straight through to app UI.
 */
@Composable
fun NewYearSnowOverlay(
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val flakes = remember {
        List(44) { idx ->
            val layer = idx % 3 // 0 = far/slow, 1 = mid, 2 = near/crystal
            SnowflakeParticle(
                xFraction = ((idx * 41 + 17) % 98 + 1) / 100f,
                startYFraction = ((idx * 29 + 7) % 100) / 100f,
                speedLoops = when (layer) {
                    0 -> 1
                    1 -> 2
                    else -> 3
                },
                swayAmplitude = 0.012f + (idx % 5) * 0.005f,
                swayCycles = 1 + (idx % 2),
                phase = idx * 0.85f,
                radiusDp = when (layer) {
                    0 -> 1.7f + (idx % 2) * 0.4f
                    1 -> 2.5f + (idx % 3) * 0.5f
                    else -> 3.6f + (idx % 3) * 0.6f
                },
                alpha = when (layer) {
                    0 -> 0.40f
                    1 -> 0.58f
                    else -> 0.78f
                },
                isCrystal = layer == 2 && idx % 2 == 0,
                layer = layer
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "new_year_snowfall")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowfall_cycle"
    )

    val haloColor = if (darkTheme) Color(0xFFBAE6FD) else Color(0xFF7DD3FC)
    val crystalStrokeColor = if (darkTheme) Color.White else Color(0xFF0284C7)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("new_year_snow_overlay")
    ) {
        flakes.forEach { flake ->
            val rawY = (flake.startYFraction + cycle * flake.speedLoops) % 1.0f
            val cy = (rawY * 1.10f - 0.05f) * size.height
            val sway = sin((cycle * flake.swayCycles * 2f * PI + flake.phase).toDouble()).toFloat() * flake.swayAmplitude
            val cx = ((flake.xFraction + sway).coerceIn(0.01f, 0.99f)) * size.width
            val r = flake.radiusDp.dp.toPx()

            if (flake.isCrystal) {
                val stroke = 1.15.dp.toPx()
                val branchColor = crystalStrokeColor.copy(alpha = flake.alpha * (if (darkTheme) 0.72f else 0.45f))
                for (arm in 0 until 3) {
                    val angle = arm * (PI / 3.0) + cycle * PI * 0.5 + flake.phase * 0.2
                    val dx = (cos(angle) * r * 1.35f).toFloat()
                    val dy = (sin(angle) * r * 1.35f).toFloat()
                    drawLine(
                        color = branchColor,
                        start = Offset(cx - dx, cy - dy),
                        end = Offset(cx + dx, cy + dy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = flake.alpha),
                    radius = r * 0.42f,
                    center = Offset(cx, cy)
                )
            } else {
                drawCircle(
                    color = haloColor.copy(alpha = flake.alpha * (if (darkTheme) 0.35f else 0.42f)),
                    radius = r * 1.45f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = flake.alpha),
                    radius = r * 0.85f,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}
