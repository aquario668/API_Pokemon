package com.example.api_pokemon.ui.screens.pokemon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.ui.UiState
import com.example.api_pokemon.ui.components.ConfirmDialog
import com.example.api_pokemon.ui.components.ErrorView
import com.example.api_pokemon.ui.components.LevelBadge
import com.example.api_pokemon.ui.components.LoadingView
import com.example.api_pokemon.ui.components.PokemonSprite
import com.example.api_pokemon.ui.components.TypeChip


@Composable
fun PokemonDetailScreen(
    id: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTrainerClick: (Int) -> Unit,
    viewModel: PokemonDetailViewModel = viewModel(factory = PokemonDetailViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isOwner by viewModel.isOwner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showReleaseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.released.collect { onBack() }
    }

    if (showReleaseDialog) {
        ConfirmDialog(
            title = "¿Liberar Pokemon?",
            message = "Esta accion no se puede deshacer.",
            confirmText = "Liberar",
            onConfirm = {
                showReleaseDialog = false
                viewModel.release()
            },
            onDismiss = { showReleaseDialog = false },
        )
    }
    PokemonDetailContent(
        state = state,
        isOwner = isOwner,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = viewModel::load,
        onEdit = onEdit,
        onRelease = { showReleaseDialog = true },
        onTrainerClick = onTrainerClick,
    )

}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonDetailContent(
    state: UiState<PokemonDto>,
    isOwner: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEdit: () -> Unit,
    onRelease: () -> Unit,
    onTrainerClick: (Int) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (isOwner) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar")
                        }
                        IconButton(onClick = onRelease) {
                            Icon(Icons.Default.Delete, contentDescription = "Liberar")
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error ->
                    if (s.code == 404) ErrorView("Este Pokemon ya no existe", onRetry = onBack, actionLabel = "Volver")
                    else ErrorView(s.message, onRetry = onRetry)
                is UiState.Success -> PokemonDetailBody(s.data, onTrainerClick)
            }
        }
    }
}
@Composable
private fun PokemonDetailBody(
    pokemon: PokemonDto,
    onTrainerClick: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PokemonSprite(
            spriteUrl = pokemon.spriteUrl,
            contentDescription = pokemon.nombre,
            size = 168.dp,
        )

        Text(pokemon.nombre, style = MaterialTheme.typography.headlineMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pokemon.tipos.forEach { tipo -> TypeChip(tipo) }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nivel", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    LevelBadge("${pokemon.nivel} / 100")
                }
                LinearProgressIndicator(
                    progress = { pokemon.nivel / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        pokemon.trainer?.let { trainer ->
            OutlinedCard(
                onClick = { onTrainerClick(pokemon.userId) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                ListItem(
                    headlineContent = { Text(trainer.name) },
                    supportingContent = { Text("Entrenador · ${trainer.region}") },
                )
            }
        }
    }
}