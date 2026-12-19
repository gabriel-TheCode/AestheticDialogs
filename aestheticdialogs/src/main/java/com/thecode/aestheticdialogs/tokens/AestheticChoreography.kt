package com.thecode.aestheticdialogs.tokens

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How the parts of a surface move relative to one another, on top of the
 * durations and easing in [AestheticMotion].
 *
 * Internal: [AestheticMotion] is the public contract, and these values only make
 * sense as a set.
 */
internal object AestheticChoreography {
    /**
     * Gap between two consecutive parts of a dialog's entrance. The first part
     * moves with the surface: a wait before it reads as lag, not as order.
     */
    val revealBeatMillis: Int = 30

    /** How far a part rises into place as it fades in. */
    val revealRise: Dp = 8.dp

    /** Wait before a status mark starts drawing: its disc is most of the way in by then. */
    val markDrawDelayMillis: Int = 160

    /** A pen leaves the page quickly and slows into the end of the stroke. */
    val markDrawEasing: Easing = FastOutSlowInEasing

    /** Widest swing of a field shaking off an error: felt, without the copy blurring. */
    val errorShake: Dp = 6.dp
}
