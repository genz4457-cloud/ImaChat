package com.example.features.chat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.SpecialDayKind
import com.example.core.util.SpecialDayResolver
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ChatSpecialDayBanner(
    modifier: Modifier = Modifier,
    onCelebrateClick: (() -> Unit)? = null
) {
    val dayKey = SpecialDayResolver.todayKey()
    val greeting = remember(dayKey) { SpecialDayResolver.resolveToday() } ?: return
    val baseSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    val isCelebration = SpecialDayResolver.isCelebrationEffectDay(greeting.kind)

    val (containerBrush, borderColor, textColor) = when (greeting.kind) {
        SpecialDayKind.NATIONAL -> Triple(
            Brush.horizontalGradient(
                listOf(
                    ErrorRed.copy(alpha = 0.10f).compositeOver(baseSurface),
                    ErrorRed.copy(alpha = 0.08f).compositeOver(baseSurface)
                )
            ),
            ErrorRed.copy(alpha = 0.25f),
            MaterialTheme.colorScheme.onSurface
        )
        SpecialDayKind.MEMORIAL -> Triple(
            Brush.horizontalGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f).compositeOver(baseSurface),
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f).compositeOver(baseSurface)
                )
            ),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        SpecialDayKind.RELIGIOUS -> Triple(
            Brush.horizontalGradient(
                listOf(
                    Turquoise.copy(alpha = 0.12f).compositeOver(baseSurface),
                    Turquoise.copy(alpha = 0.09f).compositeOver(baseSurface)
                )
            ),
            Turquoise.copy(alpha = 0.30f),
            MaterialTheme.colorScheme.onSurface
        )
        SpecialDayKind.NEW_YEAR -> Triple(
            Brush.horizontalGradient(
                listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.18f).compositeOver(baseSurface),
                    Color(0xFFBAE6FD).copy(alpha = 0.22f).compositeOver(baseSurface),
                    PrimaryBlue.copy(alpha = 0.14f).compositeOver(baseSurface)
                )
            ),
            Color(0xFF38BDF8).copy(alpha = 0.50f),
            MaterialTheme.colorScheme.onSurface
        )
        SpecialDayKind.ANNIVERSARY -> Triple(
            Brush.horizontalGradient(
                listOf(
                    PrimaryBlue.copy(alpha = 0.16f).compositeOver(baseSurface),
                    PurpleAccent.copy(alpha = 0.16f).compositeOver(baseSurface),
                    Turquoise.copy(alpha = 0.15f).compositeOver(baseSurface)
                )
            ),
            PurpleAccent.copy(alpha = 0.42f),
            MaterialTheme.colorScheme.onSurface
        )
    }

    val shape = RoundedCornerShape(12.dp)
    val interactiveModifier = if (isCelebration && onCelebrateClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onCelebrateClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.Transparent,
            border = BorderStroke(0.8.dp, borderColor),
            shape = shape,
            modifier = Modifier
                .fillMaxWidth()
                .then(interactiveModifier)
                .testTag("special_day_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(containerBrush),
                contentAlignment = Alignment.Center
            ) {
                if (isCelebration) {
                    val shimmerTransition = rememberInfiniteTransition(label = "special_banner_sparkle")
                    val pulse by shimmerTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.95f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1600, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "sparkle_pulse"
                    )
                    val sparkleTint = if (greeting.kind == SpecialDayKind.NEW_YEAR) Color(0xFF38BDF8) else PurpleAccent
                    val secondarySparkleTint = if (greeting.kind == SpecialDayKind.NEW_YEAR) Color.White else Turquoise
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = sparkleTint.copy(alpha = pulse * 0.50f),
                            radius = 3.dp.toPx(),
                            center = Offset(16.dp.toPx(), size.height * 0.32f)
                        )
                        drawCircle(
                            color = secondarySparkleTint.copy(alpha = (1.2f - pulse).coerceIn(0.25f, 0.85f) * 0.55f),
                            radius = 2.4.dp.toPx(),
                            center = Offset(size.width - 18.dp.toPx(), size.height * 0.68f)
                        )
                        drawCircle(
                            color = PrimaryBlue.copy(alpha = pulse * 0.38f),
                            radius = 2.dp.toPx(),
                            center = Offset(size.width - 34.dp.toPx(), size.height * 0.25f)
                        )
                    }
                }
                Text(
                    text = greeting.message,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = if (isCelebration) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val startYOffset: Float,
    val speedMultiplier: Float,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val phase: Float,
    val baseRotation: Float,
    val spinSpeed: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isCircle: Boolean,
    val colorIndex: Int
)

@Composable
fun SpecialDayConfettiOverlay(
    kind: SpecialDayKind,
    triggerKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0 || !SpecialDayResolver.isCelebrationEffectDay(kind)) return

    val progress = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3200, easing = LinearEasing)
        )
        onFinished()
    }

    val palette = remember(kind) {
        if (kind == SpecialDayKind.NEW_YEAR) {
            listOf(Color.White, Color(0xFFBAE6FD), Color(0xFF38BDF8), PrimaryBlue, Color(0xFFE0F2FE))
        } else {
            listOf(PrimaryBlue, Turquoise, PurpleAccent, WarningAmber, ErrorRed)
        }
    }

    val particles = remember {
        List(42) { idx ->
            ConfettiParticle(
                xFraction = ((idx * 37 + 13) % 96 + 2) / 100f,
                startYOffset = -((idx * 19) % 35) / 100f - 0.04f,
                speedMultiplier = 1.05f + ((idx * 23) % 45) / 100f,
                swayAmplitude = 0.015f + ((idx * 11) % 25) / 1000f,
                swayFrequency = 2f + (idx % 4) * 1.2f,
                phase = (idx * 0.75f),
                baseRotation = (idx * 43) % 360f,
                spinSpeed = 180f + (idx % 5) * 90f,
                widthDp = 5f + (idx % 4) * 1.8f,
                heightDp = 8f + (idx % 3) * 2.5f,
                isCircle = idx % 4 == 0,
                colorIndex = idx % 5
            )
        }
    }

    val t = progress.value
    val fadeAlpha = when {
        t < 0.08f -> (t / 0.08f).coerceIn(0f, 1f)
        t > 0.78f -> ((1f - t) / 0.22f).coerceIn(0f, 1f)
        else -> 1f
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("special_day_confetti_overlay")
    ) {
        particles.forEach { p ->
            val yFraction = p.startYOffset + t * p.speedMultiplier
            if (yFraction in -0.1f..1.05f) {
                val sway = sin((t * p.swayFrequency * 2f * PI + p.phase).toDouble()).toFloat() * p.swayAmplitude
                val cx = ((p.xFraction + sway).coerceIn(0.01f, 0.99f)) * size.width
                val cy = yFraction * size.height
                val color = palette[p.colorIndex].copy(alpha = fadeAlpha * 0.9f)
                val angle = p.baseRotation + t * p.spinSpeed

                if (p.isCircle) {
                    drawCircle(
                        color = color,
                        radius = (p.widthDp * 0.55f).dp.toPx(),
                        center = Offset(cx, cy)
                    )
                } else {
                    val w = p.widthDp.dp.toPx()
                    val h = p.heightDp.dp.toPx()
                    rotate(degrees = angle, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = color,
                            topLeft = Offset(cx - w / 2f, cy - h / 2f),
                            size = Size(w, h)
                        )
                    }
                }
            }
        }
    }
}
