package com.game.xo_game.ui.match

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.i18n.tr
import com.game.xo_game.match.ConnectionNotice
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

@Composable
internal fun ConnectionNoticeCard(notice: ConnectionNotice, onLeave: () -> Unit) {
    val colors = XoTheme.colors
    val opponent = notice.opponentName
    Box(Modifier.padding(24.dp)) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .background(colors.surface, RoundedCornerShape(28.dp))
                .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(68.dp).background(colors.dangerContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(XoIcons.WifiOff, contentDescription = null, tint = colors.danger, modifier = Modifier.size(34.dp))
            }
            Text(
                text = if (opponent != null) tr("{0} lost connection", opponent) else tr("Reconnecting…"),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = if (opponent != null) {
                    tr("The move timer is paused. We're giving them time to come back.")
                } else {
                    tr("The move timer is paused while we get you back into the match.")
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            notice.secondsLeft?.let { seconds ->
                Text(
                    text = "0:${seconds.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 34.sp),
                    color = colors.danger,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(colors.dangerContainer, XoShapes.Pill)
                        .semantics {
                            progressBarRangeInfo = ProgressBarRangeInfo(seconds.toFloat(), 0f..notice.totalSeconds.toFloat())
                        },
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(seconds / notice.totalSeconds.toFloat())
                            .fillMaxHeight()
                            .background(colors.danger, XoShapes.Pill),
                    )
                }
            }
            if (opponent != null) {
                Text(
                    text = tr("If they don't return in {0} s, you win by forfeit.", notice.totalSeconds),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = colors.text,
                    textAlign = TextAlign.Center,
                )
            }
            SecondaryButton(
                text = tr("Leave match"),
                onClick = onLeave,
                height = 50.dp,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
        }
    }
}
