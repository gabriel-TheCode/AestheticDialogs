package com.thecode.aestheticdialogs.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import com.thecode.aestheticdialogs.tokens.AestheticChoreography
import com.thecode.aestheticdialogs.tokens.AestheticMotion
import kotlinx.coroutines.launch

/**
 * Where a part of a dialog falls in its entrance: parts arrive in reading order,
 * one beat apart, instead of as one block.
 */
internal enum class RevealOrder {
    Mark,
    Title,
    Body,
    Actions,
}

/**
 * Fades this element in and lifts it into place once, when it is first attached.
 *
 * Drawn in its own layer, so the entrance never recomposes what it moves. With
 * motion disabled the element is simply there. Do not nest two reveals: their
 * fades multiply.
 *
 * @param order the beat this element arrives on.
 * @param motion the theme's motion tokens: duration, easing, and the switch.
 * @return this modifier, revealing the element on entry.
 */
internal fun Modifier.revealOnEnter(order: RevealOrder, motion: AestheticMotion): Modifier =
    this then RevealElement(order, motion)

private data class RevealElement(
    val order: RevealOrder,
    val motion: AestheticMotion,
) : ModifierNodeElement<RevealNode>() {
    override fun create(): RevealNode = RevealNode(order, motion)

    override fun update(node: RevealNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "revealOnEnter"
        properties["order"] = order
        properties["motion"] = motion
    }
}

private class RevealNode(
    private val order: RevealOrder,
    private val motion: AestheticMotion,
) : Modifier.Node(), LayoutModifierNode {

    private val progress = Animatable(if (motion.enabled) 0f else 1f)

    override fun onAttach() {
        if (progress.value == 1f) return
        coroutineScope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = motion.durationMedium,
                    delayMillis = order.ordinal * AestheticChoreography.revealBeatMillis,
                    easing = motion.easingEnter,
                ),
            )
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val rise = AestheticChoreography.revealRise.toPx()
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val fraction = progress.value
                alpha = fraction
                translationY = (1f - fraction) * rise
            }
        }
    }
}
