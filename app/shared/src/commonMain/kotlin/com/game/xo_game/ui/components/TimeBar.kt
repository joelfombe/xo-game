package com.game.xo_game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.game.xo_game.i18n.tr
import com.game.xo_game.ui.theme.XoShapes
import com.game.xo_game.ui.theme.XoTheme

@Composable
fun TimeBar(
    secondsLeft: Int,
    totalSeconds: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(secondsLeft / totalSeconds.toFloat()) }
    LaunchedEffect(secondsLeft, totalSeconds) {
        val now = secondsLeft / totalSeconds.toFloat()
        if (now >= progress.value) progress.snapTo(now)
        val next = (secondsLeft - 1).coerceAtLeast(0) / totalSeconds.toFloat()
        progress.animateTo(next, tween(durationMillis = 1000, easing = LinearEasing))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(XoTheme.colors.track, XoShapes.Pill)
            .semantics {
                contentDescription = tr("Time left")
                progressBarRangeInfo = ProgressBarRangeInfo(secondsLeft.toFloat(), 0f..totalSeconds.toFloat())
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.value)
                .fillMaxHeight()
                .background(color, XoShapes.Pill),
        )
    }
}
