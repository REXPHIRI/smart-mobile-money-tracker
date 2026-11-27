package com.example.moneytracker.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.moneytracker.TrackerApp
import com.example.moneytracker.ui.auth.AuthViewModel
import com.example.moneytracker.ui.auth.LoginScreen
import com.example.moneytracker.ui.auth.SignUpScreen

object Routes {
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val DASHBOARD = "dashboard"
}

@Composable
fun AppNavigation(authVm: AuthViewModel) {
    val nav = rememberNavController()
    val start = if (authVm.isLoggedIn) Routes.DASHBOARD else Routes.LOGIN

    val goDashboard = {
        nav.navigate(Routes.DASHBOARD) { popUpTo(0) { inclusive = true } }
    }

    NavHost(nav, startDestination = start) {
        composable(Routes.LOGIN) {
            LoginScreen(
                vm = authVm,
                onSuccess = goDashboard,
                onGoToSignUp = { nav.navigate(Routes.SIGNUP) }
            )
        }
        composable(Routes.SIGNUP) {
            SignUpScreen(
                vm = authVm,
                onSuccess = goDashboard,
                onGoToLogin = { nav.popBackStack() }
            )
        }
        composable(Routes.DASHBOARD) {
            TrackerApp(onLogout = {
                authVm.logout()
                nav.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
            })
        }
    }
}