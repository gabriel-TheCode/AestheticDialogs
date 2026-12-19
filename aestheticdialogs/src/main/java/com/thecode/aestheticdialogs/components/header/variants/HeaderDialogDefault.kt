package com.thecode.aestheticdialogs.components.header.variants

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.thecode.aestheticdialogs.components.header.models.HeaderDialogUiModel
import com.thecode.aestheticdialogs.components.header.primitives.HeaderPrimitive
import com.thecode.aestheticdialogs.foundation.AestheticDialogsTheme
import com.thecode.aestheticdialogs.tokens.AestheticPalette
import com.thecode.aestheticdialogs.variants.actionColors
import com.thecode.aestheticdialogs.variants.toneGradient

/** The header layout: band, title, message, up to two actions. */
@Composable
internal fun HeaderDialogDefault(
    uiModel: HeaderDialogUiModel.Default,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    band: @Composable (BoxScope.() -> Unit)? = null,
) {
    val colors = AestheticDialogsTheme.colors
    val tone = uiModel.tone
    // A loading action disables the rest of the dialog, dismiss gestures included.
    val busy = uiModel.primaryAction.loading
    val primary = actionColors(uiModel.primaryAction.emphasis, tone, uiModel.primaryAction.enabled)
    val secondary = uiModel.secondaryAction?.let { actionColors(it.emphasis, tone, it.enabled) }

    HeaderPrimitive(
        title = uiModel.title,
        message = uiModel.message,
        primaryLabel = uiModel.primaryAction.label,
        primaryContainerColor = primary.container,
        primaryContentColor = primary.content,
        onPrimaryClick = onPrimaryAction,
        onDismissRequest = onDismiss,
        dismissOnBackPress = uiModel.dismissBehavior.dismissOnBackPress && !busy,
        dismissOnClickOutside = uiModel.dismissBehavior.dismissOnClickOutside && !busy,
        modifier = modifier,
        bandBrush = if (band == null) toneGradient(tone) else null,
        // The disc under the glyph is the scrim colour, dark in both shipped
        // schemes, so the glyph is light in both — `content.inverse` would flip
        // with the theme and disappear into it.
        bandContentColor = AestheticPalette.White,
        bandScrimColor = colors.surface.scrim,
        bandLineColor = if (band == null) AestheticPalette.White else Color.Unspecified,
        showCloseButton = uiModel.showCloseButton,
        primaryEnabled = uiModel.primaryAction.enabled,
        primaryLoading = busy,
        secondaryLabel = uiModel.secondaryAction?.label,
        secondaryEnabled = uiModel.secondaryAction?.enabled ?: true,
        secondaryContainerColor = secondary?.container ?: primary.container,
        secondaryContentColor = secondary?.content ?: primary.content,
        secondaryBorder = secondary?.border,
        onSecondaryClick = onSecondaryAction,
        band = band,
    )
}
