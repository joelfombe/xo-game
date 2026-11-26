package com.game.xo_game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.game.xo_game.ui.theme.XoTheme

enum class OverlayStyle { BottomSheet, CenteredDialog, FullScreen }

@Composable
fun ModalOverlay(
    visible: Boolean,
    style: OverlayStyle,
    scrimAlpha: Float,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val sheet = style == OverlayStyle.BottomSheet
    val page = style == OverlayStyle.FullScreen
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(XoTheme.colors.text.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onDismiss?.invoke() },
                    )
                    .clearAndSetSemantics { },
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = when {
                sheet -> slideInVertically { it } + fadeIn()
                page -> slideInHorizontally { it / 4 } + fadeIn()
                else -> fadeIn()
            },
            exit = when {
                sheet -> slideOutVertically { it } + fadeOut()
                page -> slideOutHorizontally { it / 4 } + fadeOut()
                else -> fadeOut()
            },
            modifier = Modifier.align(if (sheet) Alignment.BottomCenter else Alignment.Center),
        ) {
            content()
        }
    }
}
