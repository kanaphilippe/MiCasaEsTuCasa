package com.example.micasaestucasa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.micasaestucasa.data.viewmodel.AuthViewModel
import com.example.micasaestucasa.ui.auth.LoginScreen
import com.example.micasaestucasa.ui.auth.RegisterScreen
import com.example.micasaestucasa.ui.home.MainScreen
import com.example.micasaestucasa.ui.theme.MiCasaEsTuCasaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MiCasaEsTuCasaTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.authState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = if (authState is AuthViewModel.AuthState.Authenticated) "main" else "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = { navController.navigate("main") { popUpTo("login") { inclusive = true } } },
                onNavigateToRegister = { navController.navigate("register") }
            )
        }
        composable("register") {
            RegisterScreen(
                onRegisterSuccess = { navController.navigate("main") { popUpTo("login") { inclusive = true } } },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
        composable("main") {
            val roles = (authState as? AuthViewModel.AuthState.Authenticated)?.roles ?: listOf("tenant")
            MainScreen(
                userRoles = roles,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate("login") { popUpTo("main") { inclusive = true } }
                }
            )
        }
    }
}
