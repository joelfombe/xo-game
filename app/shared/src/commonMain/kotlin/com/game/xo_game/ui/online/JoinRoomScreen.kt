package com.game.xo_game.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.RoomCode
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SecondaryButton
import com.game.xo_game.ui.components.SecondaryVariant
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoTheme
import kotlinx.coroutines.launch

internal const val RoomNotFoundMessage = "Room not found, or it's already full. Check the code and try again."

internal fun cleanCode(input: String): String =
    input.uppercase().filter { it in RoomCode.ALPHABET }.take(RoomCode.LENGTH)

@Composable
internal fun JoinRoomScreen(
    profile: PlayerProfile,
    code: String,
    onCodeChange: (String) -> Unit,
    connection: ConnectionStatus,
    pending: Boolean,
    notFound: Boolean,
    onJoin: () -> Unit,
    onPaste: suspend () -> String?,
    onBack: () -> Unit,
) {
    val colors = XoTheme.colors
    val scope = rememberCoroutineScope()
    val canJoin = code.length == RoomCode.LENGTH && connection == ConnectionStatus.CONNECTED && !pending
    OnlinePage(
        profile = profile,
        title = tr("Join room"),
        onBack = onBack,
        bottom = {
            ConnectionLine(connection)
            PrimaryButton(
                text = if (pending) tr("Joining…") else tr("Join room"),
                onClick = onJoin,
                enabled = canJoin,
                height = 58.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(80.dp).background(colors.dangerContainer, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                Icon(XoIcons.Enter, contentDescription = null, tint = colors.danger, modifier = Modifier.size(40.dp))
            }
            Text(
                text = tr("Enter the 6-character code your friend shared."),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = tr("Room code"), style = MaterialTheme.typography.labelMedium, color = colors.text)
            CodeField(code, onCodeChange, error = notFound, onDone = { if (canJoin) onJoin() })
            if (notFound) {
                Text(
                    text = tr(RoomNotFoundMessage),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.danger,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                )
            }
            SecondaryButton(
                text = tr("Paste code"),
                onClick = { scope.launch { onPaste()?.let { onCodeChange(cleanCode(it)) } } },
                variant = SecondaryVariant.Neutral,
                height = 40.dp,
                leadingIcon = XoIcons.Clipboard,
                textStyle = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun CodeField(code: String, onCodeChange: (String) -> Unit, error: Boolean, onDone: () -> Unit) {
    val colors = XoTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        value = TextFieldValue(code, TextRange(code.length)),
        onValueChange = { onCodeChange(cleanCode(it.text)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Go,
        ),
        keyboardActions = KeyboardActions(onGo = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .semantics { contentDescription = tr("Room code") },
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(RoomCode.LENGTH) { index ->
                    val char = code.getOrNull(index)
                    val border = when {
                        error -> colors.danger
                        index == code.length -> colors.markX
                        else -> colors.border
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                            .background(colors.surface, RoundedCornerShape(14.dp))
                            .border(2.dp, border, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = char?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                            color = colors.text,
                        )
                    }
                }
            }
        },
    )
}
