package com.challengeiberia.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.challengeiberia.core.common.navigation.SeriesDetailsRoute
import com.challengeiberia.core.common.navigation.SeriesRoute
import com.challengeiberia.features.series.presentation.screens.SeriesDetailsScreen
import com.challengeiberia.features.series.presentation.screens.SeriesScreen
import com.challengeiberia.features.series.presentation.viewmodels.SeriesDetailsViewModel
import com.challengeiberia.features.series.presentation.viewmodels.SeriesViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Central Navigation Host owned by the `:app` module.
 * Orchestrates navigation across feature modules using contract-based lambdas and NavController.
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
) {
    NavHost(
        navController = navController,
        startDestination = SeriesRoute,
        modifier = modifier,
    ) {
        composable<SeriesRoute> {
            val viewModel: SeriesViewModel = koinViewModel()
            SeriesScreen(
                viewModel = viewModel,
                onNavigateToSeriesDetails = { seriesId ->
                    navController.navigate(SeriesDetailsRoute(seriesId))
                },
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
            )
        }
        composable<SeriesDetailsRoute> { backStackEntry ->
            val route: SeriesDetailsRoute = backStackEntry.toRoute()
            val viewModel: SeriesDetailsViewModel = koinViewModel { parametersOf(route.seriesId) }
            SeriesDetailsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}
