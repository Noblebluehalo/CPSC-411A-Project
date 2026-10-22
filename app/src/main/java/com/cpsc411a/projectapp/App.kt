package com.cpsc411a.projectapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cpsc411a.projectapp.screens.FavoriteScreen
import com.cpsc411a.projectapp.screens.HomeScreen
import com.cpsc411a.projectapp.screens.ListScreen

@Composable
fun App(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(navController)
        }
        composable("list") {
            ListScreen(navController)
        }
        composable("favorite") {
            FavoriteScreen(navController)
        }
    }
}