package com.thecode.aestheticdialogs.primitives

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import com.thecode.aestheticdialogs.R
import com.thecode.aestheticdialogs.foundation.AestheticDialogsTheme
import com.thecode.aestheticdialogs.tokens.AestheticChoreography
import com.thecode.aestheticdialogs.tokens.AestheticDimens
import com.thecode.aestheticdialogs.tokens.AestheticSpacing
import com.thecode.aestheticdialogs.utils.RevealOrder
import com.thecode.aestheticdialogs.utils.revealOnEnter

/**
 * A circular badge carrying a status mark.
 *
 * [filled] picks between the two treatments the design system uses: a solid
 * accent disc for surfaces that need a focal point (the modal feedback dialogs),
 * and a tinted disc with an accent mark for surfaces that already carry colour
 * (banners, alert headers).
 *
 * The mark is written into the disc once the disc is most of the way in: the one
 * flourish a dialog's entrance allows itself.
 */
@Composable
internal fun StatusBadgePrimitive(
    mark: GlyphMark,
    accentColor: Color,
    onAccentColor: Color,
    containerColor: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
) {
    val motion = AestheticDialogsTheme.motion
    // Keyed on the mark, so a banner whose status changes in place writes its new mark.
    val drawn = remember(mark) { Animatable(if (motion.enabled) 0f else 1f) }
    LaunchedEffect(drawn) {
        drawn.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = motion.durationSlow,
                delayMillis = AestheticChoreography.markDrawDelayMillis,
                easing = AestheticChoreography.markDrawEasing,
            ),
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .background(
                color = if (filled) accentColor else containerColor,
                shape = AestheticDialogsTheme.shapes.circle,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AestheticGlyph(
            mark = mark,
            color = if (filled) onAccentColor else accentColor,
            size = size * GLYPH_SIZE_RATIO,
            progress = { drawn.value },
        )
    }
}

private const val GLYPH_SIZE_RATIO = 0.55f

/**
 * A borderless close affordance sized to the minimum touch target.
 *
 * The glyph stays small and the touch area grows around it, so the control
 * meets the 48dp target without looking like it.
 */
@Composable
internal fun CloseButtonPrimitive(
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = stringResource(R.string.aesthetic_dialogs_close),
) {
    val label = contentDescription
    Box(
        modifier = modifier
            .size(AestheticDimens.minTouchTarget)
            // Clipped before the click so the press indication is a disc around
            // the glyph; a square ripple reads as a button that is not there.
            .clip(AestheticDialogsTheme.shapes.circle)
            .clickable(enabled = enabled, onClick = onClick, role = Role.Button)
            // The glyph is drawn, not written, so the node has no text to
            // borrow a name from: it needs one of its own.
            .semantics { this.contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        AestheticGlyph(
            mark = GlyphMark.Close,
            color = tint,
            size = AestheticDimens.iconMd,
        )
    }
}

/**
 * The header of a modal dialog: an optional mark, a title, and an optional close
 * affordance.
 *
 * The title is marked as a heading so screen reader users can jump to it, and
 * is drawn in the primary content colour rather than the status accent — no
 * usable yellow reaches 4.5:1 on white.
 */
@Composable
internal fun DialogHeaderPrimitive(
    title: String,
    modifier: Modifier = Modifier,
    badgeMark: GlyphMark? = null,
    badgeAccentColor: Color = Color.Unspecified,
    badgeContainerColor: Color = Color.Unspecified,
    customIcon: ImageVector? = null,
    iconTint: Color = AestheticDialogsTheme.colors.content.secondary,
    onCloseClick: (() -> Unit)? = null,
    closeEnabled: Boolean = true,
    closeContentDescription: String? = null,
    centered: Boolean = false,
    /** Space above the first row. A sheet whose drag handle already sits above it passes less. */
    topPadding: Dp = AestheticSpacing.xxl,
) {
    val colors = AestheticDialogsTheme.colors
    val typography = AestheticDialogsTheme.typography
    val motion = AestheticDialogsTheme.motion
    val defaultCloseDescription = stringResource(R.string.aesthetic_dialogs_close)
    // The glyph sits inside a larger touch target; this is the gap between the two edges.
    val closeInset = (AestheticDimens.minTouchTarget - AestheticDimens.iconMd) / 2
    val titleIsFirstRow = badgeMark == null && customIcon == null
    val firstRowHeight = when {
        badgeMark != null -> AestheticDimens.headerBadge
        customIcon != null -> AestheticDimens.iconLg
        else -> with(LocalDensity.current) { typography.title.lineHeight.toDp() }
    }

    // The cross overlays the first row, centred on it, its glyph on the copy's side
    // margin: a row of its own would put twice the margin above the title as beside it.
    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AestheticSpacing.xxl, end = AestheticSpacing.xxl, top = topPadding),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            when {
                badgeMark != null -> {
                    StatusBadgePrimitive(
                        mark = badgeMark,
                        accentColor = badgeAccentColor,
                        onAccentColor = badgeContainerColor,
                        containerColor = badgeContainerColor,
                        size = AestheticDimens.headerBadge,
                        modifier = Modifier.revealOnEnter(RevealOrder.Mark, motion),
                        filled = false,
                    )
                    Spacer(Modifier.height(AestheticSpacing.lg))
                }

                customIcon != null -> {
                    Icon(
                        imageVector = customIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .revealOnEnter(RevealOrder.Mark, motion)
                            .size(AestheticDimens.iconLg),
                    )
                    Spacer(Modifier.height(AestheticSpacing.md))
                }
            }

            Text(
                text = title,
                style = typography.title,
                color = colors.content.primary,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier
                    .revealOnEnter(RevealOrder.Title, motion)
                    .fillMaxWidth()
                    .padding(
                        end = if (onCloseClick != null && titleIsFirstRow) {
                            AestheticDimens.iconMd + AestheticSpacing.sm
                        } else {
                            AestheticSpacing.none
                        },
                    )
                    .semantics { heading() },
            )
        }

        if (onCloseClick != null) {
            CloseButtonPrimitive(
                onClick = onCloseClick,
                tint = if (closeEnabled) colors.content.muted else colors.content.disabled,
                enabled = closeEnabled,
                contentDescription = closeContentDescription ?: defaultCloseDescription,
                // Sized by the copy alone: the target may hang below a one-line title,
                // but it must not push what follows the header further down.
                modifier = Modifier
                    .matchParentSize()
                    .wrapContentSize(Alignment.TopEnd, unbounded = true)
                    .padding(
                        top = (topPadding + (firstRowHeight - AestheticDimens.minTouchTarget) / 2)
                            .coerceAtLeast(AestheticSpacing.none),
                        end = AestheticSpacing.xxl - closeInset,
                    ),
            )
        }
    }
}

/**
 * The body copy of a dialog. Lives next to the header so the two always share
 * the same horizontal rhythm.
 */
@Composable
internal fun DialogMessagePrimitive(
    message: String,
    modifier: Modifier = Modifier,
    color: Color = AestheticDialogsTheme.colors.content.secondary,
    centered: Boolean = false,
) {
    Text(
        text = message,
        style = AestheticDialogsTheme.typography.message,
        color = color,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AestheticSpacing.xxl,
                end = AestheticSpacing.xxl,
                top = AestheticSpacing.sm,
            ),
    )
}
