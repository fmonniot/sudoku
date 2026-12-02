package eu.monniot.sudoku.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import eu.monniot.sudoku.SudokuViewModel
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.game.GameStatus
import eu.monniot.sudoku.ui.game.GameScreen
import eu.monniot.sudoku.ui.home.HomeScreen
import eu.monniot.sudoku.ui.solved.SolvedScreen
import eu.monniot.sudoku.ui.stats.StatsScreen
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object GameRoute
@Serializable object SolvedRoute
@Serializable data class StatsRoute(val settings: Boolean = false)

private fun NavHostController.openGame() = navigate(GameRoute) {
    popUpTo(HomeRoute)
    launchSingleTop = true
}

@Composable
fun SudokuNavHost(vm: SudokuViewModel) {
    val nav = rememberNavController()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val game by vm.game.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val generating by vm.generating.collectAsStateWithLifecycle()
    val dailyGenerating by vm.dailyGenerating.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val readyToOpen by vm.readyToOpen.collectAsStateWithLifecycle()
    val s = settings ?: return
    if (!loaded) return

    // A game that finished generating opens only if the user is still on the screen
    // that asked for it. This runs against the current NavController, so it also
    // works after the Activity was recreated during generation.
    LaunchedEffect(readyToOpen) {
        val from = readyToOpen ?: return@LaunchedEffect
        vm.readyHandled()
        if (nav.currentDestination?.route == from) nav.openGame()
    }
    val here = { nav.currentDestination?.route.orEmpty() }
    val newGame: (Difficulty) -> Unit = { d -> vm.newGame(d, here()) }

    NavHost(nav, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                game = game?.takeIf { it.status == GameStatus.Playing },
                stats = stats,
                today = today,
                generating = generating,
                dailyGenerating = dailyGenerating,
                onContinue = { vm.resume(); nav.openGame() },
                onNewGame = newGame,
                onDaily = { vm.playDaily(here()) },
                onStats = { nav.navigate(StatsRoute(settings = false)) },
                onSettings = { nav.navigate(StatsRoute(settings = true)) },
            )
        }
        composable<GameRoute> {
            val g = game
            if (g == null) {
                LaunchedEffect(Unit) { nav.popBackStack(HomeRoute, inclusive = false) }
                return@composable
            }
            LifecycleResumeEffect(Unit) {
                vm.setClockRunning(true)
                onPauseOrDispose { vm.setClockRunning(false) }
            }
            LaunchedEffect(g.status) {
                if (g.status == GameStatus.Solved) {
                    nav.navigate(SolvedRoute) { popUpTo(HomeRoute) }
                }
            }
            GameScreen(
                game = g,
                settings = s,
                actions = vm,
                generating = generating,
                onBack = { nav.popBackStack(HomeRoute, inclusive = false) },
                onNewGame = newGame,
            )
        }
        composable<SolvedRoute> {
            // "New game" replaces the solved game while this screen is still animating
            // out: keep showing the game it was opened for, rather than reading the new
            // one as "nothing solved here" and popping the new game screen.
            var lastSolved by remember { mutableStateOf<Game?>(null) }
            val solved = game?.takeIf { it.status == GameStatus.Solved }
            SideEffect { if (solved != null) lastSolved = solved }
            val g = solved ?: lastSolved
            if (g == null) {
                LaunchedEffect(Unit) { nav.popBackStack(HomeRoute, inclusive = false) }
                return@composable
            }
            SolvedScreen(
                game = g,
                record = stats.records.lastOrNull { it.id == g.id },
                stats = stats,
                generating = generating,
                onNewGame = newGame,
                onHome = { nav.popBackStack(HomeRoute, inclusive = false) },
            )
        }
        composable<StatsRoute> { entry ->
            StatsScreen(
                stats = stats,
                settings = s,
                startOnSettings = entry.toRoute<StatsRoute>().settings,
                today = today,
                onBack = { nav.popBackStack() },
                onToggle = vm::setToggle,
                onTheme = vm::setTheme,
            )
        }
    }
}
