package io.github.collin440.tsebo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.sin

private const val DOTS = 36
private const val CELLS_WIDE = 12f
private const val CELLS_HIGH = 3f

private enum class GridShape { Neutral, Rows, Blocks, Nodes, Scatter }

private fun shapeOf(lens: String?): GridShape = when (lens) {
    "student" -> GridShape.Rows
    "builder" -> GridShape.Blocks
    "engineer" -> GridShape.Nodes
    "research" -> GridShape.Scatter
    else -> GridShape.Neutral
}

/** A repeatable number between 0 and 1 for one dot. */
private fun unit(i: Int, salt: Int): Float {
    var h = (i * 73856093) xor (salt * 19349663)
    h = h xor (h ushr 13)
    h *= 1274126177
    h = h xor (h ushr 16)
    return ((h ushr 4) and 0xFFFF) / 65535f
}

private val BlockOffsets = floatArrayOf(0.35f, -0.25f, 0.25f, -0.35f)

/** Where each of the 36 dots sits, in cells: the canvas is 12 cells wide and 3 cells high. */
private fun layout(shape: GridShape): List<Offset> = List(DOTS) { i ->
    when (shape) {
        GridShape.Neutral, GridShape.Rows -> Offset((i % 12) + 0.5f, (i / 12) + 0.5f)
        GridShape.Blocks -> {
            val block = i / 9
            val k = i % 9
            Offset(
                1.5f + 3f * block + ((k % 3) - 1) * 0.7f,
                1.5f + BlockOffsets[block] + ((k / 3) - 1) * 0.7f,
            )
        }
        GridShape.Nodes -> Offset((i + 0.5f) / 3f, 1.5f + 0.9f * sin(i * 0.75f))
        GridShape.Scatter -> Offset(0.3f + 11.4f * unit(i, 1), 0.3f + 2.4f * unit(i, 2))
    }
}

private fun mix(from: List<Offset>, to: List<Offset>, t: Float): List<Offset> =
    List(DOTS) { lerp(from[it], to[it], t) }

/** The lines or outlines that belong to one shape, drawn at the given strength. */
private fun DrawScope.decorate(shape: GridShape, p: List<Offset>, u: Float, color: Color, alpha: Float) {
    if (alpha <= 0.01f) return
    val line = color.copy(alpha = 0.55f * alpha)
    val width = 1.2.dp.toPx()
    fun link(a: Int, b: Int) = drawLine(line, p[a] * u, p[b] * u, strokeWidth = width)
    when (shape) {
        GridShape.Rows -> for (i in 0 until DOTS) if (i % 12 != 11) link(i, i + 1)
        GridShape.Nodes -> {
            for (i in 0 until DOTS - 1) link(i, i + 1)
            for (i in 0 until DOTS - 4 step 4) link(i, i + 4)
        }
        GridShape.Blocks -> for (b in 0 until 4) {
            val ids = (b * 9) until (b * 9 + 9)
            val left = ids.minOf { p[it].x } - 0.35f
            val top = ids.minOf { p[it].y } - 0.35f
            val right = ids.maxOf { p[it].x } + 0.35f
            val bottom = ids.maxOf { p[it].y } + 0.35f
            drawRect(
                color = line,
                topLeft = Offset(left * u, top * u),
                size = Size((right - left) * u, (bottom - top) * u),
                style = Stroke(width),
            )
        }
        GridShape.Neutral, GridShape.Scatter -> Unit
    }
}

/**
 * A field of dots that takes the shape of a lens. When [lens] changes, every dot glides to its
 * new place in 0.9 seconds. [animate] = false jumps straight to the new shape.
 */
@Composable
fun LensGrid(
    lens: String?,
    modifier: Modifier = Modifier,
    color: Color = TseboColors.Teal,
    animate: Boolean = true,
) {
    val target = shapeOf(lens)
    var fromShape by remember { mutableStateOf(target) }
    var toShape by remember { mutableStateOf(target) }
    var fromPositions by remember { mutableStateOf(layout(target)) }
    val progress = remember { Animatable(1f) }
    val toPositions = remember(toShape) { layout(toShape) }

    LaunchedEffect(target) {
        if (target == toShape) return@LaunchedEffect
        // Start from where the dots are right now, even if the last move was not finished.
        fromPositions = mix(fromPositions, toPositions, progress.value)
        fromShape = toShape
        toShape = target
        progress.snapTo(0f)
        if (animate) {
            progress.animateTo(1f, tween(durationMillis = 900, easing = Motion.Smooth))
        } else {
            progress.snapTo(1f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(CELLS_WIDE / CELLS_HIGH)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val u = size.width / CELLS_WIDE
        val t = progress.value
        val pos = mix(fromPositions, toPositions, t)

        decorate(fromShape, pos, u, color, 1f - t)
        decorate(toShape, pos, u, color, t)

        val dot = color.copy(alpha = 0.9f)
        pos.forEach { drawCircle(dot, radius = 2.2.dp.toPx(), center = it * u) }

        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.1f to Color.Black,
                0.9f to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
}