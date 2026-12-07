package com.game.xo_game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.core.protocol.MatchOutcome
import com.game.xo_game.match.Outcome
import com.game.xo_game.navigation.ProfileRoute
import com.game.xo_game.profile.BotGame
import com.game.xo_game.profile.BotHistory
import com.game.xo_game.profile.SettingsBotHistory
import com.game.xo_game.ui.home.LocalOpenProfile
import com.game.xo_game.ui.home.LocalOpenSettings
import com.game.xo_game.ui.profile.ProfileDestination
import kotlin.time.Clock
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.navigation.BotMatchRoute
import com.game.xo_game.navigation.CreateRoomRoute
import com.game.xo_game.navigation.JoinRoomRoute
import com.game.xo_game.navigation.OnlineMatchRoute
import com.game.xo_game.navigation.RoomRoute
import com.game.xo_game.network.KtorTransport
import com.game.xo_game.network.OnlineClient
import com.game.xo_game.network.SessionStore
import com.game.xo_game.network.SettingsSessionStore
import com.game.xo_game.ui.online.CreateRoomDestination
import com.game.xo_game.ui.online.JoinRoomDestination
import com.game.xo_game.ui.online.OnlineMatchDestination
import com.game.xo_game.ui.online.RoomDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.game.xo_game.navigation.HomeRoute
import com.game.xo_game.navigation.LocalMatchRoute
import com.game.xo_game.navigation.PlatformNavigationEffect
import com.game.xo_game.navigation.SettingsRoute
import com.game.xo_game.profile.ProfileStore
import com.game.xo_game.profile.SettingsProfileStore
import com.game.xo_game.settings.Preferences
import com.game.xo_game.settings.SettingsPreferences
import com.game.xo_game.ui.feedback.LocalSoundEnabled
import com.game.xo_game.ui.feedback.LocalSoundPlayer
import com.game.xo_game.ui.feedback.rememberPlatformSoundPlayer
import com.game.xo_game.ui.home.HomeDestination
import com.game.xo_game.ui.home.HomeOverlay
import com.game.xo_game.ui.home.QuickMatchSearch
import com.game.xo_game.ui.local.LocalMatchDestination
import com.game.xo_game.ui.match.BotMatchDestination
import com.game.xo_game.ui.settings.SettingsActions
import com.game.xo_game.ui.settings.SettingsScreen
import com.game.xo_game.ui.signin.SignInDestination
import com.game.xo_game.ui.theme.XoTheme

@Composable
fun App(
    profileStore: ProfileStore = remember { SettingsProfileStore() },
    preferences: Preferences = remember { SettingsPreferences() },
    sessionStore: SessionStore = remember { SettingsSessionStore() },
    botHistory: BotHistory = remember { SettingsBotHistory() },
) {
    XoTheme {
        var profile by remember { mutableStateOf(profileStore.load()) }
        val onlineClient = remember {
            OnlineClient(
                transport = KtorTransport(),
                sessionStore = sessionStore,
                profile = { profileStore.load() },
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            )
        }
        var soundEnabled by remember { mutableStateOf(preferences.soundEnabled) }
        CompositionLocalProvider(
            LocalSoundPlayer provides rememberPlatformSoundPlayer(),
            LocalSoundEnabled provides soundEnabled,
        ) {
            val current = profile
            LaunchedEffect(current != null) {
                if (current != null && sessionStore.token != null) onlineClient.resume()
            }
            if (current == null) {
                SignInDestination(store = profileStore, onSignedIn = { profile = it })
            } else {
                AppNavHost(
                    profile = current,
                    botHistory = botHistory,
                    onlineClient = onlineClient,
                    soundEnabled = soundEnabled,
                    onSoundChange = {
                        soundEnabled = it
                        preferences.soundEnabled = it
                    },
                    onDeleteData = {
                        onlineClient.disconnect()
                        sessionStore.clear()
                        profileStore.clear()
                        botHistory.clear()
                        preferences.clear()
                        soundEnabled = preferences.soundEnabled
                        profile = null
                    },
                )
            }
        }
    }
}

private const val HomeOverlayKey = "homeOverlay"

