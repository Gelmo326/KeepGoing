package com.guillem.keepgoing.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.guillem.keepgoing.ui.screens.detail.AddEditHabitScreen
import com.guillem.keepgoing.ui.screens.habits.HabitsScreen
import com.guillem.keepgoing.ui.screens.stats.StatsScreen
import com.guillem.keepgoing.viewmodel.HabitViewModel

sealed class Screen(val route: String) {
    data object Habits : Screen("habits")
    data object AddHabit : Screen("add_habit")
    data object EditHabit : Screen("edit_habit/{habitId}") {
        fun createRoute(habitId: Long) = "edit_habit/$habitId"
    }
    data object Stats : Screen("stats")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    viewModel: HabitViewModel
) {
    NavHost(navController = navController, startDestination = Screen.Habits.route) {

        composable(Screen.Habits.route) {
            HabitsScreen(
                viewModel = viewModel,
                onAddHabit = { navController.navigate(Screen.AddHabit.route) },
                onEditHabit = { habitId ->
                    navController.navigate(Screen.EditHabit.createRoute(habitId))
                },
                onOpenStats = { navController.navigate(Screen.Stats.route) }
            )
        }

        composable(Screen.AddHabit.route) {
            AddEditHabitScreen(
                viewModel = viewModel,
                habitId = null,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EditHabit.route,
            arguments = listOf(navArgument("habitId") { type = NavType.LongType })
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getLong("habitId")
            AddEditHabitScreen(
                viewModel = viewModel,
                habitId = habitId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Stats.route) {
            StatsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}