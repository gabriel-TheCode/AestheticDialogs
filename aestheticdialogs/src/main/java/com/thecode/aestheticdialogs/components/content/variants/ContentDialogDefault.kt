package com.thecode.aestheticdialogs.components.content.variants

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.thecode.aestheticdialogs.components.content.models.ContentDialogUiModel
import com.thecode.aestheticdialogs.components.content.primitives.ContentPrimitive
import com.thecode.aestheticdialogs.variants.actionColors

/** Header, caller-owned content, action row. */
@Composable
internal fun ContentDialogDefault(
    uiModel: ContentDialogUiModel.Default,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val primary = uiModel.primaryAction?.let { actionColors(it.emphasis, enabled = it.enabled) }
    // A loading action disables the rest of the dialog, dismiss gestures included.
    val busy = uiModel.primaryAction?.loading ?: false
    val secondary = uiModel.secondaryAction?.let { actionColors(it.emphasis, enabled = it.enabled) }

    ContentPrimitive(
        title = uiModel.title,
        subtitle = uiModel.subtitle,
        onDismissRequest = onDismiss,
        dismissOnBackPress = uiModel.dismissBehavior.dismissOnBackPress && !busy,
        dismissOnClickOutside = uiModel.dismissBehavior.dismissOnClickOutside && !busy,
        modifier = modifier,
        showCloseButton = uiModel.showCloseButton,
        scrollableContent = uiModel.scrollContent,
        primaryLabel = uiModel.primaryAction?.label,
        primaryContainerColor = primary?.container ?: Color.Transparent,
        primaryContentColor = primary?.content ?: Color.Transparent,
        primaryEnabled = uiModel.primaryAction?.enabled ?: true,
        primaryLoading = busy,
        onPrimaryClick = onPrimaryAction,
        secondaryLabel = uiModel.secondaryAction?.label,
        secondaryContainerColor = secondary?.container
            ?: Color.Transparent,
        secondaryContentColor = secondary?.content
            ?: Color.Transparent,
        secondaryBorder = secondary?.border,
        secondaryEnabled = uiModel.secondaryAction?.enabled ?: true,
        onSecondaryClick = onSecondaryAction,
        content = content,
    )
}
