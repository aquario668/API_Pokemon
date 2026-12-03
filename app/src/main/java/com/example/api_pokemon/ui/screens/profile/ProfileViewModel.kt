package com.example.api_pokemon.ui.screens.profile

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.data.ApiResult
import com.example.api_pokemon.data.local.TokenManager
import com.example.api_pokemon.data.remote.dto.TrainerDto
import com.example.api_pokemon.data.remote.dto.UpdateTrainerRequest
import com.example.api_pokemon.data.repository.AuthRepository
import com.example.api_pokemon.data.repository.TrainerRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val trainer: TrainerDto? = null,
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val errorMessage: String? = null,
    val sessionClosed: Boolean = false,
    val accountDeleted: Boolean = false,
) {
    val nameModified: Boolean get() = trainer != null && name.trim() != trainer.name
    val emailModified: Boolean get() = trainer != null && email.trim() != trainer.email
    val regionModified: Boolean get() = trainer != null && region != trainer.region
    val hasChanges: Boolean get() = nameModified || emailModified || regionModified
}

class ProfileViewModel(
    private val trainerRepository: TrainerRepository,
    private val authRepository: AuthRepository,
    private val tokenManager: TokenManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            val myId = tokenManager.trainerId.first()
            if (myId == null) {
                _uiState.update { it.copy(isLoading = false, sessionClosed = true) }
                return@launch
            }
            when (val result = trainerRepository.getTrainer(myId)) {
                is ApiResult.Success -> {
                    val t = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            trainer = t,
                            name = t.name,
                            email = t.email,
                            region = t.region,
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, loadError = result.message) }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null, fieldErrors = it.fieldErrors - "name") }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null, fieldErrors = it.fieldErrors - "email") }
    }

    fun onRegionChange(value: String) {
        _uiState.update { it.copy(region = value, errorMessage = null, fieldErrors = it.fieldErrors - "region") }
    }

    fun saveChanges() {
        val current = _uiState.value
        val trainer = current.trainer ?: return
        if (current.isSaving || !current.hasChanges) return

        val trimmedName = current.name.trim()
        val trimmedEmail = current.email.trim()
        val localErrors = buildMap {
            if (trimmedName.isEmpty()) put("name", "El nombre es obligatorio")
            if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                put("email", "Ingresa un correo válido")
            }
        }
        if (localErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = localErrors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, fieldErrors = emptyMap()) }
            val request = UpdateTrainerRequest(
                name = if (current.nameModified) trimmedName else null,
                email = if (current.emailModified) trimmedEmail else null,
                region = if (current.regionModified) current.region else null,
            )
            when (val result = trainerRepository.update(trainer.id, request)) {
                is ApiResult.Success -> {
                    val updated = result.data
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            trainer = updated,
                            name = updated.name,
                            email = updated.email,
                            region = updated.region,
                        )
                    }
                    _messages.emit("Perfil actualizado")
                }
                is ApiResult.Error -> {
                    val mapped = result.fieldErrors.mapValues { e -> e.value.firstOrNull().orEmpty() }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            fieldErrors = mapped,
                            errorMessage = if (mapped.isEmpty()) result.message else null,
                        )
                    }
                }
            }
        }
    }
    fun logout() {
        val current = _uiState.value
        if (current.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            authRepository.logout() // borra el token local aunque falle la red
            _uiState.update { it.copy(isSaving = false, sessionClosed = true) }
        }
    }
    fun deleteAccount() {
        val current = _uiState.value
        val trainer = current.trainer ?: return
        if (current.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            when (val result = trainerRepository.delete(trainer.id)) {
                is ApiResult.Success -> {
                    tokenManager.clear()
                    _uiState.update {
                        it.copy(isSaving = false, accountDeleted = true, sessionClosed = true)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSaving = false, errorMessage = result.message) }
                    _messages.emit(result.message)
                }
            }
        }
    }
    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                ProfileViewModel(
                    trainerRepository = app.container.trainerRepository,
                    authRepository = app.container.authRepository,
                    tokenManager = app.container.tokenManager,
                )
            }
        }
    }
}