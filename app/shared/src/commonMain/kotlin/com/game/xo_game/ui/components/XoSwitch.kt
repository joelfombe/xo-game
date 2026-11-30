package com.game.xo_game.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

@Composable
fun XoSwitch(checked: Boolean, modifier: Modifier = Modifier, width: Dp = 52.dp) {
    val colors = XoTheme.colors
    val knob by animateDpAsState(if (checked) width - 27.dp else 3.dp)
    Box(
        modifier = modifier
            .size(width = width, height = 30.dp)
            .background(if (checked) colors.markX else colors.radioOutline, XoShapes.Pill),
    ) {
        Box(
            Modifier
                .offset(x = knob, y = 3.dp)
                .size(24.dp)
                .background(colors.surface, CircleShape),
        )
    }
}
