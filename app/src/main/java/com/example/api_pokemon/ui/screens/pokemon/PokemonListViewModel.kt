package com.example.api_pokemon.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.data.ApiResult
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.data.repository.PokemonChange
import com.example.api_pokemon.data.repository.PokemonRepository
import com.example.api_pokemon.ui.UiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PokemonListViewModel(
    private val repository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<PokemonDto>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<PokemonDto>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
        viewModelScope.launch {
            repository.changes.collect { change ->
                when (change) {
                    PokemonChange.Saved -> load()
                    is PokemonChange.Released -> removeLocal(change.id)
                }
            }
        }
    }

    fun load(isPullToRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isPullToRefresh) {
                _isRefreshing.value = true
            } else if (_uiState.value !is UiState.Success) {
                _uiState.value = UiState.Loading
            }

            var currentPage = 1
            var lastPage: Int
            val allPokemons = mutableListOf<PokemonDto>()
            var hasError = false
            var errorMessage = ""
            var errorCode: Int? = null

            do {
                when (val result = repository.getMyPokemon(page = currentPage)) {
                    is ApiResult.Success -> {
                        allPokemons.addAll(result.data.data)
                        lastPage = result.data.meta.lastPage
                        currentPage++
                    }
                    is ApiResult.Error -> {
                        hasError = true
                        errorMessage = result.message
                        errorCode = result.code
                        break
                    }
                }
            } while (currentPage <= lastPage)

            _uiState.value = if (hasError && allPokemons.isEmpty()) {
                UiState.Error(errorMessage, errorCode)
            } else {
                UiState.Success(allPokemons)
            }
            _isRefreshing.value = false
        }
    }

    fun release(pokemon: PokemonDto) {
        viewModelScope.launch {
            when (val result = repository.delete(pokemon.id)) {
                is ApiResult.Success -> _messages.emit("${pokemon.nombre} fue liberado")
                is ApiResult.Error -> _messages.emit(result.message)
            }
        }
    }

    private fun removeLocal(id: Int) = _uiState.update { state ->
        if (state is UiState.Success) {
            UiState.Success(state.data.filterNot { it.id == id })
        } else {
            state
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonListViewModel(app.container.pokemonRepository)
            }
        }
    }
}