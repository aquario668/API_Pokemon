package com.example.api_pokemon.ui.screens.trainers
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.data.ApiResult
import com.example.api_pokemon.data.local.TokenManager
import com.example.api_pokemon.data.remote.dto.TrainerDto
import com.example.api_pokemon.data.repository.TrainerRepository
import com.example.api_pokemon.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainerDetailViewModel(
    private val trainerId: Int,
    private val trainerRepository: TrainerRepository,
    tokenManager: TokenManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<TrainerDto>>(UiState.Loading)
    val uiState: StateFlow<UiState<TrainerDto>> = _uiState.asStateFlow()

    val currentTrainerId: StateFlow<Int?> = tokenManager.trainerId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            _uiState.value = when (val result = trainerRepository.getTrainer(trainerId)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Error -> {
                    val message = if (result.code == 404) {
                        "Entrenador no encontrado"
                    } else {
                        result.message
                    }
                    UiState.Error(message = message, code = result.code)
                }
            }
        }
    }

    companion object {
        fun factory(trainerId: Int) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerDetailViewModel(
                    trainerId = trainerId,
                    trainerRepository = app.container.trainerRepository,
                    tokenManager = app.container.tokenManager,
                )
            }
        }
    }
}