package com.thecode.aestheticdialogs.utils

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import com.thecode.aestheticdialogs.foundation.AestheticDialogsTheme
import com.thecode.aestheticdialogs.tokens.AestheticDimens

/**
 * The hairline that outlines a floating surface in a dark scheme.
 *
 * @return the outline in a dark scheme, or `null` in a light one, where the
 *   surface's shadow already separates it from what lies beneath.
 */
@Composable
internal fun darkSurfaceHairline(): BorderStroke? {
    val colors = AestheticDialogsTheme.colors
    return if (colors.isDark) BorderStroke(AestheticDimens.borderWidth, colors.border.subtle) else null
}