@Composable
private fun AppNavHost(
    profile: PlayerProfile,
    botHistory: BotHistory,
    onlineClient: OnlineClient,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onDeleteData: () -> Unit,
) {
    val navController = rememberNavController()
    PlatformNavigationEffect(navController)
    val online by onlineClient.state.collectAsStateWithLifecycle()
    LaunchedEffect(onlineClient, navController) {
        onlineClient.state.collect { online ->
            val destination = navController.currentDestination ?: return@collect
            when {
                online.match != null && !destination.hasRoute<OnlineMatchRoute>() ->
                    navController.navigate(OnlineMatchRoute) {
                        popUpTo<HomeRoute>()
                        launchSingleTop = true
                    }
                online.room != null && online.match == null && destination.hasRoute<HomeRoute>() ->
                    navController.navigate(RoomRoute) { launchSingleTop = true }
            }
        }
    }
    val openProfile = remember(navController) {
        {
            navController.navigate(ProfileRoute) {
                popUpTo<HomeRoute>()
                launchSingleTop = true
            }
        }
    }
    val openSettings = remember(navController) {
        {
            navController.navigate(SettingsRoute) {
                popUpTo<HomeRoute>()
                launchSingleTop = true
            }
        }
    }
    CompositionLocalProvider(LocalOpenProfile provides openProfile, LocalOpenSettings provides openSettings) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize().background(XoTheme.colors.background),
        ) {
            composable<HomeRoute> { entry ->
                val handle = entry.savedStateHandle
                val overlay by handle.getStateFlow(HomeOverlayKey, HomeOverlay.None.name).collectAsStateWithLifecycle()
                HomeDestination(
                    profile = profile,
                    overlay = HomeOverlay.valueOf(overlay),
                    onOverlayChange = { handle[HomeOverlayKey] = it.name },
                    onStartBotMatch = { difficulty, mark ->
                        handle[HomeOverlayKey] = HomeOverlay.None.name
                        navController.navigate(BotMatchRoute(difficulty, mark))
                    },
                    onStartLocalMatch = { config ->
                        handle[HomeOverlayKey] = HomeOverlay.None.name
                        navController.navigate(LocalMatchRoute(config))
                    },
                    onOpenSettings = openSettings,
                    onCreateRoom = { navController.navigate(CreateRoomRoute) { launchSingleTop = true } },
                    onJoinRoom = { navController.navigate(JoinRoomRoute) { launchSingleTop = true } },
                    search = QuickMatchSearch(
                        since = online.searchingSince,
                        connection = online.connection,
                        now = onlineClient::now,
                        onStart = onlineClient::startSearch,
                        onCancel = {
                            onlineClient.cancelSearch()
                            onlineClient.disconnect()
                        },
                    ),
                )
            }
            composable<CreateRoomRoute> {
                CreateRoomDestination(
                    client = onlineClient,
                    profile = profile,
                    onRoom = { navController.navigate(RoomRoute) { popUpTo<HomeRoute>() } },
                    onBack = { navController.popBackStack<HomeRoute>(inclusive = false) },
                )
            }
            composable<JoinRoomRoute> {
                JoinRoomDestination(
                    client = onlineClient,
                    profile = profile,
                    onRoom = { navController.navigate(RoomRoute) { popUpTo<HomeRoute>() } },
                    onBack = { navController.popBackStack<HomeRoute>(inclusive = false) },
                )
            }
            composable<RoomRoute> {
                RoomDestination(
                    client = onlineClient,
                    profile = profile,
                    onExit = { navController.popBackStack<HomeRoute>(inclusive = false) },
                )
            }
            composable<OnlineMatchRoute> {
                OnlineMatchDestination(
                    client = onlineClient,
                    onHome = { navController.popBackStack<HomeRoute>(inclusive = false) },
                    onNewMatch = { mode ->
                        if (mode == MatchMode.QUICK_MATCH) {
                            navController.popBackStack<HomeRoute>(inclusive = false)
                            onlineClient.startSearch()
                        } else {
                            navController.navigate(CreateRoomRoute) { popUpTo<HomeRoute>() }
                        }
                    },
                )
            }
            composable<ProfileRoute> {
                ProfileDestination(
                    client = onlineClient,
                    profile = profile,
                    botHistory = botHistory,
                    onBack = { navController.popBackStack<HomeRoute>(inclusive = false) },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    profile = profile,
                    soundEnabled = soundEnabled,
                    actions = SettingsActions(
                        onSoundChange = onSoundChange,
                        onDeleteData = onDeleteData,
                        onBack = { navController.popBackStack<HomeRoute>(inclusive = false) },
                    ),
                )
            }
            composable<BotMatchRoute> { entry ->
                val route = entry.toRoute<BotMatchRoute>()
                BotMatchDestination(
                    profile = profile,
                    difficulty = route.parsedDifficulty,
                    yourFirstMark = route.parsedMark,
                    onExit = { navController.backToHome(HomeOverlay.None) },
                    onNewMatch = { navController.backToHome(HomeOverlay.BotSetup) },
                    onFinished = { outcome ->
                        val result = when (outcome) {
                            Outcome.WIN -> MatchOutcome.WIN
                            Outcome.DRAW -> MatchOutcome.DRAW
                            Outcome.LOSS -> MatchOutcome.LOSS
                        }
                        botHistory.add(BotGame(route.parsedDifficulty, result, Clock.System.now().toEpochMilliseconds()))
                    },
                )
            }
            composable<LocalMatchRoute> { entry ->
                val route = entry.toRoute<LocalMatchRoute>()
                LocalMatchDestination(
                    config = route.config,
                    onChangePlayers = { navController.backToHome(HomeOverlay.LocalSetup) },
                    onHome = { navController.backToHome(HomeOverlay.None) },
                )
            }
        }
    }
}

private fun NavHostController.backToHome(overlay: HomeOverlay) {
    getBackStackEntry<HomeRoute>().savedStateHandle[HomeOverlayKey] = overlay.name
    popBackStack<HomeRoute>(inclusive = false)
}
