package com.game.xo_game.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.i18n.tr
import com.game.xo_game.profile.ProfileStore
import com.game.xo_game.signin.SignInViewModel
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.XoCard
import com.game.xo_game.ui.signin.GuestForm
import com.game.xo_game.ui.signin.SignInActions
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme
import androidx.compose.ui.window.Dialog

internal class InfoItem(val title: String, val body: String)

internal val HowToPlay = listOf(
    InfoItem("The goal", "Get three of your marks in a row: across, down or diagonally. If the board fills up first, the game is a draw."),
    InfoItem("Turns", "X always moves first. Tap or click an empty cell to place your mark."),
    InfoItem("Matches", "A match is one game or the best of 3 or 5. The score is shown at the top."),
    InfoItem("Online", "Quick match pairs you with anyone on Android or the web. A private room gives you a 6-character code to share. Each move has a clock: when it runs out a random move is played for you, and two timeouts in a row lose the game."),
    InfoItem("Leaving", "If you lose the connection you have 30 seconds to come back. Leaving or resigning gives the match to your opponent."),
)

internal val Shortcuts = listOf(
    InfoItem("1 to 9", "Play a cell, left to right and top to bottom: 1 is the top-left corner, 9 the bottom-right."),
    InfoItem("Ctrl + Z / ⌘ + Z", "Undo the last move in a Local match."),
    InfoItem("Tab · Enter", "Move between buttons and press them."),
)

internal val Privacy = listOf(
    InfoItem("On this device", "Your guest name, avatar, settings and games against the bot are stored only on this device."),
    InfoItem("On the game server", "To play online the server keeps your guest name, avatar and online match results, used for your stats and match history. There is no email, password, location, advertising or tracking."),
    InfoItem("Deleting", "\"Delete guest data & sign out\" removes everything on this device, including the key that links you to your online history."),
)

@Composable
internal fun InfoDialog(title: String, items: List<InfoItem>, onDismiss: () -> Unit) {
    val colors = XoTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        XoCard(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().semantics { paneTitle = title },
            shape = XoShapes.Dialog,
            borderColor = null,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                Column(
                    modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tr(item.title), style = MaterialTheme.typography.labelLarge, color = colors.text)
                            Text(tr(item.body), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
                PrimaryButton(text = tr("Got it"), onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }
    }
}

@Composable
internal fun EditProfileDialog(
    store: ProfileStore,
    profile: PlayerProfile,
    onSaved: (PlayerProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel = remember(profile) { SignInViewModel(store, initial = profile) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val save = { viewModel.submit()?.let(onSaved) ?: Unit }
    val actions = remember(viewModel) {
        SignInActions(
            onNameChange = viewModel::onNameChange,
            onRollName = viewModel::rollName,
            onPickAvatar = viewModel::pickAvatar,
            onSubmit = { viewModel.submit()?.let(onSaved) },
        )
    }
    Dialog(onDismissRequest = onDismiss) {
        XoCard(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().semantics { paneTitle = tr("Name & avatar") },
            shape = XoShapes.Dialog,
            borderColor = null,
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(
                    text = tr("Name & avatar"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = XoTheme.colors.text,
                    modifier = Modifier.semantics { heading() },
                )
                GuestForm(state, actions, Arrangement.SpaceBetween)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(text = tr("Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryButton(text = tr("Save"), onClick = save, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
