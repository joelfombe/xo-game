package com.game.xo_game.ui.bot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.match.label
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.MarkGlyph
import com.game.xo_game.ui.components.ModalOverlay
import com.game.xo_game.ui.components.OverlayStyle
import com.game.xo_game.ui.components.PrimaryButton
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

private const val Title = "Play vs Bot"

@Composable
fun BotSetupOverlay(
    visible: Boolean,
    onDismiss: (() -> Unit)?,
    onStart: (Difficulty, Mark) -> Unit,
) {
    var difficulty by rememberSaveable { mutableStateOf(Difficulty.MEDIUM) }
    var mark by rememberSaveable { mutableStateOf(Mark.X) }
    if (onDismiss != null) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = visible,
            onBackCompleted = onDismiss,
        )
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WideLayoutMinWidth
        val selection = BotSelection(
            difficulty = difficulty,
            mark = mark,
            onDifficulty = { difficulty = it },
            onMark = { mark = it },
            onStart = { onStart(difficulty, mark) },
            onClose = onDismiss,
        )
        ModalOverlay(
            visible = visible,
            style = if (wide) OverlayStyle.CenteredDialog else OverlayStyle.BottomSheet,
            scrimAlpha = 0.4f,
            onDismiss = onDismiss,
        ) {
            if (wide) WideBotSetup(selection) else CompactBotSetup(selection)
        }
    }
}

private class BotSelection(
    val difficulty: Difficulty,
    val mark: Mark,
    val onDifficulty: (Difficulty) -> Unit,
    val onMark: (Mark) -> Unit,
    val onStart: () -> Unit,
    val onClose: (() -> Unit)?,
)

private val Difficulty.description: String
    get() = when (this) {
        Difficulty.EASY -> "Plays random moves. Good warm-up."
        Difficulty.MEDIUM -> "Blocks your lines and takes wins."
        Difficulty.IMPOSSIBLE -> "Never loses. Can you force a draw?"
    }

private val Mark.note: String
    get() = when (this) {
        Mark.X -> "X · goes first"
        Mark.O -> "O · goes second"
    }

@Composable
private fun CompactBotSetup(selection: BotSelection) {
    val colors = XoTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, XoShapes.Sheet)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 26.dp)
            .semantics { paneTitle = Title },
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 40.dp, height = 5.dp)
                .background(colors.border, RoundedCornerShape(3.dp)),
        )
        Header(selection.onClose, titleSize = 26, subtitleSize = 14)
        Column(
            modifier = Modifier.selectableGroup().semantics { contentDescription = "Difficulty" },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Difficulty.entries.forEach { level ->
                CompactLevelOption(level, selected = level == selection.difficulty) { selection.onDifficulty(level) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "You play", style = MaterialTheme.typography.labelMedium, color = colors.text)
            Row(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Mark.entries.forEach { mark ->
                    PieceOption(
                        mark = mark,
                        selected = mark == selection.mark,
                        onClick = { selection.onMark(mark) },
                        height = 60.dp,
                        glyphSize = 30.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        PrimaryButton(
            text = "Start",
            onClick = selection.onStart,
            height = 58.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

@Composable
private fun WideBotSetup(selection: BotSelection) {
    val colors = XoTheme.colors
    Box(Modifier.padding(24.dp)) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .background(colors.surface, XoShapes.Dialog)
                .verticalScroll(rememberScrollState())
                .padding(32.dp)
                .semantics { paneTitle = Title },
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Header(selection.onClose, titleSize = 30, subtitleSize = 15)
            Row(
                modifier = Modifier.selectableGroup().semantics { contentDescription = "Difficulty" },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Difficulty.entries.forEach { level ->
                    WideLevelOption(
                        level = level,
                        selected = level == selection.difficulty,
                        onClick = { selection.onDifficulty(level) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(text = "You play", style = MaterialTheme.typography.labelLarge, color = colors.text)
                Row(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Mark.entries.forEach { mark ->
                        PieceOption(
                            mark = mark,
                            selected = mark == selection.mark,
                            onClick = { selection.onMark(mark) },
                            height = 54.dp,
                            glyphSize = 26.dp,
                            horizontalPadding = 18.dp,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                PrimaryButton(text = "Start", onClick = selection.onStart, modifier = Modifier.width(140.dp))
            }
        }
    }
}

@Composable
private fun Header(onClose: (() -> Unit)?, titleSize: Int, subtitleSize: Int) {
    val colors = XoTheme.colors
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(
                text = Title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = titleSize.sp),
                color = colors.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Works offline too.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = subtitleSize.sp),
                color = colors.textSecondary,
            )
        }
        if (onClose != null) {
            SquareIconButton(icon = XoIcons.Close, contentDescription = "Close", onClick = onClose, iconSize = 18.dp)
        }
    }
}

@Composable
private fun optionModifier(selected: Boolean, shape: RoundedCornerShape, onClick: () -> Unit): Modifier {
    val colors = XoTheme.colors
    return Modifier
        .clip(shape)
        .background(if (selected) colors.selectedContainer else colors.surface)
        .border(2.dp, if (selected) colors.markX else colors.borderSoft, shape)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
}

@Composable
private fun CompactLevelOption(level: Difficulty, selected: Boolean, onClick: () -> Unit) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(optionModifier(selected, RoundedCornerShape(18.dp), onClick))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LevelBars(level, barWidth = 6.dp, heights = listOf(10.dp, 16.dp, 22.dp))
        Column(Modifier.weight(1f)) {
            Text(text = level.label, style = MaterialTheme.typography.titleMedium, color = colors.text)
            Text(text = level.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        RadioDot(selected)
    }
}

@Composable
private fun WideLevelOption(level: Difficulty, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = XoTheme.colors
    Column(
        modifier = modifier
            .then(optionModifier(selected, RoundedCornerShape(20.dp), onClick))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LevelBars(level, barWidth = 7.dp, heights = listOf(10.dp, 17.dp, 24.dp))
        Text(text = level.label, style = MaterialTheme.typography.titleLarge, color = colors.text)
        Text(
            text = level.description,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun LevelBars(level: Difficulty, barWidth: Dp, heights: List<Dp>) {
    val colors = XoTheme.colors
    Row(
        modifier = Modifier.height(heights.last()).clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        heights.forEachIndexed { index, barHeight ->
            Box(
                Modifier
                    .size(width = barWidth, height = barHeight)
                    .background(if (index <= level.ordinal) colors.markX else colors.borderSoft, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    val colors = XoTheme.colors
    Box(
        Modifier
            .size(22.dp)
            .border(if (selected) 7.dp else 2.dp, if (selected) colors.markX else colors.radioOutline, CircleShape),
    )
}

@Composable
private fun PieceOption(
    mark: Mark,
    selected: Boolean,
    onClick: () -> Unit,
    height: Dp,
    glyphSize: Dp,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
) {
    Row(
        modifier = modifier
            .height(height)
            .then(optionModifier(selected, RoundedCornerShape(16.dp), onClick))
            .semantics { contentDescription = "Play as ${mark.name}" }
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarkGlyph(mark = mark, strokeWidth = 7f, modifier = Modifier.size(glyphSize))
        Text(text = mark.note, style = MaterialTheme.typography.labelMedium, color = XoTheme.colors.text)
    }
}
