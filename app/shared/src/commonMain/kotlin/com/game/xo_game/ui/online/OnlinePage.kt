package com.game.xo_game.ui.online

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.i18n.tr
import com.game.xo_game.network.ConnectionStatus
import com.game.xo_game.ui.WideLayoutMinWidth
import com.game.xo_game.ui.components.SquareIconButton
import com.game.xo_game.ui.components.XoIcons
import com.game.xo_game.ui.home.Sidebar
import com.game.xo_game.ui.home.SidebarItem
import com.game.xo_game.ui.theme.XoTheme

@Composable
internal fun OnlinePage(
    profile: PlayerProfile,
    title: String,
    onBack: () -> Unit,
    backLabel: String = tr("Back"),
    sidebarItem: SidebarItem = SidebarItem.Play,
    trailing: @Composable () -> Unit = {},
    bottom: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.(wide: Boolean) -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onBack,
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(XoTheme.colors.background)) {
        if (maxWidth >= WideLayoutMinWidth) {
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Sidebar(profile, sidebarItem, onPlay = onBack)
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp, vertical = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            SquareIconButton(icon = XoIcons.Back, contentDescription = backLabel, onClick = onBack)
                            Text(
                                text = title,
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                                color = XoTheme.colors.text,
                                modifier = Modifier.weight(1f).semantics { heading() },
                            )
                            trailing()
                        }
                        content(true)
                        bottom()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SquareIconButton(icon = XoIcons.Back, contentDescription = backLabel, onClick = onBack)
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                        color = XoTheme.colors.text,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    trailing()
                }
                content(false)
                Spacer(Modifier.weight(1f))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = bottom)
            }
        }
    }
}

@Composable
internal fun ConnectionLine(status: ConnectionStatus) {
    val text = when (status) {
        ConnectionStatus.IDLE, ConnectionStatus.CONNECTING -> tr("Connecting to the server…")
        ConnectionStatus.RECONNECTING -> tr("Can't reach the server. Trying again…")
        ConnectionStatus.UPDATE_REQUIRED -> tr("Update the app to play online.")
        ConnectionStatus.CONNECTED -> return
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
        color = if (status == ConnectionStatus.UPDATE_REQUIRED) XoTheme.colors.danger else XoTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp),
    )
}
