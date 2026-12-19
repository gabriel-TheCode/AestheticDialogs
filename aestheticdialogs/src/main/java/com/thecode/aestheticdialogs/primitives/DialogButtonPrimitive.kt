package com.thecode.aestheticdialogs.primitives

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.thecode.aestheticdialogs.R
import com.thecode.aestheticdialogs.foundation.AestheticDialogsTheme
import com.thecode.aestheticdialogs.tokens.AestheticDimens
import com.thecode.aestheticdialogs.tokens.AestheticSpacing
import com.thecode.aestheticdialogs.utils.RevealOrder
import com.thecode.aestheticdialogs.utils.revealOnEnter

/**
 * One button in a dialog action row.
 *
 * Raw parameters only: the primitive is told which colours to paint and never
 * asks what the button means. Emphasis, tone and destructiveness are resolved by
 * the variant layer in `DialogActionStyling`.
 */
@Composable
internal fun DialogButtonPrimitive(
    label: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    border: BorderStroke? = null,
) {
    val interactive = enabled && !loading
    val loadingDescription = stringResource(R.string.aesthetic_dialogs_loading)
    val motion = AestheticDialogsTheme.motion
    // A confirm button that becomes available as the user types eases into it,
    // which is what tells them their input was the missing piece.
    val container by animateColorAsState(containerColor, motion.enterSpec(), label = "container")
    val content by animateColorAsState(contentColor, motion.enterSpec(), label = "content")
    // The label leaves before the spinner arrives, and comes back the same way: the
    // two never share the button.
    val arriveAfterExit = tween<Float>(
        durationMillis = if (motion.enabled) motion.durationMedium else 0,
        delayMillis = if (motion.enabled) motion.durationFast else 0,
        easing = motion.easingEnter,
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (loading) 0f else 1f,
        animationSpec = if (loading) motion.exitSpec() else arriveAfterExit,
        label = "label",
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .semantics {
                if (loading) stateDescription = loadingDescription
            }
            .defaultMinSize(
                minWidth = AestheticDimens.buttonMinWidth,
                minHeight = AestheticDimens.buttonHeight,
            ),
        enabled = interactive,
        shape = shape,
        color = container,
        contentColor = content,
        border = border,
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = AestheticSpacing.xl,
                vertical = AestheticSpacing.md,
            ),
            contentAlignment = Alignment.Center,
        ) {
            // The label stays in the tree while loading, faded out, so the button
            // keeps its width and the row does not move under the user's finger.
            Text(
                text = label,
                style = AestheticDialogsTheme.typography.action,
                color = content,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = labelAlpha },
            )
            AnimatedVisibility(
                visible = loading,
                enter = fadeIn(arriveAfterExit),
                exit = fadeOut(motion.exitSpec()),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(AestheticDimens.progressIndicatorSize),
                    color = content,
                    strokeWidth = AestheticDimens.progressIndicatorStroke,
                )
            }
        }
    }
}

/**
 * The action row.
 *
 * Side by side in equal halves while every label fits its half on one line;
 * stacked at full width, primary on top, as soon as one would wrap. A label
 * broken across lines inside a pill reads as two buttons, and large font sizes
 * and long translations reach that point first.
 *
 * Children come in row order, the primary last.
 */
@Composable
internal fun DialogActionsPrimitive(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier
            .revealOnEnter(RevealOrder.Actions, AestheticDialogsTheme.motion)
            .padding(
                PaddingValues(
                    start = AestheticSpacing.xxl,
                    end = AestheticSpacing.xxl,
                    top = AestheticSpacing.sm,
                    bottom = AestheticSpacing.xxl,
                ),
            ),
    ) { measurables, constraints ->
        if (measurables.isEmpty()) return@Layout layout(0, 0) {}

        val width = constraints.maxWidth
        val rowGap = AestheticSpacing.md.roundToPx()
        val share = (width - rowGap * (measurables.size - 1)) / measurables.size
        val sideBySide = measurables.all { it.maxIntrinsicWidth(constraints.maxHeight) <= share }

        if (sideBySide) {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(share)) }
            val height = placeables.maxOf { it.height }
            layout(width, height) {
                placeables.forEachIndexed { index, placeable ->
                    placeable.placeRelative(index * (share + rowGap), (height - placeable.height) / 2)
                }
            }
        } else {
            val stackGap = AestheticSpacing.sm.roundToPx()
            // Material stacks the confirming action above the one that backs out.
            val placeables = measurables.asReversed().map { it.measure(Constraints.fixedWidth(width)) }
            val height = placeables.sumOf { it.height } + stackGap * (placeables.size - 1)
            layout(width, height) {
                var y = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(0, y)
                    y += placeable.height + stackGap
                }
            }
        }
    }
}
