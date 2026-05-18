package com.kelompok3.cinematchadmin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.firebase.auth.FirebaseAuth
import com.kelompok3.cinematchadmin.ui.login.LoginScreen
import com.kelompok3.cinematchadmin.ui.theme.CineMatchAdminTheme
import com.kelompok3.cinematchadmin.NavGraph

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        val auth = FirebaseAuth.getInstance()
        println(auth)

        enableEdgeToEdge()

        setContent {
            CineMatchAdminTheme {
                NavGraph()
            }
        }
    }
}