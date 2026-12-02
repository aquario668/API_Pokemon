package com.example.api_pokemon.ui.screens.auth
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.api_pokemon.PokeTrainerApp
import com.example.api_pokemon.data.ApiResult
import com.example.api_pokemon.data.remote.dto.RegisterRequest
import com.example.api_pokemon.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val password: String = "",
    val passwordConfirmation: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val isRegistered: Boolean = false,
)

class RegisterViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(name = value, errorMessage = null, fieldErrors = it.fieldErrors - "name")
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(email = value, errorMessage = null, fieldErrors = it.fieldErrors - "email")
        }
    }

    fun onRegionChange(value: String) {
        _uiState.update {
            it.copy(region = value, errorMessage = null, fieldErrors = it.fieldErrors - "region")
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                errorMessage = null,
                fieldErrors = it.fieldErrors - "password" - "password_confirmation",
            )
        }
    }

    fun onPasswordConfirmationChange(value: String) {
        _uiState.update {
            it.copy(
                passwordConfirmation = value,
                errorMessage = null,
                fieldErrors = it.fieldErrors - "password_confirmation",
            )
        }
    }

    fun register() {
        val current = _uiState.value
        if (current.isLoading) return

        val name = current.name.trim()
        val email = current.email.trim()
        val localErrors = buildMap {
            if (name.isEmpty()) put("name", "El nombre es obligatorio")
            else if (name.length > 255) put("name", "Máximo 255 caracteres")

            if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                put("email", "Ingresa un correo válido")
            }
            if (current.password.length < 8) {
                put("password", "Mínimo 8 caracteres")
            }
            if (current.passwordConfirmation != current.password) {
                put("password_confirmation", "Las contraseñas no coinciden")
            }
        }
        if (localErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = localErrors) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
            val request = RegisterRequest(
                name = name,
                email = email,
                password = current.password,
                passwordConfirmation = current.passwordConfirmation,
                region = current.region,
            )
            when (val result = authRepository.register(request)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, isRegistered = true) }
                }
                is ApiResult.Error -> {
                    val mappedFields = result.fieldErrors.mapValues { it.value.firstOrNull().orEmpty() }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            fieldErrors = mappedFields,
                            errorMessage = if (mappedFields.isEmpty()) result.message else null,
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                RegisterViewModel(app.container.authRepository)
            }
        }
    }
}