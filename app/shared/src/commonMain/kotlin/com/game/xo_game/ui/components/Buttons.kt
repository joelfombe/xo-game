package com.game.xo_game.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

private val FocusRingWidth = 3.dp
private val OutlineWidth = 2.dp

enum class SecondaryVariant { Blue, Neutral, Danger, FilledBlue, FilledDark }

private class ButtonColors(
    val face: Color,
    val content: Color,
    val outline: Color?,
    val shadow: Color,
)

@Composable
private fun SecondaryVariant.colors(): ButtonColors {
    val colors = XoTheme.colors
    return when (this) {
        SecondaryVariant.Blue -> ButtonColors(colors.surface, colors.markX, colors.markX, colors.markXShadow)
        SecondaryVariant.Neutral -> ButtonColors(colors.surface, colors.text, colors.border, colors.borderShadow)
        SecondaryVariant.Danger -> ButtonColors(colors.surface, colors.danger, colors.dangerOutline, colors.dangerOutlineShadow)
        SecondaryVariant.FilledBlue -> ButtonColors(colors.markX, colors.onMarkX, null, colors.markXShadow)
        SecondaryVariant.FilledDark -> ButtonColors(colors.text, colors.surface, null, colors.textShadow)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge,
) {
    val colors = XoTheme.colors
    ShadowButton(
        text = text,
        onClick = onClick,
        colors = ButtonColors(colors.action, colors.onAction, null, colors.actionShadow),
        depth = if (height >= 52.dp) 5.dp else 4.dp,
        modifier = modifier,
        enabled = enabled,
        height = height,
        textStyle = textStyle,
        horizontalPadding = 24.dp,
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    variant: SecondaryVariant = SecondaryVariant.Blue,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
    leadingIcon: ImageVector? = null,
) {
    ShadowButton(
        text = text,
        onClick = onClick,
        colors = variant.colors(),
        depth = if (height <= 40.dp) 3.dp else 4.dp,
        modifier = modifier,
        enabled = enabled,
        height = height,
        textStyle = textStyle,
        horizontalPadding = 20.dp,
        leadingIcon = leadingIcon,
    )
}

@Composable
private fun ShadowButton(
    text: String,
    onClick: () -> Unit,
    colors: ButtonColors,
    depth: Dp,
    modifier: Modifier,
    enabled: Boolean,
    height: Dp,
    textStyle: TextStyle,
    horizontalPadding: Dp,
    leadingIcon: ImageVector? = null,
) {
    val theme = XoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focusedState by interactionSource.collectIsFocusedAsState()
    val focused = focusedState && LocalInputModeManager.current.inputMode == InputMode.Keyboard
    val faceOffset by animateDpAsState(
        targetValue = if (pressed && enabled) depth else 0.dp,
        animationSpec = tween(durationMillis = 80),
    )
    val face = if (enabled) colors.face else theme.borderSoft
    val content = if (enabled) colors.content else theme.textSecondary
    val outline = when {
        focused -> theme.text
        !enabled -> colors.outline?.let { theme.border }
        else -> colors.outline
    }
    val outlineWidth = if (focused) FocusRingWidth else OutlineWidth

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp)
            .height(height + depth)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        if (enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = depth)
                    .background(colors.shadow, XoShapes.Button),
            )
        }
        Box(
            modifier = Modifier
                .padding(bottom = depth)
                .offset(y = faceOffset)
                .background(face, XoShapes.Button)
                .then(if (outline != null) Modifier.border(outlineWidth, outline, XoShapes.Button) else Modifier)
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(imageVector = leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                }
                Text(text = text, style = textStyle, color = content, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
fun LinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = XoTheme.colors.markX,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .clip(XoShapes.Small)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) color else XoTheme.colors.textSecondary,
        )
    }
}

@Composable
fun SquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
) {
    val colors = XoTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(XoShapes.Small)
            .background(colors.surface)
            .border(2.dp, colors.border, XoShapes.Small)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) colors.text else colors.textSecondary,
            modifier = Modifier.size(iconSize),
        )
    }
}
