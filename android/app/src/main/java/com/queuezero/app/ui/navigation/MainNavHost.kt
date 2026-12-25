package com.queuezero.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.queuezero.app.ui.details.LocationDetailRoute
import com.queuezero.app.ui.explore.ExploreRoute
import com.queuezero.app.ui.home.HomeRoute
import com.queuezero.app.ui.map.MapRoute

object MainRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val MAP = "map"
    const val LOCATION = "location/{id}"

    fun location(id: Long) = "location/$id"
}

/** Screens available while logged in. */
@Composable
fun MainNavHost(
    officeToOpen: Long?,
    onOfficeOpened: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = MainRoutes.HOME,
        modifier = modifier
    ) {
        composable(MainRoutes.HOME) {
            HomeRoute(
                onExplore = { navController.navigate(MainRoutes.EXPLORE) },
                onLocationClick = { id -> navController.navigate(MainRoutes.location(id)) }
            )
        }
        composable(MainRoutes.EXPLORE) {
            ExploreRoute(
                onLocationClick = { id -> navController.navigate(MainRoutes.location(id)) },
                onOpenMap = { navController.navigate(MainRoutes.MAP) }
            )
        }
        composable(MainRoutes.MAP) {
            MapRoute(
                onBack = { navController.popBackStack() },
                onLocationClick = { id -> navController.navigate(MainRoutes.location(id)) }
            )
        }
        composable(
            route = MainRoutes.LOCATION,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            LocationDetailRoute(locationId = id, onBack = { navController.popBackStack() })
        }
    }
    // After the NavHost, because navigating needs its list of screens.
    LaunchedEffect(officeToOpen) {
        if (officeToOpen != null) {
            navController.navigate(MainRoutes.location(officeToOpen))
            onOfficeOpened()
        }
    }
}
