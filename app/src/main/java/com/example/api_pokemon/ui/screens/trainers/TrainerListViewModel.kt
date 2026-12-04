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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainerListViewModel(
    private val trainerRepository: TrainerRepository,
    tokenManager: TokenManager,
) : ViewModel() {

    private val _rawState = MutableStateFlow<UiState<List<TrainerDto>>>(UiState.Loading)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val currentTrainerId: StateFlow<Int?> = tokenManager.trainerId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val uiState: StateFlow<UiState<List<TrainerDto>>> = combine(
        _rawState,
        _searchQuery,
    ) { state, query ->
        when (state) {
            is UiState.Success -> {
                val q = query.trim().lowercase()
                if (q.isEmpty()) {
                    state
                } else {
                    UiState.Success(
                        state.data.filter { trainer ->
                            trainer.name.lowercase().contains(q) ||
                                    trainer.region.lowercase().contains(q)
                        }
                    )
                }
            }
            else -> state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiState.Loading,
    )

    init {
        load()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun load(isPullToRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isPullToRefresh) {
                _isRefreshing.value = true
            } else if (_rawState.value !is UiState.Success) {
                _rawState.value = UiState.Loading
            }

            var currentPage = 1
            var lastPage: Int
            val allTrainers = mutableListOf<TrainerDto>()
            var hasError = false
            var errorMessage = ""
            var errorCode: Int? = null

            do {
                when (val result = trainerRepository.getTrainers(page = currentPage)) {
                    is ApiResult.Success -> {
                        allTrainers.addAll(result.data.data)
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

            _rawState.value = if (hasError && allTrainers.isEmpty()) {
                UiState.Error(errorMessage, errorCode)
            } else {
                UiState.Success(allTrainers)
            }
            _isRefreshing.value = false
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerListViewModel(
                    trainerRepository = app.container.trainerRepository,
                    tokenManager = app.container.tokenManager,
                )
            }
        }
    }
}