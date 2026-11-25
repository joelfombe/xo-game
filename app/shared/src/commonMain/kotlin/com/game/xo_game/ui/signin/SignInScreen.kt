package com.game.xo_game.ui.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.GuestNames
import com.game.xo_game.core.player.NameError
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.signin.SignInUiState
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.Avatar
import com.game.xo_game.ui.components.GameBoard
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

private const val Headline = "Tic Tac Toe with the whole world"
private val AvatarNames = listOf("Blue", "Teal", "Yellow", "Coral", "Purple")

class SignInActions(
    val onNameChange: (String) -> Unit,
    val onRollName: () -> Unit,
    val onPickAvatar: (Int) -> Unit,
    val onSubmit: () -> Unit,
)

@Composable
fun SignInScreen(state: SignInUiState, actions: SignInActions) {
    BoxWithConstraints(Modifier.fillMaxSize().background(XoTheme.colors.background)) {
        if (maxWidth >= WideLayoutMinWidth) {
            WideSignIn(state, actions)
        } else {
            CompactSignIn(state, actions)
        }
    }
}

@Composable
private fun CompactSignIn(state: SignInUiState, actions: SignInActions) {
    val colors = XoTheme.colors
    Box(Modifier.fillMaxSize()) {
        CompactDecorations()
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, top = 56.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Logo(size = 78.dp, spacing = 4.dp, x = colors.markX, o = colors.markO)
                    Text(
                        text = "Tic Tac Toe with\nthe whole world",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Play from your phone or the web — against anyone.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                GuestForm(state, actions, avatarArrangement = Arrangement.SpaceBetween)
                Spacer(Modifier.weight(1f))
                PlayButton(actions.onSubmit)
            }
        }
    }
}

@Composable
private fun BoxScope.CompactDecorations() {
    val colors = XoTheme.colors
    MarkGlyph(
        mark = Mark.X,
        strokeWidth = 7f,
        color = colors.markX,
        modifier = Modifier.align(Alignment.TopEnd).offset(x = 24.dp, y = (-18).dp).size(120.dp).alpha(0.08f),
    )
    MarkGlyph(
        mark = Mark.O,
        strokeWidth = 7f,
        color = colors.markO,
        modifier = Modifier.align(Alignment.TopStart).offset(x = (-60).dp, y = 300.dp).size(140.dp).alpha(0.08f),
    )
    MarkGlyph(
        mark = Mark.O,
        strokeWidth = 7f,
        color = colors.markX,
        modifier = Modifier.align(Alignment.BottomEnd).offset(x = 20.dp, y = (-120).dp).size(90.dp).alpha(0.07f),
    )
}

@Composable
private fun WideSignIn(state: SignInUiState, actions: SignInActions) {
    val colors = XoTheme.colors
    Row(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(560f)
                .fillMaxHeight()
                .clipToBounds()
                .background(colors.markX),
        ) {
            MarkGlyph(
                mark = Mark.O,
                strokeWidth = 7f,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 80.dp, y = (-70).dp).size(260.dp).alpha(0.12f),
            )
            MarkGlyph(
                mark = Mark.X,
                strokeWidth = 7f,
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomStart).offset(x = (-50).dp, y = 40.dp).size(180.dp).alpha(0.12f),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 64.dp, vertical = 56.dp),
                verticalArrangement = Arrangement.spacedBy(40.dp),
            ) {
                Logo(size = 48.dp, spacing = 2.dp, x = Color.White, o = colors.action)
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = Headline,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 56.sp,
                            fontWeight = MaterialTheme.typography.headlineMedium.fontWeight,
                            lineHeight = 59.sp,
                        ),
                        color = Color.White,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Quick matches, private rooms and a bot that never sleeps. " +
                            "Your friends can join from Android or the web.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 28.sp),
                        color = Color.White,
                    )
                }
                GameBoard(
                    cells = listOf(Mark.X, null, Mark.O, null, Mark.X, Mark.O, null, null, Mark.X),
                    background = Color.White.copy(alpha = 0.18f),
                    animateMarks = false,
                    modifier = Modifier.width(300.dp).rotate(-4f).clearAndSetSemantics { },
                )
            }
        }
        Box(
            modifier = Modifier.weight(440f).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Ready to play?",
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.text,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Pick a name and jump right in.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }
                GuestForm(state, actions, avatarArrangement = Arrangement.spacedBy(14.dp))
                PlayButton(actions.onSubmit, Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun Logo(size: Dp, spacing: Dp, x: Color, o: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        modifier = Modifier.clearAndSetSemantics { contentDescription = "XO logo" },
    ) {
        MarkGlyph(mark = Mark.X, strokeWidth = 7f, color = x, modifier = Modifier.size(size))
        MarkGlyph(mark = Mark.O, strokeWidth = 7f, color = o, modifier = Modifier.size(size))
    }
}

@Composable
private fun GuestForm(state: SignInUiState, actions: SignInActions, avatarArrangement: Arrangement.Horizontal) {
    val colors = XoTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Your name", style = MaterialTheme.typography.labelMedium, color = colors.text)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NameField(
                    value = state.name,
                    error = state.error,
                    onValueChange = actions.onNameChange,
                    onDone = actions.onSubmit,
                    modifier = Modifier.weight(1f),
                )
                SquareIconButton(
                    icon = XoIcons.Dice,
                    contentDescription = "Random name",
                    onClick = actions.onRollName,
                    size = 52.dp,
                    iconSize = 24.dp,
                )
            }
            val error = state.error
            if (error != null) {
                Text(
                    text = error.message,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = colors.danger,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Pick an avatar", style = MaterialTheme.typography.labelMedium, color = colors.text)
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = avatarArrangement,
            ) {
                PlayerProfile.AVATAR_RANGE.forEach { index ->
                    AvatarOption(
                        index = index,
                        selected = index == state.avatar,
                        onClick = { actions.onPickAvatar(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NameField(
    value: String,
    error: NameError?,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = XoTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        error != null -> colors.danger
        focused -> colors.markX
        else -> colors.border
    }
    val errorText = error?.message
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 17.sp, color = colors.text),
        cursorBrush = SolidColor(colors.markX),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .heightIn(min = 52.dp)
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                contentDescription = "Your name"
                if (errorText != null) error(errorText)
            },
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .height(52.dp)
                    .background(colors.surface, XoShapes.Small)
                    .border(2.dp, borderColor, XoShapes.Small)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) { inner() }
        },
    )
}

@Composable
private fun AvatarOption(index: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = XoTheme.colors
    Box(
        modifier = Modifier
            .size(56.dp)
            .drawBehind {
                if (selected) {
                    drawCircle(
                        color = colors.text,
                        radius = size.minDimension / 2f + 4.5.dp.toPx(),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            }
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "${AvatarNames[index]} avatar" },
    ) {
        Avatar(color = colors.avatars[index], size = 56.dp)
    }
}

@Composable
private fun PlayButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PrimaryButton(
        text = "Let's play",
        onClick = onClick,
        height = 58.dp,
        textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
        modifier = modifier.fillMaxWidth(),
    )
}

private val NameError.message: String
    get() = when (this) {
        NameError.TOO_SHORT -> "Use at least ${GuestNames.MIN_LENGTH} characters."
        NameError.TOO_LONG -> "Use at most ${GuestNames.MAX_LENGTH} characters before the #tag."
        NameError.INVALID_CHARACTERS -> "Use only letters, numbers and _."
        NameError.INVALID_TAG -> "The tag after # must be ${GuestNames.TAG_DIGITS} digits."
    }
