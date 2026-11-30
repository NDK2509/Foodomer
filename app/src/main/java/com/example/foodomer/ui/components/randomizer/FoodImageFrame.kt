package com.example.foodomer.ui.components.randomizer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.shadow

@Composable
fun FoodImageFrame(
    uri: String? = "",
    contentDescription: String? = "Food photo",
    modifier: Modifier = Modifier,
    hasResult: Boolean = false,
    isSpinning: Boolean = false,
    categoryBadge: String? = null,
    foodName: String? = null,
    priceText: String? = null,
    restaurantName: String? = null,
    onClick: (() -> Unit)? = null
) {
    val extendedColors = FoodomerThemeTokens.colors
    val frameShape = RoundedCornerShape(28.dp)
    val radiusPx = with(LocalDensity.current) { 28.dp.toPx() }
    val primaryColor = MaterialTheme.colors.primary

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(hasResult, foodName) {
        if (hasResult) {
            popScale.snapTo(0.95f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.55f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            popScale.snapTo(1f)
        }
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            hasResult || isSpinning -> primaryColor
            else -> extendedColors.cardBorder
        },
        animationSpec = tween(220),
        label = "spotlightBorderColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 210.dp)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .shadow(
                color = if (hasResult || isSpinning) primaryColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.10f),
                offsetY = if (hasResult || isSpinning) 10.dp else 6.dp,
                blurRadius = if (hasResult || isSpinning) 24.dp else 14.dp,
                borderRadius = radiusPx
            )
            .clip(frameShape)
            .background(MaterialTheme.colors.surface)
            .border(
                width = if (hasResult || isSpinning) 2.dp else 1.dp,
                color = borderColor,
                shape = frameShape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )

        AnimatedContent(
            targetState = Triple(uri.orEmpty(), foodName.orEmpty(), isSpinning),
            transitionSpec = {
                if (targetState.third) {
                    (slideInVertically(tween(95)) { it / 2 } + fadeIn(tween(95))) togetherWith
                        (slideOutVertically(tween(80)) { -it / 2 } + fadeOut(tween(80)))
                } else {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                        fadeOut(tween(150))
                }
            },
            modifier = Modifier.fillMaxSize(),
            label = "foodSpotlightReveal"
        ) { (targetUri, _, _) ->
            FoodAsyncImage(
                uriString = targetUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom contrast scrim for clean typography overlay
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(148.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.84f)
                        )
                    )
                )
        )

        // Top badges row: Category pill + Price pill
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!categoryBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(CircleShape)
                        .background(MaterialTheme.colors.surface.copy(alpha = 0.92f))
                        .border(1.dp, extendedColors.cardBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = categoryBadge,
                        color = MaterialTheme.colors.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Spacer(Modifier)
            }

            if (!priceText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = priceText,
                        color = MaterialTheme.colors.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom spotlight dish info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            val kicker = when {
                isSpinning -> "SPINNING THE WHEEL..."
                hasResult -> "TODAY'S PICK"
                else -> "READY TO SPIN"
            }
            Text(
                text = kicker,
                color = if (hasResult || isSpinning) extendedColors.ctaGradientStart else Color.White.copy(alpha = 0.78f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = foodName?.takeIf { it.isNotBlank() }?.capitalize() ?: "Tap Spin or Shake",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!restaurantName.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = restaurantName,
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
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
            categoryBadge = "Noodles",
            foodName = "Pho Bo Dac Biet",
            priceText = "65.000 đ",
            restaurantName = "Pho Hoa Pasteur",
            modifier = Modifier.height(260.dp)
        )
    }
}
