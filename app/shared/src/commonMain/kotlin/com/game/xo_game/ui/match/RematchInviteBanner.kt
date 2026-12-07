package com.game.xo_game.ui.match

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.i18n.tr
import com.game.xo_game.match.RematchOffer
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoTheme

@Composable
internal fun RematchInviteHost(offer: RematchOffer?, onAccept: () -> Unit, onDecline: () -> Unit) {
    var shown by remember { mutableStateOf(offer) }
    if (offer != null) shown = offer
    Box(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = offer != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            shown?.let { RematchInviteBanner(it, onAccept, onDecline) }
        }
    }
}

@Composable
private fun RematchInviteBanner(offer: RematchOffer, onAccept: () -> Unit, onDecline: () -> Unit) {
    val colors = XoTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .clip(shape)
            .background(colors.surface)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(color = colors.avatars[offer.avatar.mod(colors.avatars.size)], size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = offer.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tr("wants a rematch"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
            }
            RoundAction(
                label = tr("Decline"),
                onClick = onDecline,
                modifier = Modifier.border(2.dp, colors.border, CircleShape).background(colors.surface),
            ) {
                Icon(XoIcons.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp))
            }
            RoundAction(label = tr("Accept"), onClick = onAccept, modifier = Modifier.background(colors.action)) {
                Icon(XoIcons.Check, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(22.dp))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(colors.track)
                .semantics {
                    contentDescription = tr("Time to answer")
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        offer.secondsLeft.toFloat(),
                        0f..offer.totalSeconds.toFloat(),
                    )
                },
        ) {
            Box(
                Modifier
                    .fillMaxWidth(offer.secondsLeft / offer.totalSeconds.toFloat())
                    .height(4.dp)
                    .background(colors.markX),
            )
        }
    }
}

@Composable
private fun RoundAction(label: String, onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .then(modifier)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
