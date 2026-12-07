package com.game.xo_game.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.theme.XoTheme

private val StripShape = RoundedCornerShape(18.dp)

@Composable
fun PlayerStrip(
    name: String,
    detail: String,
    avatar: Int,
    mark: Mark,
    active: Boolean,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    horizontalPadding: Dp = 14.dp,
) {
    val colors = XoTheme.colors
    val ring by animateColorAsState(if (active) markColor(mark) else Color.Transparent)
    val alpha by animateFloatAsState(if (dimmed) 0.85f else 1f)
    Row(
        modifier = modifier
            .alpha(alpha)
            .border(3.dp, ring, StripShape)
            .background(colors.surface, StripShape)
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(color = colors.avatars[avatar.mod(colors.avatars.size)], size = 42.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MarkGlyph(
            mark = mark,
            strokeWidth = 7f,
            modifier = Modifier.size(30.dp).semantics {
                contentDescription = tr("Plays {0}", mark.name)
                role = Role.Image
            },
        )
    }
}
