package io.github.collin440.tsebo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt

/** Share of one tile cycle spent shrinking the old arcs (and again growing the new ones). */
private const val RETRACT = 0.08f

/** Mixes the seed, row and column into one repeatable number. No random generator needed. */
private fun tileHash(seed: Int, row: Int, col: Int): Int {
    var h = (seed * 73856093) xor (row * 19349663) xor (col * 83492791)
    h = h xor (h ushr 13)
    h *= 1274126177
    h = h xor (h ushr 16)
    return h
}

/**
 * A Lusona-inspired field: dots on a grid with curves winding around them.
 * The same seed always draws the same starting pattern. The curves grow in from the left,
 * then individual tiles slowly flip to the other orientation, a few at a time.
 */
@Composable
fun SonaGrid(
    modifier: Modifier = Modifier,
    seed: Int = 7,
    color: Color = TseboColors.Teal,
    cell: Dp = 30.dp,
    rows: Int = 3,
    animate: Boolean = true,
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(seed) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(durationMillis = 2600, easing = Motion.Smooth))
    }

    // Seconds since this grid appeared. Only read while drawing, so the screen is not recomposed.
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var start = -1L
        while (true) {
            withFrameNanos { now ->
                if (start < 0) start = now
                clock.floatValue = (now - start) / 1_000_000_000f
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = (maxWidth / cell).roundToInt().coerceAtLeast(1)
        val tile = maxWidth / columns

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(tile * rows)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val time = clock.floatValue
            val s = size.width / columns
            val r = s / 2f
            val arcBox = Size(s, s)
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            val lineColor = color.copy(alpha = 0.85f)

            for (row in 0 until rows) {
                for (col in 0 until columns) {
                    val delay = col.toFloat() / columns * 0.6f
                    val p = ((reveal.value - delay) / 0.4f).coerceIn(0f, 1f)
                    if (p <= 0f) continue

                    val h = tileHash(seed, row, col)
                    val base = (h and 1) == 1
                    var turn = base
                    var amount = 1f

                    if (animate) {
                        val period = 18f + ((h ushr 3) and 15)
                        val offset = ((h ushr 8) and 1023) / 1023f * period
                        val cycles = (time + offset) / period
                        val index = floor(cycles).toInt()
                        val f = cycles - index
                        val odd = index % 2 == 1
                        when {
                            f < RETRACT -> {
                                turn = base xor !odd
                                amount = 1f - f / RETRACT
                            }
                            f < RETRACT * 2 -> {
                                turn = base xor odd
                                amount = (f - RETRACT) / RETRACT
                            }
                            else -> turn = base xor odd
                        }
                    }

                    val x = col * s
                    val y = row * s
                    val sweep = 90f * minOf(p, amount)
                    if (turn) {
                        // Arcs around the top-right and bottom-left corners.
                        drawArc(lineColor, 90f, sweep, false, Offset(x + s - r, y - r), arcBox, style = stroke)
                        drawArc(lineColor, 270f, sweep, false, Offset(x - r, y + s - r), arcBox, style = stroke)
                    } else {
                        // Arcs around the top-left and bottom-right corners.
                        drawArc(lineColor, 0f, sweep, false, Offset(x - r, y - r), arcBox, style = stroke)
                        drawArc(lineColor, 180f, sweep, false, Offset(x + s - r, y + s - r), arcBox, style = stroke)
                    }
                }
            }

            val dotColor = color.copy(alpha = 0.9f * reveal.value)
            for (row in 0..rows) {
                for (col in 0..columns) {
                    drawCircle(dotColor, radius = 1.8.dp.toPx(), center = Offset(col * s, row * s))
                }
            }

            // Fade both edges into the background.
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.15f to Color.Black,
                    0.85f to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }
}