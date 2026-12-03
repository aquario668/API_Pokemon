package com.example.api_pokemon.ui.screens.trainers
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.api_pokemon.data.remote.dto.PokemonDto
import com.example.api_pokemon.data.remote.dto.TrainerDto
import com.example.api_pokemon.ui.UiState
import com.example.api_pokemon.ui.components.ErrorView
import com.example.api_pokemon.ui.components.LevelBadge
import com.example.api_pokemon.ui.components.LoadingView
import com.example.api_pokemon.ui.components.PokemonSprite
import com.example.api_pokemon.ui.components.pokemonTypeColor
import com.example.api_pokemon.ui.theme.PokeTrainerTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatMemberSince(rawDate: String?): String {
    if (rawDate.isNullOrBlank()) return "—"
    return runCatching {
        val instant = Instant.parse(rawDate)
        val formatter = DateTimeFormatter.ofPattern("MM/yyyy", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
        formatter.format(instant)
    }.getOrElse {
        if (rawDate.length >= 7) {
            val year = rawDate.take(4)
            val month = rawDate.substring(5, 7)
            "$month/$year"
        } else {
            rawDate
        }
    }
}

private fun initialsForDetail(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerDetailScreen(
    id: Int,
    onBack: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
    viewModel: TrainerDetailViewModel = viewModel(factory = TrainerDetailViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTrainerId by viewModel.currentTrainerId.collectAsStateWithLifecycle()

    TrainerDetailContent(
        state = state,
        currentTrainerId = currentTrainerId,
        onBack = onBack,
        onRetry = viewModel::load,
        onPokemonClick = onPokemonClick,
        onEditProfile = onEditProfile,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerDetailContent(
    state: UiState<TrainerDto>,
    currentTrainerId: Int?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
) {
    val titleText = (state as? UiState.Success)?.data?.name ?: "Entrenador"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = titleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when (val s = state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorView(
                    message = s.message,
                    onRetry = onRetry,
                    actionLabel = if (s.code == 404) "Volver" else "Reintentar",
                )
                is UiState.Success -> {
                    val trainer = s.data
                    val isOwnProfile = currentTrainerId != null && trainer.id == currentTrainerId
                    val team = trainer.pokemon.orEmpty()
                    val totalPokemon = trainer.pokemonCount ?: team.size

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(88.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = initialsForDetail(trainer.name),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = trainer.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                AssistChip(
                                    onClick = {},
                                    label = { Text(trainer.region) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )

                                if (isOwnProfile) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FilledTonalButton(onClick = onEditProfile) {
                                        Text(text = "Editar perfil")
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = totalPokemon.toString(),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "Pokémon",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = formatMemberSince(trainer.createdAt),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "Entrenador desde MM/yyyy",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Equipo Pokémon",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        if (team.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                    ) {
                                        Text(
                                            text = "Este entrenador aún no tiene Pokémon registrados.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(team, key = { it.id }) { poke ->
                                val tint = pokemonTypeColor(poke.tipos.firstOrNull() ?: "normal")
                                    .copy(alpha = 0.16f)
                                ElevatedCard(
                                    onClick = { onPokemonClick(poke.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = tint,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(8.dp),
                                            ) {
                                                PokemonSprite(
                                                    spriteUrl = poke.spriteUrl,
                                                    contentDescription = poke.nombre,
                                                    size = 96.dp,
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = poke.nombre,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LevelBadge(text = "Nv. ${poke.nivel}")
                                    }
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
private fun TrainerDetailScreenPreview() {
    val sampleTrainer = TrainerDto(
        id = 1,
        name = "Ash Ketchum",
        email = "ash@example.com",
        region = "Kanto",
        pokemonCount = 2,
        pokemon = listOf(
            PokemonDto(1, 1, "Pikachu", "electric", 25, null),
            PokemonDto(2, 1, "Charizard", "fire,flying", 36, null),
        ),
        createdAt = "2026-03-15T10:00:00+00:00",
    )
    PokeTrainerTheme {
        TrainerDetailContent(
            state = UiState.Success(sampleTrainer),
            currentTrainerId = 1,
            onBack = {},
            onRetry = {},
            onPokemonClick = {},
            onEditProfile = {},
        )
    }
}