package io.github.collin440.tsebo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Mixes the seed, row, column and a salt into one repeatable number. */
private fun lockHash(seed: Int, row: Int, col: Int, salt: Int = 0): Int {
    var h = (seed * 73856093) xor (row * 19349663) xor (col * 83492791) xor (salt * 668265263)
    h = h xor (h ushr 13)
    h *= 1274126177
    h = h xor (h ushr 16)
    return h
}

/** A repeatable number between 0 and 1 for one tile. */
private fun lockUnit(seed: Int, row: Int, col: Int, salt: Int): Float =
    ((lockHash(seed, row, col, salt) ushr 4) and 0xFFFF) / 65535f

/**
 * A strip of dot-and-arc tiles that lock into place as [filled] goes from 0 to 1.
 * Every time [failures] goes up, the strip shakes, scatters and reassembles in 0.8 seconds.
 * It is decoration only: it says nothing about how strong a password is.
 */
@Composable
fun TileLock(
    filled: Float,
    failures: Int,
    modifier: Modifier = Modifier,
    seed: Int = 5,
    color: Color = TseboColors.Teal,
    cell: Dp = 30.dp,
    rows: Int = 2,
    animate: Boolean = true,
) {
    val lockedState = animateFloatAsState(
        targetValue = filled.coerceIn(0f, 1f),
        animationSpec = if (animate) tween<Float>(Motion.Standard) else snap<Float>(),
        label = "tileLockFill",
    )
    val fail = remember { Animatable(0f) }
    LaunchedEffect(failures, animate) {
        if (failures > 0 && animate) {
            fail.snapTo(0f)
            fail.animateTo(1f, tween(durationMillis = 800, easing = LinearEasing))
            fail.snapTo(0f)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = (maxWidth / cell).roundToInt().coerceAtLeast(1)
        val tile = maxWidth / columns
        val total = columns * rows

        // The order in which tiles lock: each tile gets a place in the queue, decided by the seed.
        val rank = remember(seed, columns, rows) {
            val order = (0 until total).sortedBy { lockHash(seed, it / columns, it % columns) }
            IntArray(total).also { places -> order.forEachIndexed { place, index -> places[index] = place } }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(tile * rows)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val s = size.width / columns
            val r = s / 2f
            val box = Size(s, s)
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            val t = fail.value
            val scatter = sin(PI.toFloat() * t)
            val shake = sin(8f * PI.toFloat() * t) * (1f - t) * 6.dp.toPx()
            val lockedCount = lockedState.value * total
            val arcColor = color.copy(alpha = 0.85f * (1f - 0.65f * scatter))
            val dotColor = color.copy(alpha = 0.5f)

            translate(left = shake) {
                for (row in 0 until rows) {
                    for (col in 0 until columns) {
                        val amount = (lockedCount - rank[row * columns + col]).coerceIn(0f, 1f)
                        if (amount <= 0f) continue

                        val dx = (lockUnit(seed, row, col, 1) - 0.5f) * 2f * s * 1.6f * scatter
                        val dy = (lockUnit(seed, row, col, 2) - 0.5f) * 2f * s * 1.6f * scatter
                        val x = col * s + dx
                        val y = row * s + dy
                        val sweep = 90f * amount

                        if ((lockHash(seed, row, col) and 1) == 1) {
                            drawArc(arcColor, 90f, sweep, false, Offset(x + s - r, y - r), box, style = stroke)
                            drawArc(arcColor, 270f, sweep, false, Offset(x - r, y + s - r), box, style = stroke)
                        } else {
                            drawArc(arcColor, 0f, sweep, false, Offset(x - r, y - r), box, style = stroke)
                            drawArc(arcColor, 180f, sweep, false, Offset(x + s - r, y + s - r), box, style = stroke)
                        }
                    }
                }
                for (row in 0..rows) {
                    for (col in 0..columns) {
                        drawCircle(dotColor, radius = 1.8.dp.toPx(), center = Offset(col * s, row * s))
                    }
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