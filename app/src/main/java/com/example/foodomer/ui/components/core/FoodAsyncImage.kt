package com.example.foodomer.ui.components.core

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.foodomer.R
import com.example.foodomer.ui.theme.FoodomerThemeTokens

/**
 * Safely loads a food image from a URI string (or shows a clean fallback illustration
 * when the URI is null, blank, or fails to decode).
 */
@Composable
fun FoodAsyncImage(
    uriString: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val trimmed = remember(uriString) { uriString?.trim().orEmpty() }
    val surfaceVariant = FoodomerThemeTokens.colors.surfaceVariant

    if (trimmed.isEmpty()) {
        Box(
            modifier = modifier.background(surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.plate),
                contentDescription = contentDescription,
                contentScale = ContentScale.Inside,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            )
        }
        return
    }

    val request = remember(trimmed, context) {
        ImageRequest.Builder(context)
            .data(trimmed)
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier.fillMaxSize().background(surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.plate),
                    contentDescription = null,
                    contentScale = ContentScale.Inside,
                    modifier = Modifier.fillMaxSize().padding(12.dp)
                )
            }
        },
        error = {
            Box(
                modifier = Modifier.fillMaxSize().background(surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.plate),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Inside,
                    modifier = Modifier.fillMaxSize().padding(12.dp)
                )
            }
        }
    )
}
