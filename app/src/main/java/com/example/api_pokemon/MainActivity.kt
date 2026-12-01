package com.example.api_pokemon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.ui.navigation.PokeTrainerNavigation
import com.example.api_pokemon.ui.theme.PokeTrainerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PokeTrainerApp).container
        setContent {
            PokeTrainerTheme {
                PokeTrainerNavigation(container)
            }
        }
    }
}