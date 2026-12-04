package com.example.api_pokemon.ui.screens.trainers
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.data.remote.dto.TrainerDto
import com.example.api_pokemon.ui.UiState
import com.example.api_pokemon.ui.components.EmptyView
import com.example.api_pokemon.ui.components.ErrorView
import com.example.api_pokemon.ui.components.LoadingView
import com.example.api_pokemon.ui.components.TrainerCard
import com.example.api_pokemon.ui.theme.PokeTrainerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerListScreen(
    onTrainerClick: (Int) -> Unit,
    viewModel: TrainerListViewModel = viewModel(factory = TrainerListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val currentTrainerId by viewModel.currentTrainerId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    TrainerListContent(
        state = state,
        searchQuery = searchQuery,
        isRefreshing = isRefreshing,
        currentTrainerId = currentTrainerId,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onRefresh = { viewModel.load(isPullToRefresh = true) },
        onTrainerClick = onTrainerClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerListContent(
    state: UiState<List<TrainerDto>>,
    searchQuery: String,
    isRefreshing: Boolean,
    currentTrainerId: Int?,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onTrainerClick: (Int) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Entrenadores") },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = { Text("Buscar por nombre o región…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (val s = state) {
                    UiState.Loading -> LoadingView()
                    is UiState.Error -> ErrorView(
                        message = s.message,
                        onRetry = onRefresh,
                    )
                    is UiState.Success -> {
                        if (s.data.isEmpty()) {
                            EmptyView(
                                message = if (searchQuery.isBlank()) {
                                    "No hay entrenadores registrados"
                                } else {
                                    "No se encontraron entrenadores con \"$searchQuery\""
                                },
                                actionLabel = if (searchQuery.isBlank()) "Actualizar" else "Limpiar filtro",
                                onActionClick = {
                                    if (searchQuery.isBlank()) onRefresh() else onSearchQueryChange("")
                                },
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(s.data, key = { it.id }) { trainer ->
                                    TrainerCard(
                                        trainer = trainer,
                                        currentTrainerId = currentTrainerId,
                                        onClick = { onTrainerClick(trainer.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TrainerListScreenPreview() {
    val trainers = listOf(
        TrainerDto(
            id = 1,
            name = "Ash Ketchum",
            email = "ash@example.com",
            region = "Kanto",
            pokemonCount = 2,
            pokemon = listOf(
                PokemonDto(1, 1, "Pikachu", "electric", 16, null),
                PokemonDto(2, 1, "Bulbasaur", "grass,poison", 10, null),
            ),
        ),
        TrainerDto(
            id = 2,
            name = "Misty",
            email = "misty@example.com",
            region = "Johto",
            pokemonCount = 0,
            pokemon = emptyList(),
        ),
    )
    PokeTrainerTheme {
        TrainerListContent(
            state = UiState.Success(trainers),
            searchQuery = "",
            isRefreshing = false,
            currentTrainerId = 1,
            onSearchQueryChange = {},
            onRefresh = {},
            onTrainerClick = {},
        )
    }
}