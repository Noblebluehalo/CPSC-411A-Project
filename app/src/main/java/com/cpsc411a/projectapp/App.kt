package com.cpsc411a.projectapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cpsc411a.projectapp.screens.AccountScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cpsc411a.projectapp.screens.FavoriteScreen
import com.cpsc411a.projectapp.screens.HomeScreen
import com.cpsc411a.projectapp.screens.ListScreen
import com.cpsc411a.projectapp.screens.DetailScreen
import com.cpsc411a.projectapp.screens.ManageSpotsScreen
import com.cpsc411a.projectapp.screens.ProfileScreen

@Composable
fun App(modifier: Modifier = Modifier) {
    val accountViewModel: AccountViewModel = viewModel()
    val currentEmail by accountViewModel.currentEmail.collectAsState()

    if (currentEmail == null) {
        AccountScreen(modifier = modifier, viewModel = accountViewModel)
    } else {
        val navController = rememberNavController()
        val studySpotViewModel: StudySpotViewModel = viewModel()

        LaunchedEffect(currentEmail) {
            studySpotViewModel.setCurrentEmail(currentEmail)
        }

        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = modifier
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    navController = navController,
                    email = currentEmail.orEmpty(),
                    onSignOut = accountViewModel::signOut,
                    onProfileClick = { navController.navigate(Routes.PROFILE) },
                    onRecentSpotClick = { id ->
                        navController.navigate("${Routes.DETAIL}/$id")
                    }
                )
            }
            composable(Routes.LIST) {
                ListScreen(navController = navController, viewModel = studySpotViewModel)
            }
            composable(Routes.FAVORITE) {
                FavoriteScreen(navController = navController, viewModel = studySpotViewModel)
            }
            composable(Routes.MANAGE_SPOTS) {
                ManageSpotsScreen(navController = navController, viewModel = studySpotViewModel)
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    accountEmail = currentEmail.orEmpty(),
                    onBack = { navController.popBackStack() },
                    viewModel = accountViewModel
                )
            }
            composable("${Routes.DETAIL}/{spotId}") { backStackEntry ->
                val spotId = backStackEntry.arguments?.getString("spotId")?.toIntOrNull()
                DetailScreen(
                    navController = navController,
                    spotId = spotId,
                    viewModel = studySpotViewModel
                )
            }
        }
    }
}