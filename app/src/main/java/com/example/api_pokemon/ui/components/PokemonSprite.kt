package com.example.api_pokemon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun PokemonSprite(
    spriteUrl: String?,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (!spriteUrl.isNullOrBlank()) {
            AsyncImage(
                model = spriteUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PokeballPlaceholder(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun PokeballPlaceholder(
    modifier: Modifier = Modifier,
    strokeColor: Color = MaterialTheme.colorScheme.outline,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = (size.minDimension * 0.05f).coerceAtLeast(2.dp.toPx())
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val radius = (size.minDimension - strokeWidth) / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(
            color = strokeColor,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth, pathEffect = dashEffect),
        )
        drawLine(
            color = strokeColor,
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = strokeWidth,
            pathEffect = dashEffect,
        )
        drawCircle(
            color = strokeColor,
            radius = radius * 0.24f,
            center = center,
            style = Stroke(width = strokeWidth),
        )
    }
}