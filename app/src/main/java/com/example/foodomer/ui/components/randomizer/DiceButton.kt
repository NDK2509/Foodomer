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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    size: Dp = 74.dp,
    isSpinning: Boolean = false,
    onClick: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val spinAngle: Float
    val haloScale: Float
    if (isSpinning) {
        val infiniteTransition = rememberInfiniteTransition(label = "diceSpin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "diceAngle"
        )
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480),
                repeatMode = RepeatMode.Reverse
            ),
            label = "diceHaloPulse"
        )
        spinAngle = angle
        haloScale = pulse
    } else {
        spinAngle = 0f
        haloScale = 1f
    }

    val targetScale = when {
        isPressed -> 0.90f
        isSpinning -> 0.94f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 450f
        ),
        label = "diceScale"
    )
    val primaryColor = MaterialTheme.colors.primary
    val extendedColors = FoodomerThemeTokens.colors
    val gradientBrush = Brush.linearGradient(
        colors = listOf(extendedColors.ctaGradientStart, extendedColors.ctaGradientEnd)
    )

    Box(
        modifier = modifier
            .size(size + 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size + 16.dp)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                }
                .clip(CircleShape)
                .background(primaryColor.copy(alpha = if (isSpinning) 0.22f else 0.14f))
        )

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    color = primaryColor.copy(alpha = 0.42f),
                    offsetX = 0.dp,
                    offsetY = 6.dp,
                    blurRadius = 18.dp,
                    borderRadius = with(LocalDensity.current) { (size / 2).toPx() }
                )
                .clip(CircleShape)
                .background(gradientBrush)
                .semantics { role = Role.Button }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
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
