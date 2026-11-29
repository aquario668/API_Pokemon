package com.example.api_pokemon.di

import android.content.Context
import com.example.api_pokemon.data.local.TokenManager
import com.example.api_pokemon.data.repository.AuthRepository

class AppContainer(context: Context) {
    val tokenManager = TokenManager(context)
    val authRepository = AuthRepository(tokenManager)
}