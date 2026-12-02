package com.example.api_pokemon.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.data.ApiResult
import com.example.api_pokemon.data.remote.dto.StorePokemonRequest
import com.example.api_pokemon.data.repository.PokemonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PokemonFormUiState(
    val nombre: String = "",
    val tipo: String = "",
    val nivel: Int = 1,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val savedPokemonId: Int? = null,
)
class PokemonFormViewModel(
    private val repository: PokemonRepository,
): ViewModel(){
    private val _uiState = MutableStateFlow(PokemonFormUiState())
    val uiState: StateFlow<PokemonFormUiState> = _uiState.asStateFlow()
    fun onNombreChange(value: String){
        _uiState.update { it.copy(nombre = value, fieldErrors = it.fieldErrors - "nombre") }
    }
    fun onTipoChange(value: String){
        _uiState.update { it.copy(tipo = value, fieldErrors = it.fieldErrors - "tipo") }
    }
    fun onNivelChange(value: Int){
        _uiState.update { it.copy(nivel = value, fieldErrors = it.fieldErrors - "nivel") }
    }
    fun capture(){

        val current = _uiState.value
        if (current.isLoading) return
        val errors = buildMap {
            if (current.nombre.isBlank()) put("nombre", "Escribe el nombre del pokemon")
            if (current.tipo.isBlank()) put("tipo", "Escribe un tipo")
            if (current.nivel !in  1..100) put("nivel", "El nivel debe de estar entre el 1 y 100")
        }
        if (errors.isNotEmpty()){
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val request = StorePokemonRequest(
                nombre = current.nombre.trim(),
                tipo = current.tipo.trim(),
                nivel = current.nivel,
            )
            when(val result = repository.create(request)){
                is ApiResult.Success-> _uiState.update {
                    it.copy(isLoading = false, savedPokemonId = result.data.id)
                }
                is ApiResult.Error-> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.message,
                        fieldErrors = result.fieldErrors.mapValues { e-> e.value.first() },
                    )
                }
            }
        }
    }
    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonFormViewModel(app.container.pokemonRepository)
            }
        }
    }
}