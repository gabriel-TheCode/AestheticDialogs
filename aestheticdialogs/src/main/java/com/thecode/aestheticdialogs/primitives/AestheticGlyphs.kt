package com.thecode.aestheticdialogs.primitives

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.thecode.aestheticdialogs.foundation.AestheticDialogsTheme
import com.thecode.aestheticdialogs.foundation.DialogTone
import kotlin.math.hypot

/**
 * The marks AestheticDialogs draws itself.
 *
 * Every glyph is geometry on a unit square, scaled at draw time, so the library
 * ships no icon dependency and no drawable resources: consumers do not inherit a
 * few thousand vectors for the four marks a dialog needs, and the marks scale to
 * any size without a density bucket.
 *
 * Callers who want a different icon pass an `ImageVector` through the
 * component's UI model; those are rendered with the platform `Icon`.
 */
internal enum class GlyphMark {
    Check,
    Cross,
    Exclamation,
    Info,
    Search,
    Close,
    Reveal,
    Conceal,
    ;

    internal companion object {
        fun forTone(tone: DialogTone): GlyphMark = when (tone) {
            DialogTone.Success -> Check
            DialogTone.Error -> Cross
            DialogTone.Warning -> Exclamation
            DialogTone.Info -> Info
            DialogTone.Neutral -> Info
        }
    }
}

/**
 * Draws [mark] centred in a [size] box, in [color].
 *
 * Purely visual: it carries no semantics of its own. Callers that need the mark
 * to be announced attach a `contentDescription` to their own node.
 *
 * Switching between [GlyphMark.Reveal] and [GlyphMark.Conceal] draws the slash on
 * or takes it back, so the toggle reads as one eye changing state.
 */
@Composable
internal fun AestheticGlyph(
    mark: GlyphMark,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    strokeFraction: Float = DEFAULT_STROKE_FRACTION,
    /** How much of the mark is drawn, 0 to 1. Read while drawing, so animating it never recomposes. */
    progress: () -> Float = FULLY_DRAWN,
) {
    val eye = mark == GlyphMark.Reveal || mark == GlyphMark.Conceal
    val motion = AestheticDialogsTheme.motion
    val slash = if (eye) {
        val slashed = mark == GlyphMark.Conceal
        animateFloatAsState(
            targetValue = if (slashed) 1f else 0f,
            // Taken back on the exit curve: a decelerating tail leaves the last of
            // the stroke hanging on the eye.
            animationSpec = if (slashed) motion.enterSpec() else motion.exitSpec(),
            label = "slash",
        )
    } else {
        null
    }

    Canvas(modifier = modifier.size(size)) {
        drawGlyph(
            mark = if (eye) GlyphMark.Conceal else mark,
            color = color,
            strokeFraction = strokeFraction,
            progress = slash?.value ?: progress(),
        )
    }
}

private const val DEFAULT_STROKE_FRACTION = 0.10f
private val FULLY_DRAWN: () -> Float = { 1f }

/**
 * Paints [mark] into [bounds].
 *
 * The line marks are drawn by a pen moving at constant speed along their
 * strokes, in writing order, so [progress] traces them the way a hand would.
 * On the eye it draws the slash alone; the search mark is always whole.
 */
