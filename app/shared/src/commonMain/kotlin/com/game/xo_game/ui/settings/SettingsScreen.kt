package com.game.xo_game.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.APP_VERSION
import com.game.xo_game.network.currentPlatform
import com.game.xo_game.profile.ProfileStore
import com.game.xo_game.settings.AppLanguage
import com.game.xo_game.settings.ThemeMode
import com.game.xo_game.settings.UserSettings
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.ConfirmDialog
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.components.XoSwitch
import com.game.xo_game.ui.feedback.platformNotifier
import com.game.xo_game.ui.home.Sidebar
import com.game.xo_game.ui.home.SidebarItem
import com.game.xo_game.ui.theme.XoTheme

class SettingsActions(
    val onChange: (UserSettings) -> Unit,
    val onProfileChange: (PlayerProfile) -> Unit,
    val onDeleteData: () -> Unit,
    val onBack: () -> Unit,
)

private enum class SettingsDialog { None, Profile, Delete, HowToPlay, Shortcuts, Privacy }

private const val DeleteLabel = "Delete guest data & sign out"

@Composable
fun SettingsScreen(profile: PlayerProfile, settings: UserSettings, profileStore: ProfileStore, actions: SettingsActions) {
    var dialog by rememberSaveable { mutableStateOf(SettingsDialog.None) }
    val open: (SettingsDialog) -> Unit = { dialog = it }
    BoxWithConstraints(Modifier.fillMaxSize().background(XoTheme.colors.background)) {
        if (maxWidth >= WideLayoutMinWidth) {
            WideSettings(profile, settings, actions, open, twoColumns = maxWidth >= TwoColumnMinWidth)
        } else {
            CompactSettings(profile, settings, actions, open)
        }
    }
    val close = { dialog = SettingsDialog.None }
    when (dialog) {
        SettingsDialog.None -> Unit
        SettingsDialog.Profile -> EditProfileDialog(
            store = profileStore,
            profile = profile,
            onSaved = {
                close()
                actions.onProfileChange(it)
            },
            onDismiss = close,
        )
        SettingsDialog.Delete -> ConfirmDialog(
            title = tr("Delete guest data?"),
            message = tr("Your name, avatar and settings will be removed from this device. This can't be undone."),
            confirmText = tr("Delete & sign out"),
            dismissText = tr("Cancel"),
            onConfirm = {
                close()
                actions.onDeleteData()
            },
            onDismiss = close,
        )
        SettingsDialog.HowToPlay -> InfoDialog(tr("How to play"), HowToPlay, close)
        SettingsDialog.Shortcuts -> InfoDialog(tr("Keyboard shortcuts"), Shortcuts, close)
        SettingsDialog.Privacy -> InfoDialog(tr("Privacy policy"), Privacy, close)
    }
}

private val TwoColumnMinWidth = 1000.dp

@Composable
private fun CompactSettings(
    profile: PlayerProfile,
    settings: UserSettings,
    actions: SettingsActions,
    open: (SettingsDialog) -> Unit,
) {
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
            SquareIconButton(icon = XoIcons.Back, contentDescription = tr("Back"), onClick = actions.onBack)
            Text(
                text = tr("Settings"),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                color = XoTheme.colors.text,
                modifier = Modifier.semantics { heading() },
            )
        }
        AccountSection(profile, wide = false, open)
        GameSection(settings, actions.onChange, wide = false)
        ChoiceSections(settings, actions.onChange)
        AboutSection(wide = false, open)
        Spacer(Modifier.weight(1f))
        DeleteButton(height = 48, open)
    }
}

@Composable
private fun WideSettings(
    profile: PlayerProfile,
    settings: UserSettings,
    actions: SettingsActions,
    open: (SettingsDialog) -> Unit,
    twoColumns: Boolean,
) {
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Sidebar(profile, SidebarItem.Settings, onPlay = actions.onBack)
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (twoColumns) 1000.dp else 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Text(
                    text = tr("Settings"),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                    color = XoTheme.colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                val left: @Composable ColumnScope.() -> Unit = {
                    AccountSection(profile, wide = true, open)
                    GameSection(settings, actions.onChange, wide = true)
                }
                val right: @Composable ColumnScope.() -> Unit = {
                    ChoiceSections(settings, actions.onChange)
                    AboutSection(wide = true, open)
                    DeleteButton(height = 50, open)
                }
                if (twoColumns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(22.dp), content = left)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(22.dp), content = right)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                        left()
                        right()
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteButton(height: Int, open: (SettingsDialog) -> Unit) {
    SecondaryButton(
        text = tr(DeleteLabel),
        onClick = { open(SettingsDialog.Delete) },
        variant = SecondaryVariant.Danger,
        height = height.dp,
        textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Section(title: String, wide: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val colors = XoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(if (wide) 8.dp else 6.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (wide) 20.dp else 18.dp))
                .background(colors.surface),
            content = content,
        )
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(2.dp).background(XoTheme.colors.background))
}

