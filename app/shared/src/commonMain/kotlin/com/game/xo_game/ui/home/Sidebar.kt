package com.game.xo_game.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

private val SidebarWidth = 240.dp

@Composable
internal fun Sidebar(profile: PlayerProfile, modifier: Modifier = Modifier) {
    val colors = XoTheme.colors
    Row(modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(SidebarWidth)
                .fillMaxHeight()
                .background(colors.surface)
                .padding(horizontal = 18.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .clearAndSetSemantics { contentDescription = "XO" },
            ) {
                MarkGlyph(mark = Mark.X, strokeWidth = 7f, modifier = Modifier.size(36.dp))
                MarkGlyph(mark = Mark.O, strokeWidth = 7f, modifier = Modifier.size(36.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NavItem("Play", XoIcons.Play, selected = true)
                NavItem("Profile", XoIcons.Profile, selected = false)
                NavItem("Settings", XoIcons.Settings, selected = false)
            }
            Spacer(Modifier.weight(1f))
            PlayerCard(profile)
        }
        Box(Modifier.width(2.dp).fillMaxHeight().background(colors.borderSoft))
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, selected: Boolean) {
    val colors = XoTheme.colors
    val ink: Color = if (selected) colors.markX else colors.text
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.blueContainer else Color.Transparent, RoundedCornerShape(14.dp))
            .padding(12.dp)
            .semantics {
                if (selected) this.selected = true else disabled()
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f).alpha(if (selected) 1f else 0.5f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp),
                color = ink,
            )
        }
        if (!selected) {
            Text(
                text = "Soon",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PlayerCard(profile: PlayerProfile) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Avatar(color = colors.avatars[profile.avatar], size = 40.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.labelLarge,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Guest · Unrated",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onGuestBadge,
                modifier = Modifier
                    .background(colors.guestBadge, XoShapes.Pill)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
