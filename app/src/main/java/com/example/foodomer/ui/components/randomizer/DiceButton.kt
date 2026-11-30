package com.example.foodomer.ui.components.randomizer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.foodomer.R
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.shadow

@Composable
fun DiceButton(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    isSpinning: Boolean = false,
    onClick: () -> Unit = {}
) {
    val spinAngle = if (isSpinning) {
        val infiniteTransition = rememberInfiniteTransition(label = "diceSpin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "diceAngle"
        )
        angle
    } else {
        0f
    }

    val scale by animateFloatAsState(
        targetValue = if (isSpinning) 0.92f else 1f,
        animationSpec = spring(),
        label = "diceScale"
    )
    val primaryColor = MaterialTheme.colors.primary
    val extendedColors = FoodomerThemeTokens.colors
    val gradientBrush = Brush.linearGradient(
        colors = listOf(extendedColors.ctaGradientStart, extendedColors.ctaGradientEnd)
    )

    Box(
        modifier = modifier
            .size(size + 16.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(primaryColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    color = primaryColor.copy(alpha = 0.38f),
                    offsetX = 0.dp,
                    offsetY = 6.dp,
                    blurRadius = 16.dp,
                    borderRadius = with(LocalDensity.current) { (size / 2).toPx() }
                )
                .clip(CircleShape)
                .background(gradientBrush)
                .semantics { role = Role.Button }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.icon_dice),
                contentDescription = if (isSpinning) "Randomizing food" else "Spin random food",
                tint = MaterialTheme.colors.onPrimary,
                modifier = Modifier
                    .size(size * 0.48f)
                    .graphicsLayer {
                        rotationZ = spinAngle
                    }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DiceButtonPreview() {
    FoodomerTheme {
        DiceButton()
    }
}