@Composable
private fun AccountSection(profile: PlayerProfile, wide: Boolean, open: (SettingsDialog) -> Unit) {
    val colors = XoTheme.colors
    Section(tr("Account"), wide) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = { open(SettingsDialog.Profile) })
                .padding(horizontal = if (wide) 18.dp else 14.dp, vertical = if (wide) 14.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(color = colors.avatars[profile.avatar.mod(colors.avatars.size)], size = 36.dp)
            Column(Modifier.weight(1f)) {
                RowLabel(tr("Name & avatar"), wide)
                RowHint(profile.name)
            }
            Icon(XoIcons.ChevronRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RowLabel(text: String, wide: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = if (wide) 16.sp else 15.sp),
        color = XoTheme.colors.text,
    )
}

@Composable
private fun RowHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = XoTheme.colors.textSecondary,
    )
}

private class Toggle(val label: String, val hint: String, val checked: Boolean, val onChange: (Boolean) -> Unit)

@Composable
private fun GameSection(settings: UserSettings, onChange: (UserSettings) -> Unit, wide: Boolean) {
    val toggles = buildList {
        add(Toggle(tr("Sound effects"), tr("Moves, wins and timer ticks"), settings.sound) { onChange(settings.copy(sound = it)) })
        if (currentPlatform == Platform.ANDROID) {
            add(Toggle(tr("Vibration"), tr("Your moves, wins and the low-time warning"), settings.vibration) { onChange(settings.copy(vibration = it)) })
        }
        if (platformNotifier.supported) {
            add(
                Toggle(tr("Browser notifications"), tr("Matches, invites and rematches while the tab is in the background"), settings.notifications) { on ->
                    if (on) {
                        platformNotifier.requestPermission { granted -> onChange(settings.copy(notifications = granted)) }
                    } else {
                        onChange(settings.copy(notifications = false))
                    }
                },
            )
        }
        add(Toggle(tr("Highlight winning moves"), tr("Only in Bot and Local games"), settings.hints) { onChange(settings.copy(hints = it)) })
    }
    Section(tr("Game"), wide) {
        toggles.forEachIndexed { index, toggle ->
            if (index > 0) Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = toggle.checked, role = Role.Switch, onValueChange = toggle.onChange)
                    .heightIn(min = 50.dp)
                    .padding(horizontal = if (wide) 18.dp else 14.dp, vertical = if (wide) 14.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    RowLabel(toggle.label, wide)
                    if (wide) RowHint(toggle.hint)
                }
                XoSwitch(toggle.checked)
            }
        }
    }
}

@Composable
private fun ChoiceSections(settings: UserSettings, onChange: (UserSettings) -> Unit) {
    ChoiceGroup(
        title = tr("Theme"),
        options = listOf(ThemeMode.LIGHT to tr("Light"), ThemeMode.DARK to tr("Dark"), ThemeMode.SYSTEM to tr("System")),
        selected = settings.theme,
        onSelect = { onChange(settings.copy(theme = it)) },
    )
    ChoiceGroup(
        title = tr("Language"),
        options = listOf(AppLanguage.ENGLISH to "English", AppLanguage.PORTUGUESE to "Português"),
        selected = settings.language,
        onSelect = { onChange(settings.copy(language = it)) },
    )
}

@Composable
private fun <T> ChoiceGroup(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val colors = XoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, letterSpacing = 0.8.sp),
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.markX else colors.surface)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = if (isSelected) colors.onMarkX else colors.text,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSection(wide: Boolean, open: (SettingsDialog) -> Unit) {
    val links = buildList {
        add(tr("How to play") to SettingsDialog.HowToPlay)
        if (currentPlatform == Platform.WEB) add(tr("Keyboard shortcuts") to SettingsDialog.Shortcuts)
        add(tr("Privacy policy") to SettingsDialog.Privacy)
    }
    val padding = Modifier.padding(horizontal = if (wide) 18.dp else 14.dp, vertical = if (wide) 14.dp else 12.dp)
    Section(tr("About"), wide) {
        links.forEach { (label, target) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = { open(target) })
                    .then(padding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) { RowLabel(label, wide) }
                Icon(XoIcons.ChevronRight, contentDescription = null, tint = XoTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
            }
            Divider()
        }
        Row(modifier = Modifier.fillMaxWidth().then(padding), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { RowLabel(tr("Version"), wide) }
            Text(APP_VERSION, style = MaterialTheme.typography.labelLarge, color = XoTheme.colors.textSecondary)
        }
    }
}
