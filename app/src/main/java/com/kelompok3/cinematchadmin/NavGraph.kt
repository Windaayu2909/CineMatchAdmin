package com.kelompok3.cinematchadmin

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kelompok3.cinematchadmin.ui.dashboard.DashboardScreen
import com.kelompok3.cinematchadmin.ui.login.LoginScreen
import com.kelompok3.cinematchadmin.ui.film.KelolaFilmScreen
import com.kelompok3.cinematchadmin.ui.komentar.KelolaKomentarScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

@Composable
fun NavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(navController = navController)
        }
        composable("dashboard") {
            DashboardScreen(navController = navController)
        }
        composable("kelola_film") {
            KelolaFilmScreen(navController = navController)
        }
        composable("kelola_komentar") {
            KelolaKomentarScreen(navController = navController)
        }
    }
}

// Placeholder sementara
@Composable
fun PlaceholderScreen(title: String, navController: NavController) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = Color(0xFFE91E63),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = { navController.popBackStack() }) {
                Text("← Kembali", color = Color(0xFF888888))
            }
        }
    }
}