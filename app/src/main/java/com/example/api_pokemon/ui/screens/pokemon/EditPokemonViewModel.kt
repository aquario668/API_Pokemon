package com.example.api_pokemon.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.data.ApiResult
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.data.remote.dto.UpdatePokemonRequest
import com.example.api_pokemon.data.repository.PokemonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditPokemonUiState(
    val nombre: String = "",
    val tipo: String = "",
    val nivel: Int = 1,
    val isInitialLoading: Boolean = true,
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val saved: Boolean = false,
    val forbiddenError: Boolean = false,
    val original: PokemonDto? = null,
) {
    val nombreModified: Boolean get() = original != null && nombre.trim() != original.nombre
    val tipoModified: Boolean get() = original != null && tipo.trim() != original.tipo
    val nivelModified: Boolean get() = original != null && nivel != original.nivel
    val changesCount: Int get() = listOf(nombreModified, tipoModified, nivelModified).count { it }
    val hasChanges: Boolean get() = changesCount > 0
}

class EditPokemonViewModel(
    private val pokemonId: Int,
    private val repository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditPokemonUiState())
    val uiState: StateFlow<EditPokemonUiState> = _uiState.asStateFlow()

    init {
        loadPokemon()
    }

    fun loadPokemon() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true, loadError = null) }
            when (val result = repository.getPokemon(pokemonId)) {
                is ApiResult.Success -> {
                    val p = result.data
                    _uiState.update {
                        it.copy(
                            isInitialLoading = false,
                            original = p,
                            nombre = p.nombre,
                            tipo = p.tipo,
                            nivel = p.nivel,
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isInitialLoading = false, loadError = result.message)
                    }
                }
            }
        }
    }

    fun onNombreChange(value: String) {
        _uiState.update {
            it.copy(nombre = value, errorMessage = null, fieldErrors = it.fieldErrors - "nombre")
        }
    }

    fun onTipoChange(value: String) {
        _uiState.update {
            it.copy(tipo = value, errorMessage = null, fieldErrors = it.fieldErrors - "tipo")
        }
    }

    fun onNivelChange(value: Int) {
        _uiState.update {
            it.copy(
                nivel = value.coerceIn(1, 100),
                errorMessage = null,
                fieldErrors = it.fieldErrors - "nivel",
            )
        }
    }

    fun adjustLevel(delta: Int) {
        onNivelChange(_uiState.value.nivel + delta)
    }

    fun save() {
        val current = _uiState.value
        if (current.isLoading || !current.hasChanges) return

        val errors = buildMap {
            if (current.nombre.isBlank()) put("nombre", "Escribe el nombre del pokemon")
            if (current.tipo.isBlank()) put("tipo", "Escribe un tipo")
            if (current.nivel !in 1..100) put("nivel", "El nivel debe estar entre 1 y 100")
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            val request = UpdatePokemonRequest(
                nombre = if (current.nombreModified) current.nombre.trim() else null,
                tipo = if (current.tipoModified) current.tipo.trim() else null,
                nivel = if (current.nivelModified) current.nivel else null,
            )
            when (val result = repository.update(pokemonId, request)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, saved = true)
                }
                is ApiResult.Error -> {
                    val mappedFields = result.fieldErrors.mapValues { e -> e.value.firstOrNull().orEmpty() }
                    val isForbidden = result.code == 403
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            forbiddenError = isForbidden,
                            errorMessage = when {
                                isForbidden -> "No puedes editar un Pokémon de otro entrenador"
                                mappedFields.isEmpty() -> result.message
                                else -> null
                            },
                            fieldErrors = mappedFields,
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(id: Int) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                EditPokemonViewModel(id, app.container.pokemonRepository)
            }
        }
    }
}