internal fun DrawScope.drawGlyph(
    mark: GlyphMark,
    color: Color,
    strokeFraction: Float = DEFAULT_STROKE_FRACTION,
    bounds: Size = size,
    topLeft: Offset = Offset.Zero,
    progress: Float = 1f,
) {
    val extent = minOf(bounds.width, bounds.height)
    val stroke = Stroke(width = extent * strokeFraction, cap = StrokeCap.Round)

    fun point(x: Float, y: Float) = Offset(
        x = topLeft.x + bounds.width * x,
        y = topLeft.y + bounds.height * y,
    )

    fun pen(strokes: List<FloatArray>, drawn: Float) {
        var budget = drawn.coerceIn(0f, 1f) * penLength(strokes)
        for (path in strokes) {
            if (path.size == 2) {
                val share = (budget / DOT_LENGTH).coerceIn(0f, 1f)
                budget -= DOT_LENGTH
                if (share <= 0f) return
                drawCircle(color = color, radius = stroke.width / 2f * share, center = point(path[0], path[1]))
                continue
            }
            for (index in 0 until path.size / 2 - 1) {
                val from = point(path[index * 2], path[index * 2 + 1])
                val to = point(path[index * 2 + 2], path[index * 2 + 3])
                val length = segmentLength(path, index)
                val share = (budget / length).coerceIn(0f, 1f)
                budget -= length
                if (share <= 0f) return
                val end = lerp(from, to, share)
                // A stroke shorter than its own width is only its round cap: a stray dot.
                // It darkens as it lengthens, so the pen touches down and lifts off cleanly.
                val touch = if (index == 0) ((end - from).getDistance() / stroke.width).coerceAtMost(1f) else 1f
                drawLine(
                    color = color,
                    start = from,
                    end = end,
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round,
                    alpha = touch,
                )
            }
        }
    }

    when (mark) {
        GlyphMark.Check -> pen(CHECK, progress)
        GlyphMark.Cross, GlyphMark.Close -> pen(CROSS, progress)
        GlyphMark.Exclamation -> pen(EXCLAMATION, progress)
        GlyphMark.Info -> pen(INFO, progress)

        GlyphMark.Reveal, GlyphMark.Conceal -> {
            // An eye: a lens of two curves around a solid iris. A ring alone reads
            // as a target or a radio button.
            val corner = point(0.12f, 0.5f)
            val opposite = point(0.88f, 0.5f)
            val upper = point(0.5f, 0.16f)
            val lower = point(0.5f, 0.84f)
            val lens = Path().apply {
                moveTo(corner.x, corner.y)
                quadraticTo(upper.x, upper.y, opposite.x, opposite.y)
                quadraticTo(lower.x, lower.y, corner.x, corner.y)
                close()
            }
            drawPath(path = lens, color = color, style = Stroke(stroke.width, join = StrokeJoin.Round))
            drawCircle(color = color, radius = extent * 0.12f, center = point(0.5f, 0.5f))
            if (mark == GlyphMark.Conceal) pen(SLASH, progress)
        }

        GlyphMark.Search -> {
            drawCircle(
                color = color,
                radius = extent * 0.23f,
                center = point(0.44f, 0.44f),
                style = stroke,
            )
            line(point(0.62f, 0.62f), point(0.79f, 0.79f), color, stroke.width)
        }
    }
}

private fun DrawScope.line(start: Offset, end: Offset, color: Color, width: Float) {
    drawLine(color = color, start = start, end = end, strokeWidth = width, cap = StrokeCap.Round)
}

// Strokes on the unit square: a polyline is x, y pairs in drawing order; a lone
// pair is a dot, which the pen sets down at the end of its share.
private val CHECK = listOf(floatArrayOf(0.24f, 0.53f, 0.43f, 0.71f, 0.77f, 0.31f))
private val CROSS = listOf(floatArrayOf(0.29f, 0.29f, 0.71f, 0.71f), floatArrayOf(0.71f, 0.29f, 0.29f, 0.71f))
private val EXCLAMATION = listOf(floatArrayOf(0.5f, 0.24f, 0.5f, 0.60f), floatArrayOf(0.5f, 0.76f))
private val INFO = listOf(floatArrayOf(0.5f, 0.42f, 0.5f, 0.76f), floatArrayOf(0.5f, 0.26f))
private val SLASH = listOf(floatArrayOf(0.2f, 0.2f, 0.8f, 0.8f))

/** The time a dot takes, expressed as the stroke length the pen would cover meanwhile. */
private const val DOT_LENGTH = 0.12f

private fun segmentLength(path: FloatArray, index: Int): Float =
    hypot(path[index * 2 + 2] - path[index * 2], path[index * 2 + 3] - path[index * 2 + 1])

private fun penLength(strokes: List<FloatArray>): Float = strokes.sumOf { path ->
    if (path.size == 2) {
        DOT_LENGTH.toDouble()
    } else {
        (0 until path.size / 2 - 1).sumOf { segmentLength(path, it).toDouble() }
    }
}.toFloat()
