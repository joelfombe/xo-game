package com.game.xo_game.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

private val FocusRingWidth = 3.dp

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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val depth = if (height >= 52.dp) 5.dp else 4.dp
    val faceOffset by animateDpAsState(
        targetValue = if (pressed && enabled) depth - 1.dp else 0.dp,
        animationSpec = tween(durationMillis = 80),
    )
    val face = if (enabled) colors.action else colors.borderSoft
    val shadow = if (enabled) colors.actionShadow else colors.border
    val content = if (enabled) colors.text else colors.textSecondary

    Box(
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
        Box(
            Modifier
                .matchParentSize()
                .padding(top = depth)
                .background(shadow, XoShapes.Button),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = faceOffset)
                .background(face, XoShapes.Button)
                .then(if (focused) Modifier.border(FocusRingWidth, colors.text, XoShapes.Button) else Modifier)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = textStyle, color = content, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    color: Color = XoTheme.colors.markX,
    borderColor: Color = color,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    val colors = XoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val tint = if (enabled) color else colors.textSecondary
    val outline = when {
        focused -> colors.text
        enabled -> borderColor
        else -> colors.textSecondary.copy(alpha = 0.4f)
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp)
            .height(height)
            .clip(XoShapes.Button)
            .background(colors.surface)
            .border(BorderStroke(if (focused) FocusRingWidth else 2.dp, outline), XoShapes.Button)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = tint),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = textStyle, color = tint, textAlign = TextAlign.Center, maxLines = 1)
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
