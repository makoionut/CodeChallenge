package com.challengeiberia.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.challengeiberia.core.common.navigation.SeriesRoute
import com.challengeiberia.features.series.presentation.SeriesScreen
import com.challengeiberia.features.series.presentation.SeriesViewModel
import org.koin.androidx.compose.koinViewModel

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
                onBackClick = { navController.popBackStack() },
                onNavigateToSeriesDetails = { seriesId ->
                    // Reserved for the future detail screen; not wired in v1.
                },
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
            )
        }
    }
}
