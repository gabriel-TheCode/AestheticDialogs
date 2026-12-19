package com.thecode.aestheticdialogs.components.header.primitives

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import com.thecode.aestheticdialogs.foundation.AestheticDialogsTheme
import com.thecode.aestheticdialogs.tokens.AestheticChoreography
import com.thecode.aestheticdialogs.tokens.AestheticDimens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * A family of thin lines flowing across a header band, fanning out towards the
 * end edge.
 *
 * Drawn once, start edge first, as the dialog opens, then still: a band that
 * keeps moving competes with the copy below it. With motion disabled the lines
 * are simply there.
 *
 * @param color the line colour; each line takes a fraction of its alpha.
 * @param modifier sized by the caller, usually to the band.
 */
@Composable
internal fun BandLinesPrimitive(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val motion = AestheticDialogsTheme.motion
    val drawn = remember { Animatable(if (motion.enabled) 0f else 1f) }
    LaunchedEffect(drawn) {
        drawn.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motion.durationSlow * BAND_DRAW_SPAN,
                easing = AestheticChoreography.markDrawEasing,
            ),
        )
    }

    Spacer(
        modifier = modifier.drawWithCache {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val lines = List(LINE_COUNT) { index -> flowLine(index, size.width, size.height, rtl) }
            val measures = lines.map { line -> PathMeasure().apply { setPath(line, false) } }
            val partial = Path()
            val stroke = Stroke(width = AestheticDimens.borderWidth.toPx())

            onDrawBehind {
                val progress = drawn.value
                lines.forEachIndexed { index, line ->
                    val lineColor = color.copy(alpha = color.alpha * lineAlpha(index))
                    // Each line starts a little after the one above it and they all
                    // finish together, so the family reads as one gesture.
                    val start = index * LINE_STAGGER
                    val share = ((progress - start) / (1f - start)).coerceIn(0f, 1f)
                    when {
                        share >= 1f -> drawPath(line, lineColor, style = stroke)
                        share > 0f -> {
                            val measure = measures[index]
                            partial.reset()
                            measure.getSegment(0f, measure.length * share, partial, true)
                            drawPath(partial, lineColor, style = stroke)
                        }
                    }
                }
            }
        },
    )
}

/** One gentle wave across the band, sampled finely enough that a 1dp stroke reads as a curve. */
private fun flowLine(index: Int, width: Float, height: Float, rtl: Boolean): Path {
    val t = index / (LINE_COUNT - 1f)
    val base = BAND_TOP + (BAND_BOTTOM - BAND_TOP) * t
    val amplitude = WAVE_AMPLITUDE * (1f - abs(2f * t - 1f) * 0.4f)
    val phase = t * PHASE_DRIFT
    return Path().apply {
        for (step in 0..SAMPLES) {
            val along = step / SAMPLES.toFloat()
            val spread = FAN_START + (1f - FAN_START) * along
            val y = 0.5f + (base - 0.5f) * spread + amplitude * sin(2f * PI.toFloat() * WAVE_COUNT * along + phase)
            val x = if (rtl) 1f - along else along
            val px = -OVERSHOOT * width + x * width * (1f + 2f * OVERSHOOT)
            if (step == 0) moveTo(px, y * height) else lineTo(px, y * height)
        }
    }
}

/** The middle of the family is brightest; the outer lines fade towards the band's edges. */
private fun lineAlpha(index: Int): Float {
    val t = index / (LINE_COUNT - 1f)
    return EDGE_ALPHA + (CENTRE_ALPHA - EDGE_ALPHA) * (1f - abs(2f * t - 1f))
}

private const val LINE_COUNT = 7
private const val SAMPLES = 64
private const val BAND_TOP = 0.18f
private const val BAND_BOTTOM = 0.86f
private const val FAN_START = 0.45f
private const val WAVE_AMPLITUDE = 0.11f
private const val WAVE_COUNT = 0.85f
private const val PHASE_DRIFT = 1.4f
private const val OVERSHOOT = 0.04f
private const val EDGE_ALPHA = 0.12f
private const val CENTRE_ALPHA = 0.32f
private const val LINE_STAGGER = 0.05f

/** The lines take two slow beats: long enough to be seen drawing, short of a show. */
private const val BAND_DRAW_SPAN = 2
