package com.fannimowathaq.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fannimowathaq.ui.screens.*
import com.fannimowathaq.ui.viewmodel.AuthViewModel

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val startDestination = if (authViewModel.isLoggedIn) Screen.RoleRouter.route else Screen.Login.route

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.RoleRouter.route) { popUpTo(Screen.Login.route) { inclusive = true } }
                },
                onNavigateToSignup = { navController.navigate(Screen.Signup.route) }
            )
        }

        composable(Screen.Signup.route) {
            SignupScreen(
                onSignupSuccess = {
                    navController.navigate(Screen.RoleRouter.route) { popUpTo(Screen.Login.route) { inclusive = true } }
                },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(Screen.RoleRouter.route) {
            RoleRouterScreen(
                onRoutedToCustomer = {
                    navController.navigate(Screen.Home.route) { popUpTo(Screen.RoleRouter.route) { inclusive = true } }
                },
                onRoutedToTechnician = {
                    navController.navigate(Screen.TechnicianDashboard.route) { popUpTo(Screen.RoleRouter.route) { inclusive = true } }
                }
            )
        }

        composable(Screen.TechnicianDashboard.route) {
            TechnicianDashboardScreen(
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(Screen.Login.route) { popUpTo(0) }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onCategoryClick = { category ->
                    navController.navigate(Screen.TechnicianList.createRoute(category.name))
                },
                onMyBookingsClick = { navController.navigate(Screen.MyBookings.route) },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(Screen.Login.route) { popUpTo(0) }
                }
            )
        }

        composable(Screen.TechnicianList.route) { backStackEntry ->
            val category = backStackEntry.arguments?.getString("category") ?: ""
            TechnicianListScreen(
                category = category,
                onBack = { navController.popBackStack() },
                onTechnicianClick = { id -> navController.navigate(Screen.TechnicianProfile.createRoute(id)) }
            )
        }

        composable(Screen.TechnicianProfile.route) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("technicianId") ?: ""
            TechnicianProfileScreen(
                technicianId = id,
                onBack = { navController.popBackStack() },
                onBookClick = { techId -> navController.navigate(Screen.Booking.createRoute(techId)) }
            )
        }

        composable(Screen.Booking.route) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("technicianId") ?: ""
            BookingScreen(
                technicianId = id,
                onBack = { navController.popBackStack() },
                onBookingConfirmed = {
                    navController.navigate(Screen.MyBookings.route) { popUpTo(Screen.Home.route) }
                }
            )
        }

        composable(Screen.MyBookings.route) {
            MyBookingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
