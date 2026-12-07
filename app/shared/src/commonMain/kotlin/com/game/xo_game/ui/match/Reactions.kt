package com.game.xo_game.ui.match

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.protocol.Reaction
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.theme.XoTheme

private val ChipShape = RoundedCornerShape(999.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReactionChips(reactions: List<Reaction>, onReact: (Reaction) -> Unit, modifier: Modifier, fill: Boolean) {
    val content: @Composable (Reaction, Modifier) -> Unit = { reaction, chipModifier ->
        ReactionChip(reaction, onClick = { onReact(reaction) }, modifier = chipModifier)
    }
    if (fill) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            reactions.forEach { content(it, Modifier.weight(1f)) }
        }
    } else {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            reactions.forEach { content(it, Modifier) }
        }
    }
}

@Composable
private fun ReactionChip(reaction: Reaction, onClick: () -> Unit, modifier: Modifier) {
    val colors = XoTheme.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(ChipShape)
            .border(2.dp, colors.border, ChipShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClickLabel = tr("Send {0}", tr(reaction.label)), onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tr(reaction.label),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
            color = colors.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
internal fun WithReaction(reaction: Reaction?, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(reaction) }
    if (reaction != null) shown = reaction
    Box {
        content()
        AnimatedVisibility(
            visible = reaction != null,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-56).dp, y = (-14).dp),
        ) {
            val colors = XoTheme.colors
            Text(
                text = shown?.label?.let { tr(it) }.orEmpty(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                color = colors.onAction,
                modifier = Modifier
                    .shadow(6.dp, ChipShape)
                    .clip(ChipShape)
                    .background(colors.action)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
