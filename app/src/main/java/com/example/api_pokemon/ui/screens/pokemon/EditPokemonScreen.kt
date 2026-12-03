package com.example.api_pokemon.ui.screens.pokemon

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.ui.theme.PokeTrainerTheme

@Composable
fun EditPokemonScreen(
    id: Int,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditPokemonViewModel = viewModel(factory = EditPokemonViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    LaunchedEffect(state.forbiddenError) {
        if (state.forbiddenError) {
            Toast.makeText(
                context,
                "No puedes editar un Pokémon de otro entrenador",
                Toast.LENGTH_SHORT,
            ).show()
            onBack()
        }
    }

    BackHandler(enabled = state.hasChanges) {
        showDiscardDialog = true
    }

    val handleBack = {
        if (state.hasChanges) showDiscardDialog = true else onBack()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            icon = {
                Icon(
                    Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text("¿Descartar cambios?") },
            text = { Text("Tienes cambios sin guardar. Si sales ahora se perderán.") },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Seguir editando")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Descartar")
                }
            },
        )
    }

    EditPokemonContent(
        state = state,
        onBack = handleBack,
        onRetryLoad = viewModel::loadPokemon,
        onNombreChange = viewModel::onNombreChange,
        onTipoChange = viewModel::onTipoChange,
        onNivelChange = viewModel::onNivelChange,
        onAdjustLevel = viewModel::adjustLevel,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPokemonContent(
    state: EditPokemonUiState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onNombreChange: (String) -> Unit,
    onTipoChange: (String) -> Unit,
    onNivelChange: (Int) -> Unit,
    onAdjustLevel: (Int) -> Unit,
    onSave: () -> Unit,
) {
    val title = state.original?.let { "Editar ${it.nombre}" } ?: "Editar Pokémon"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isInitialLoading -> {
                Box(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            state.loadError != null -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = state.loadError,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onBack) { Text("Volver") }
                        FilledTonalButton(onClick = onRetryLoad) { Text("Reintentar") }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(96.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val spriteUrl = state.original?.spriteUrl
                            if (!spriteUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = spriteUrl,
                                    contentDescription = state.nombre,
                                    modifier = Modifier.size(76.dp),
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.CatchingPokemon,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.nombre,
                        onValueChange = onNombreChange,
                        label = { Text("Nombre") },
                        isError = "nombre" in state.fieldErrors,
                        supportingText = {
                            when {
                                "nombre" in state.fieldErrors -> Text(state.fieldErrors["nombre"].orEmpty())
                                state.nombreModified -> Text("Modificado")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = state.tipo,
                        onValueChange = onTipoChange,
                        label = { Text("Tipo") },
                        isError = "tipo" in state.fieldErrors,
                        supportingText = {
                            when {
                                "tipo" in state.fieldErrors -> Text(state.fieldErrors["tipo"].orEmpty())
                                state.tipoModified -> Text("Modificado")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Nivel", style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                ) {
                                    val origLevel = state.original?.nivel ?: state.nivel
                                    val badgeText = if (state.nivelModified) {
                                        "$origLevel → ${state.nivel}"
                                    } else {
                                        "Nv. ${state.nivel}"
                                    }
                                    Text(
                                        text = badgeText,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Slider(
                                value = state.nivel.toFloat(),
                                onValueChange = { onNivelChange(it.toInt()) },
                                valueRange = 1f..100f,
                                steps = 98,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onAdjustLevel(-1) },
                                    enabled = state.nivel > 1,
                                    modifier = Modifier.weight(1f),
                                ) { Text("-1") }

                                OutlinedButton(
                                    onClick = { onAdjustLevel(1) },
                                    enabled = state.nivel < 100,
                                    modifier = Modifier.weight(1f),
                                ) { Text("+1") }

                                OutlinedButton(
                                    onClick = { onAdjustLevel(5) },
                                    enabled = state.nivel < 100,
                                    modifier = Modifier.weight(1f),
                                ) { Text("+5") }
                            }
                        }
                    }

                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }

                    Button(
                        onClick = onSave,
                        enabled = !state.isLoading && state.hasChanges,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar cambios")
                        }
                    }

                    if (state.hasChanges) {
                        val label = if (state.changesCount == 1) {
                            "1 cambio sin guardar"
                        } else {
                            "${state.changesCount} cambios sin guardar"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditPokemonPreview() {
    PokeTrainerTheme {
        EditPokemonContent(
            state = EditPokemonUiState(
                nombre = "Ivysaur",
                tipo = "grass,poison",
                nivel = 16,
                isInitialLoading = false,
                original = PokemonDto(
                    id = 1,
                    userId = 1,
                    nombre = "Bulbasaur",
                    tipo = "grass,poison",
                    nivel = 5,
                    spriteUrl = null,
                ),
            ),
            onBack = {},
            onRetryLoad = {},
            onNombreChange = {},
            onTipoChange = {},
            onNivelChange = {},
            onAdjustLevel = {},
            onSave = {},
        )
    }
}
