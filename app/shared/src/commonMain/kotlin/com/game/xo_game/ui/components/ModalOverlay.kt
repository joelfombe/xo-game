package com.game.xo_game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.theme.XoTheme
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

enum class OverlayStyle { BottomSheet, CenteredDialog, FullScreen }

private const val DismissFraction = 0.25f
private const val DismissVelocity = 1200f

@Composable
fun ModalOverlay(
    visible: Boolean,
    style: OverlayStyle,
    scrimAlpha: Float,
    onDismiss: (() -> Unit)? = null,
    dismissLabel: String = "Close",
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
            if (sheet && onDismiss != null) {
                DraggableSheet(onDismiss, dismissLabel, content)
            } else {
                content()
            }
        }
    }
}

@Composable
private fun DraggableSheet(onDismiss: () -> Unit, dismissLabel: String, content: @Composable () -> Unit) {
    val dismiss by rememberUpdatedState(onDismiss)
    val scope = rememberCoroutineScope()
    var offset by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(0) }

    suspend fun settle(velocity: Float) {
        if (offset > height * DismissFraction || velocity > DismissVelocity) {
            dismiss()
        } else {
            animate(offset, 0f) { value, _ -> offset = value }
        }
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f || offset <= 0f) return Offset.Zero
                val used = max(available.y, -offset)
                offset += used
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                offset += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset <= 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }

    Box(
        Modifier
            .offset { IntOffset(0, offset.roundToInt()) }
            .onSizeChanged { height = it.height }
            .nestedScroll(connection)
            .draggable(
                state = rememberDraggableState { delta -> offset = (offset + delta).coerceAtLeast(0f) },
                orientation = Orientation.Vertical,
                onDragStopped = { velocity -> scope.launch { settle(velocity) } },
            ),
    ) {
        content()
        SheetHandle(
            onClick = dismiss,
            label = tr(dismissLabel),
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
fun SheetHandle(onClick: () -> Unit, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 72.dp, height = 28.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .padding(top = 12.dp)
                .size(width = 40.dp, height = 5.dp)
                .background(XoTheme.colors.border, RoundedCornerShape(3.dp)),
        )
    }
}
