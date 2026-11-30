package com.game.xo_game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.navigation.BotMatchRoute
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
) {
    XoTheme {
        var profile by remember { mutableStateOf(profileStore.load()) }
        var soundEnabled by remember { mutableStateOf(preferences.soundEnabled) }
        CompositionLocalProvider(
            LocalSoundPlayer provides rememberPlatformSoundPlayer(),
            LocalSoundEnabled provides soundEnabled,
        ) {
            val current = profile
            if (current == null) {
                SignInDestination(store = profileStore, onSignedIn = { profile = it })
            } else {
                AppNavHost(
                    profile = current,
                    soundEnabled = soundEnabled,
                    onSoundChange = {
                        soundEnabled = it
                        preferences.soundEnabled = it
                    },
                    onDeleteData = {
                        profileStore.clear()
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
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    onDeleteData: () -> Unit,
) {
    val navController = rememberNavController()
    PlatformNavigationEffect(navController)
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
                onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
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

private fun NavHostController.backToHome(overlay: HomeOverlay) {
    getBackStackEntry<HomeRoute>().savedStateHandle[HomeOverlayKey] = overlay.name
    popBackStack<HomeRoute>(inclusive = false)
}
