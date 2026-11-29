package com.example.api_pokemon

import android.app.Application
import com.example.api_pokemon.di.AppContainer

class PokeTrainerApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}