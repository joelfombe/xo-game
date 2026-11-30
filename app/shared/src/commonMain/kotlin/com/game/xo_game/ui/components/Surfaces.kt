package com.game.xo_game.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

@Composable
fun XoCard(
    modifier: Modifier = Modifier,
    shape: Shape = XoShapes.Card,
    background: Color = XoTheme.colors.surface,
    borderColor: Color? = XoTheme.colors.borderSoft,
    borderWidth: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(if (borderColor != null) Modifier.border(borderWidth, borderColor, shape) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}
