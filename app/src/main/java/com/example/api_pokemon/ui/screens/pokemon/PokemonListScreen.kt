package com.example.api_pokemon.ui.screens.pokemon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.ui.UiState
import com.example.api_pokemon.ui.components.ConfirmDialog
import com.example.api_pokemon.ui.components.EmptyView
import com.example.api_pokemon.ui.components.ErrorView
import com.example.api_pokemon.ui.components.LoadingView
import com.example.api_pokemon.ui.components.PokemonCard
import com.example.api_pokemon.ui.components.pokemonTypeLabel
import com.example.api_pokemon.ui.theme.PokeTrainerTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonListScreen(
    onPokemonClick: (Int) -> Unit,
    onAddClick: () -> Unit,
    viewModel: PokemonListViewModel = viewModel(factory = PokemonListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.load()
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    PokemonListContent(
        state = state,
        isRefreshing = isRefreshing,
        snackbarHostState = snackbarHostState,
        onRefresh = { viewModel.load(isPullToRefresh = true) },
        onPokemonClick = onPokemonClick,
        onAddClick = onAddClick,
        onConfirmRelease = viewModel::release,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonListContent(
    state: UiState<List<PokemonDto>>,
    isRefreshing: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onAddClick: () -> Unit,
    onConfirmRelease: (PokemonDto) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var selectedType by remember { mutableStateOf<String?>(null) }
    var pendingRelease by remember { mutableStateOf<PokemonDto?>(null) }

    val isExpandedFab by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }

    val totalCount = (state as? UiState.Success)?.data?.size ?: 0
    val subtitleText = if (totalCount == 1) {
        "1 Pokémon capturado"
    } else {
        "$totalCount Pokémon capturados"
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Mi equipo")
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar",
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                expanded = isExpandedFab,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(text = "Capturar") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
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
                            message = "Aún no has capturado ningún Pokémon",
                            actionLabel = "Capturar mi primer Pokémon",
                            onActionClick = onAddClick,
                        )
                    } else {
                        val availableTypes = remember(s.data) {
                            s.data.flatMap { it.tipos }.distinct()
                        }
                        val filteredList = remember(s.data, selectedType) {
                            val currentFilter = selectedType
                            if (currentFilter == null) {
                                s.data
                            } else {
                                s.data.filter { p -> p.tipos.any { it.equals(currentFilter, ignoreCase = true) } }
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item(key = "all") {
                                    FilterChip(
                                        selected = selectedType == null,
                                        onClick = { selectedType = null },
                                        label = { Text("Todos") },
                                    )
                                }
                                items(availableTypes, key = { it }) { type ->
                                    FilterChip(
                                        selected = selectedType == type,
                                        onClick = {
                                            selectedType = if (selectedType == type) null else type
                                        },
                                        label = { Text(pokemonTypeLabel(type)) },
                                    )
                                }
                            }

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 88.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(filteredList, key = { it.id }) { pokemon ->
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                                pendingRelease = pokemon
                                                false
                                            } else {
                                                false
                                            }
                                        },
                                    )

                                    LaunchedEffect(pendingRelease) {
                                        if (pendingRelease?.id != pokemon.id &&
                                            dismissState.currentValue != SwipeToDismissBoxValue.Settled
                                        ) {
                                            dismissState.reset()
                                        }
                                    }

                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = false,
                                        backgroundContent = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.errorContainer)
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = Alignment.CenterEnd,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Liberar",
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                )
                                            }
                                        },
                                    ) {
                                        PokemonCard(
                                            pokemon = pokemon,
                                            onClick = { onPokemonClick(pokemon.id) },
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

    val target = pendingRelease
    if (target != null) {
        ConfirmDialog(
            title = "¿Liberar a ${target.nombre}?",
            message = "Esta acción eliminará a ${target.nombre} de tu equipo.",
            confirmText = "Liberar",
            icon = Icons.Default.Delete,
            onConfirm = {
                val toRelease = target
                pendingRelease = null
                scope.launch { onConfirmRelease(toRelease) }
            },
            onDismiss = {
                pendingRelease = null
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PokemonListScreenPreview() {
    val sample = listOf(
        PokemonDto(
            id = 1,
            userId = 1,
            nombre = "Bulbasaur",
            tipo = "grass,poison",
            nivel = 5,
            spriteUrl = null,
        ),
        PokemonDto(
            id = 2,
            userId = 1,
            nombre = "Pikachu",
            tipo = "electric",
            nivel = 16,
            spriteUrl = null,
        ),
    )
    PokeTrainerTheme {
        PokemonListContent(
            state = UiState.Success(sample),
            isRefreshing = false,
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onPokemonClick = {},
            onAddClick = {},
            onConfirmRelease = {},
        )
    }
}