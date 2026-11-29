package io.github.collin440.tsebo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private val LineAlphas = floatArrayOf(0.9f, 0.55f, 0.3f)

/** A flowing band of waves and dots that drifts slowly and fades at both edges. */
@Composable
fun PatternBand(
    modifier: Modifier = Modifier,
    color: Color = TseboColors.Teal,
    bandHeight: Dp = 72.dp,
    animate: Boolean = true,
) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(Motion.Slow, easing = Motion.Smooth))
    }

    val drift = rememberInfiniteTransition(label = "pattern-drift")
    val phase by drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 30_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(bandHeight)
            .graphicsLayer {
                alpha = appear.value
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        val currentPhase = if (animate) phase else 0f
        val twoPi = (2 * PI).toFloat()
        val dotSpacing = 26.dp.toPx()

        for (i in LineAlphas.indices) {
            val baseY = size.height * (0.25f + 0.25f * i)
            val amplitude = size.height * 0.11f
            val wavelength = size.width / (2.4f + 0.7f * i)
            val direction = if (i % 2 == 0) 1 else -1
            val shift = twoPi * currentPhase * (i + 1) * direction

            fun yAt(x: Float): Float = baseY + amplitude * sin(twoPi * x / wavelength + shift)

            val path = Path().apply {
                moveTo(0f, yAt(0f))
                var x = 6f
                while (x <= size.width) {
                    lineTo(x, yAt(x))
                    x += 6f
                }
            }
            drawPath(
                path = path,
                color = color.copy(alpha = LineAlphas[i]),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            if (i != 1) {
                var x = dotSpacing / 2
                while (x < size.width) {
                    drawCircle(
                        color = color.copy(alpha = LineAlphas[i]),
                        radius = 2.dp.toPx(),
                        center = Offset(x, yAt(x)),
                    )
                    x += dotSpacing
                }
            }
        }

        // Fade both edges: keep what is under the opaque middle, erase toward the sides.
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.18f to Color.Black,
                0.82f to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
}