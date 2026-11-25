package com.game.xo_game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.navigation.BotMatchRoute
import com.game.xo_game.navigation.BotSetupRoute
import com.game.xo_game.profile.ProfileStore
import com.game.xo_game.profile.SettingsProfileStore
import com.game.xo_game.ui.bot.BotSetupOverlay
import com.game.xo_game.ui.match.BotMatchDestination
import com.game.xo_game.ui.signin.SignInDestination
import com.game.xo_game.ui.theme.XoTheme

@Composable
fun App(profileStore: ProfileStore = remember { SettingsProfileStore() }) {
    XoTheme {
        var profile by remember { mutableStateOf(profileStore.load()) }
        val current = profile
        if (current == null) {
            SignInDestination(store = profileStore, onSignedIn = { profile = it })
        } else {
            AppNavHost(current)
        }
    }
}

@Composable
private fun AppNavHost(profile: PlayerProfile) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = BotSetupRoute,
        modifier = Modifier.fillMaxSize().background(XoTheme.colors.background),
    ) {
        composable<BotSetupRoute> {
            Box(Modifier.fillMaxSize()) {
                BotSetupOverlay(
                    visible = true,
                    onDismiss = null,
                    onStart = { difficulty, mark -> navController.navigate(BotMatchRoute(difficulty, mark)) },
                )
            }
        }
        composable<BotMatchRoute> { entry ->
            val route = entry.toRoute<BotMatchRoute>()
            BotMatchDestination(
                profile = profile,
                difficulty = route.parsedDifficulty,
                yourFirstMark = route.parsedMark,
                onExit = { navController.backToBotSetup() },
                onNewMatch = { navController.backToBotSetup() },
            )
        }
    }
}

private fun NavHostController.backToBotSetup() {
    if (!popBackStack<BotSetupRoute>(inclusive = false)) {
        navigate(BotSetupRoute) { popUpTo(graph.id) { inclusive = true } }
    }
}
