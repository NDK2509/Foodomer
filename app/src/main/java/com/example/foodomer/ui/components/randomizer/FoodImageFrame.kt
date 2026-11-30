package com.example.foodomer.ui.components.randomizer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.shadow

@Composable
fun FoodImageFrame(
    uri: String? = "",
    contentDescription: String? = "Food photo",
    modifier: Modifier = Modifier,
    hasResult: Boolean = false,
    categoryBadge: String? = null
) {
    val extendedColors = FoodomerThemeTokens.colors
    val frameShape = RoundedCornerShape(26.dp)
    val radiusPx = with(LocalDensity.current) { 26.dp.toPx() }
    val primaryColor = MaterialTheme.colors.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.35f)
            .shadow(
                color = if (hasResult) primaryColor.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.08f),
                offsetY = if (hasResult) 10.dp else 6.dp,
                blurRadius = if (hasResult) 22.dp else 14.dp,
                borderRadius = radiusPx
            )
            .clip(frameShape)
            .background(MaterialTheme.colors.surface)
            .border(
                width = if (hasResult) 2.dp else 1.dp,
                color = if (hasResult) primaryColor else extendedColors.cardBorder,
                shape = frameShape
            )
    ) {
        AnimatedContent(
            targetState = uri.orEmpty(),
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.96f, animationSpec = tween(150))) togetherWith
                    fadeOut(tween(110))
            },
            modifier = Modifier.fillMaxSize(),
            label = "foodImageFrameReveal"
        ) { targetUri ->
            FoodAsyncImage(
                uriString = targetUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!categoryBadge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colors.surface.copy(alpha = 0.92f))
                    .border(1.dp, extendedColors.cardBorder, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = categoryBadge,
                    color = MaterialTheme.colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FoodImageFramePreview() {
    FoodomerTheme {
        FoodImageFrame(
            uri = "",
            hasResult = true,
            categoryBadge = "Breakfast"
        )
    }
}
