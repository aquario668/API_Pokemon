package com.example.api_pokemon.ui.screens.pokemon

import android.net.http.HeaderBlock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.api_pokemon.data.repository.PokemonChange

@Composable
fun PokemonFormScreen(
    onBack: () -> Unit,
    onSaved: (Int) -> Unit,
    viewModel: PokemonFormViewModel = viewModel(factory = PokemonFormViewModel.Factory),

){
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedPokemonId) {
        state.savedPokemonId?.let {id -> onSaved(id)}    }
    PokemonFormContent(
        state = state,
        onBack = onBack,
        onNombreChange = viewModel::onNombreChange,
        onTipoChange = viewModel::onTipoChange,
        onNivelChange = viewModel::onNivelChange,
        onCapture = viewModel::capture,
    )
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonFormContent(
    state: PokemonFormUiState,
    onBack: () -> Unit,
    onNombreChange: (String) -> Unit,
    onTipoChange: (String)-> Unit,
    onNivelChange: (Int) -> Unit,
    onCapture: ()-> Unit,
){
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Capturar pokemon") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                },
            )
        },
    ) {
        padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)

        ) {
            OutlinedTextField(
                value = state.nombre,
                onValueChange = onNombreChange,
                label = { Text("Nombre") },
                isError = "nombre" in state.fieldErrors,
                supportingText = { state.fieldErrors["nombre"]?.let { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.tipo,
                onValueChange = onTipoChange,
                label = { Text("Tipo") },
                isError = "tipo" in state.fieldErrors,
                supportingText = {
                    Text(state.fieldErrors["tipo"] ?: "El tipo y la imagen se completan desde PokéAPI")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Nivel: ${state.nivel}", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = state.nivel.toFloat(),
                onValueChange = { onNivelChange(it.toInt()) },
                valueRange = 1f..100f,
                steps = 98,
            )

            state.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = onCapture,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Capturar")
                }
            }
        }
    }
}