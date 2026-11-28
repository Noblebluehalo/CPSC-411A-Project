package com.cpsc411a.projectapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cpsc411a.projectapp.screens.FavoriteScreen
import com.cpsc411a.projectapp.screens.HomeScreen
import com.cpsc411a.projectapp.screens.ListScreen
import com.cpsc411a.projectapp.screens.DetailScreen

@Composable
fun App(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable(Routes.HOME) {
            HomeScreen(navController)
        }
        composable(Routes.LIST) {
            ListScreen(navController)
        }
        composable(Routes.FAVORITE) {
            FavoriteScreen(navController)
        }
        composable("${Routes.DETAIL}/{spotId}") { backStackEntry ->
            val spotId = backStackEntry.arguments?.getString("spotId")?.toIntOrNull()
            DetailScreen(navController = navController, spotId = spotId)
        }
    }
}