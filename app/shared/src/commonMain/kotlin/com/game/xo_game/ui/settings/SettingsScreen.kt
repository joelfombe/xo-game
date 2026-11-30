package com.game.xo_game.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.ConfirmDialog
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.components.XoSwitch
import com.game.xo_game.ui.home.Sidebar
import com.game.xo_game.ui.home.SidebarItem
import com.game.xo_game.ui.theme.XoTheme

class SettingsActions(
    val onSoundChange: (Boolean) -> Unit,
    val onDeleteData: () -> Unit,
    val onBack: () -> Unit,
)

private const val DeleteLabel = "Delete guest data & sign out"

@Composable
fun SettingsScreen(profile: PlayerProfile, soundEnabled: Boolean, actions: SettingsActions) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val requestDelete = { confirmDelete = true }
    BoxWithConstraints(Modifier.fillMaxSize().background(XoTheme.colors.background)) {
        if (maxWidth >= WideLayoutMinWidth) {
            WideSettings(profile, soundEnabled, actions, requestDelete)
        } else {
            CompactSettings(soundEnabled, actions, requestDelete)
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete guest data?",
            message = "Your name, avatar and settings will be removed from this device. This can't be undone.",
            confirmText = "Delete & sign out",
            dismissText = "Cancel",
            onConfirm = {
                confirmDelete = false
                actions.onDeleteData()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun CompactSettings(soundEnabled: Boolean, actions: SettingsActions, onDelete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SquareIconButton(icon = XoIcons.Back, contentDescription = "Back", onClick = actions.onBack)
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                color = XoTheme.colors.text,
                modifier = Modifier.semantics { heading() },
            )
        }
        GameSection(soundEnabled, actions.onSoundChange, wide = false)
        Spacer(Modifier.weight(1f))
        SecondaryButton(
            text = DeleteLabel,
            onClick = onDelete,
            variant = SecondaryVariant.Danger,
            height = 48.dp,
            textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WideSettings(profile: PlayerProfile, soundEnabled: Boolean, actions: SettingsActions, onDelete: () -> Unit) {
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Sidebar(profile, SidebarItem.Settings, onPlay = actions.onBack)
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                    color = XoTheme.colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                GameSection(soundEnabled, actions.onSoundChange, wide = true)
                SecondaryButton(
                    text = DeleteLabel,
                    onClick = onDelete,
                    variant = SecondaryVariant.Danger,
                    height = 50.dp,
                    textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun GameSection(soundEnabled: Boolean, onSoundChange: (Boolean) -> Unit, wide: Boolean) {
    val colors = XoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(if (wide) 8.dp else 6.dp)) {
        Text(
            text = "GAME",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (wide) 20.dp else 18.dp))
                .background(colors.surface)
                .toggleable(value = soundEnabled, role = Role.Switch, onValueChange = onSoundChange)
                .heightIn(min = 50.dp)
                .padding(horizontal = if (wide) 18.dp else 14.dp, vertical = if (wide) 14.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Sound effects",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = if (wide) 16.sp else 15.sp),
                    color = colors.text,
                )
                if (wide) {
                    Text(
                        text = "Moves, wins and timer ticks",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = colors.textSecondary,
                    )
                }
            }
            XoSwitch(soundEnabled)
        }
    }
}
