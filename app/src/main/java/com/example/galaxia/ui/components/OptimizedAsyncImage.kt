package com.example.galaxia.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.galaxia.ui.theme.GalaxiaGray
import com.example.galaxia.ui.theme.GalaxiaSurfaceElevated

/**
 * Componente otimizado para carregamento de imagens em duas etapas:
 * 1. Carrega primeiro a imagem de menor tamanho / resolução (não HD).
 * 2. Assim que a imagem não HD for carregada, inicia o carregamento da imagem em alta definição (HD) em segundo plano,
 *    mantendo a versão leve visível até a HD concluir.
 */
@Composable
fun OptimizedAsyncImage(
    lowResUrl: String?,
    highResUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current

    val validLowRes = lowResUrl?.takeIf { it.isNotBlank() }
    val validHighRes = highResUrl?.takeIf { it.isNotBlank() && it != validLowRes }

    if (validLowRes == null && validHighRes == null) {
        Box(modifier = modifier.background(GalaxiaSurfaceElevated))
        return
    }

    if (validHighRes == null) {
        SingleStageAsyncImage(
            url = validLowRes!!,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else if (validLowRes == null) {
        SingleStageAsyncImage(
            url = validHighRes,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        // Duas etapas: carrega validLowRes primeiro e depois validHighRes
        var lowResState by remember(validLowRes) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
        var highResState by remember(validHighRes) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

        val lowResPainter = rememberAsyncImagePainter(
            model = ImageRequest.Builder(context)
                .data(validLowRes)
                .crossfade(true)
                .build(),
            onState = { state -> lowResState = state }
        )

        val isLowResFinished = lowResState is AsyncImagePainter.State.Success || lowResState is AsyncImagePainter.State.Error

        // Inicia o pedido da imagem HD assim que a imagem leve finalizar (sucesso ou erro)
        val highResModel = remember(context, validHighRes, isLowResFinished) {
            if (isLowResFinished) {
                ImageRequest.Builder(context)
                    .data(validHighRes)
                    .crossfade(true)
                    .build()
            } else {
                null
            }
        }

        val highResPainter = rememberAsyncImagePainter(
            model = highResModel,
            onState = { state -> highResState = state }
        )

        val isHighResSuccess = highResState is AsyncImagePainter.State.Success
        val isAnySuccess = isHighResSuccess || lowResState is AsyncImagePainter.State.Success
        val isFinalError = lowResState is AsyncImagePainter.State.Error &&
            highResState is AsyncImagePainter.State.Error

        if (isFinalError) {
            ImageErrorPlaceholder(modifier = modifier)
            return
        }

        val painterToDraw: Painter = when {
            isHighResSuccess -> highResPainter
            lowResState is AsyncImagePainter.State.Success -> lowResPainter
            else -> lowResPainter
        }

        val imageModifier = if (!isAnySuccess) {
            modifier.shimmerEffect()
        } else {
            modifier.background(GalaxiaSurfaceElevated)
        }

        Image(
            painter = painterToDraw,
            contentDescription = contentDescription,
            modifier = imageModifier,
            contentScale = contentScale
        )
    }
}

@Composable
private fun SingleStageAsyncImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale
) {
    val context = LocalContext.current
    var imageState by remember(url) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(url)
            .crossfade(true)
            .build(),
        onState = { imageState = it }
    )

    if (imageState is AsyncImagePainter.State.Error) {
        ImageErrorPlaceholder(modifier = modifier)
        return
    }

    val imageModifier = if (imageState is AsyncImagePainter.State.Loading || imageState is AsyncImagePainter.State.Empty) {
        modifier.shimmerEffect()
    } else {
        modifier.background(GalaxiaSurfaceElevated)
    }

    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = imageModifier,
        contentScale = contentScale
    )
}

@Composable
private fun ImageErrorPlaceholder(modifier: Modifier) {
    Box(
        modifier = modifier.background(GalaxiaSurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.BrokenImage,
            contentDescription = null,
            tint = GalaxiaGray.copy(alpha = 0.45f),
            modifier = Modifier.size(32.dp)
        )
    }
}
