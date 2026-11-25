package com.game.xo_game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.game.xo_game.core.bot.Difficulty
import com.game.xo_game.core.engine.Mark
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.navigation.BotMatchRoute
import com.game.xo_game.ui.match.BotMatchDestination
import com.game.xo_game.ui.theme.XoTheme

@Composable
fun App() {
    XoTheme {
        val navController = rememberNavController()
        val profile = remember { PlayerProfile(name = "Fox#4821", avatar = 0) }
        val firstMatch = BotMatchRoute(Difficulty.MEDIUM, Mark.X)
        NavHost(navController = navController, startDestination = firstMatch) {
            composable<BotMatchRoute> { entry ->
                val route = entry.toRoute<BotMatchRoute>()
                val restart = {
                    navController.navigate(route) {
                        popUpTo<BotMatchRoute> { inclusive = true }
                    }
                }
                BotMatchDestination(
                    profile = profile,
                    difficulty = route.parsedDifficulty,
                    yourFirstMark = route.parsedMark,
                    onExit = restart,
                    onNewMatch = restart,
                )
            }
        }
    }
}
