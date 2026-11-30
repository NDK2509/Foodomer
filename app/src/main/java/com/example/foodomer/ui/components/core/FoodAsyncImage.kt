package com.example.foodomer.ui.components.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.foodomer.ui.theme.FoodomerThemeTokens

/**
 * Safely loads a food image from a URI string, or renders the default orange "Foodomer ."
 * placeholder when the URI is null, blank, loading, or fails to decode.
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

    if (trimmed.isEmpty()) {
        FoodomerDefaultImagePlaceholder(
            contentDescription = contentDescription,
            modifier = modifier
        )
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
            FoodomerDefaultImagePlaceholder(
                contentDescription = null,
                modifier = Modifier.fillMaxSize()
            )
        },
        error = {
            FoodomerDefaultImagePlaceholder(
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

@Composable
private fun FoodomerDefaultImagePlaceholder(
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val extendedColors = FoodomerThemeTokens.colors
    val semanticsModifier = if (!contentDescription.isNullOrBlank()) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier
            .then(semanticsModifier)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        extendedColors.cardAccent,
                        extendedColors.cardAccentBorder.copy(alpha = 0.45f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )

        val minDim = min(maxWidth, maxHeight)
        val fontSize = when {
            minDim < 56.dp -> 8.sp
            minDim < 84.dp -> 11.sp
            minDim < 150.dp -> 17.sp
            else -> 28.sp
        }

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colors.onSurface)) {
                    append("Foodomer")
                }
                withStyle(SpanStyle(color = MaterialTheme.colors.primary)) {
                    append(".")
                }
            },
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            maxLines = 1,
            softWrap = false
        )
    }
}
