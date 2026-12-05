package com.game.xo_game.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.events.Event

@Composable
internal actual fun PlatformNavigationEffect(navController: NavController) {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return
    val scope = rememberCoroutineScope()
    val history = remember(navController) { BrowserHistory(navController, scope) }
    val entry by navController.currentBackStackEntryAsState()
    DisposableEffect(history, dispatcher) {
        dispatcher.addInput(history)
        onDispose { dispatcher.removeInput(history) }
    }
    LaunchedEffect(history, entry) { history.sync() }
}

private class BrowserHistory(
    private val navController: NavController,
    private val scope: CoroutineScope,
) : NavigationEventInput() {
    private val listener: (Event) -> Unit = { onPopState() }
    private var canGoBack = false
    private var onTop = false
    private var ignoredPops = 0

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        window.history.replaceState(null, "", window.location.pathname + window.location.search)
        onTop = false
        window.addEventListener("popstate", listener)
    }

    override fun onRemoved() {
        window.removeEventListener("popstate", listener)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        canGoBack = hasEnabledHandlers
        sync()
    }

    fun sync() {
        when {
            canGoBack && !onTop -> {
                window.history.pushState(TopState, "", currentHash())
                onTop = true
            }
            canGoBack -> window.history.replaceState(TopState, "", currentHash())
            onTop -> {
                onTop = false
                ignoredPops++
                window.history.back()
            }
        }
    }

    private fun onPopState() {
        if (ignoredPops > 0) {
            ignoredPops--
            sync()
            return
        }
        onTop = window.history.state != null
        if (canGoBack && !onTop) {
            dispatchOnBackCompleted()
            scope.launch {
                withFrameNanos {}
                withFrameNanos {}
                sync()
            }
        } else {
            sync()
        }
    }

    private fun currentHash(): String? {
        val destination = navController.currentBackStackEntry?.destination ?: return null
        return when {
            destination.hasRoute<BotMatchRoute>() -> "#bot"
            destination.hasRoute<LocalMatchRoute>() -> "#local"
            destination.hasRoute<SettingsRoute>() -> "#settings"
            destination.hasRoute<ProfileRoute>() -> "#profile"
            destination.hasRoute<CreateRoomRoute>() -> "#create-room"
            destination.hasRoute<JoinRoomRoute>() -> "#join-room"
            destination.hasRoute<RoomRoute>() -> "#room"
            destination.hasRoute<OnlineMatchRoute>() -> "#online"
            else -> null
        }
    }

    private companion object {
        val TopState = "xo".toJsString()
    }
}
