package com.thecode.aestheticdialogs.utils

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * Hairlines along the top and bottom edges of a scrolling region, each drawn only
 * while there is content beyond that edge.
 *
 * Without them a line cut off above the actions reads as the end of the text.
 * Place it outside the scroll modifier, so the lines stay put while content moves.
 *
 * @param state the scroll state of the region.
 * @param color the hairline colour.
 * @param thickness the hairline thickness.
 * @return this modifier, drawing the hairlines over the region.
 */
internal fun Modifier.scrollEdgeHairlines(
    state: ScrollableState,
    color: Color,
    thickness: Dp,
): Modifier = drawWithContent {
    drawContent()
    val stroke = thickness.toPx()
    if (state.canScrollBackward) {
        drawRect(color = color, size = Size(size.width, stroke))
    }
    if (state.canScrollForward) {
        drawRect(color = color, topLeft = Offset(0f, size.height - stroke), size = Size(size.width, stroke))
    }
}
