package io.github.collin440.tsebo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val SIGIL_CELLS = 6

/** Turns the stored seed text into one repeatable number. */
private fun sigilNumber(seed: String): Int = seed.fold(17) { acc, c -> acc * 31 + c.code }

/** Decides, from the seed alone, which way the arcs turn in the tile at (row, col). */
private fun sigilTurn(number: Int, row: Int, col: Int): Boolean {
    var h = (number * 73856093) xor (row * 19349663) xor (col * 83492791)
    h = h xor (h ushr 13)
    h *= 1274126177
    h = h xor (h ushr 16)
    return (h and 1) == 1
}

/**
 * A person's avatar: a small mirrored dot-and-arc pattern drawn from their seed.
 * It builds itself tile by tile in about a second. animate = false draws it finished.
 */
@Composable
fun Sigil(
    seed: String,
    modifier: Modifier = Modifier,
    edge: Dp = 56.dp,
    color: Color = TseboColors.Teal,
    animate: Boolean = true,
) {
    val number = remember(seed) { sigilNumber(seed) }
    val reveal = remember(seed) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(seed, animate) {
        if (animate) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(durationMillis = 1000, easing = Motion.Smooth))
        } else {
            reveal.snapTo(1f)
        }
    }

    Canvas(modifier.size(edge)) {
        val s = size.width / SIGIL_CELLS
        val r = s / 2f
        val box = Size(s, s)
        val stroke = Stroke(width = (s * 0.12f).coerceAtLeast(1.dp.toPx()), cap = StrokeCap.Round)
        val line = color.copy(alpha = 0.9f)
        val last = SIGIL_CELLS - 1

        for (row in 0 until SIGIL_CELLS) {
            for (col in 0 until SIGIL_CELLS) {
                val delay = (row + col) / (2f * last) * 0.5f
                val p = ((reveal.value - delay) / 0.5f).coerceIn(0f, 1f)
                if (p <= 0f) continue

                // The right half mirrors the left half, with the arcs turned the other way.
                val mirrored = col >= SIGIL_CELLS / 2
                val sourceCol = if (mirrored) last - col else col
                val turn = sigilTurn(number, row, sourceCol) != mirrored

                val x = col * s
                val y = row * s
                val sweep = 90f * p
                if (turn) {
                    drawArc(line, 90f, sweep, false, Offset(x + s - r, y - r), box, style = stroke)
                    drawArc(line, 270f, sweep, false, Offset(x - r, y + s - r), box, style = stroke)
                } else {
                    drawArc(line, 0f, sweep, false, Offset(x - r, y - r), box, style = stroke)
                    drawArc(line, 180f, sweep, false, Offset(x + s - r, y + s - r), box, style = stroke)
                }
            }
        }

        val dot = color.copy(alpha = 0.9f * reveal.value)
        for (row in 0..SIGIL_CELLS) {
            for (col in 0..SIGIL_CELLS) {
                drawCircle(dot, radius = s * 0.07f, center = Offset(col * s, row * s))
            }
        }
        drawRect(color.copy(alpha = 0.35f * reveal.value), style = Stroke(width = 1.dp.toPx()))
    }
}