package com.example.foodomer.utils

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

fun Modifier.rotateWithAnimation(
    degTo: Float,
    duration: Int = 500,
    easing: Easing = FastOutSlowInEasing
): Modifier = composed {
    val rotateState by animateFloatAsState(
        targetValue = degTo,
        animationSpec = tween(
            durationMillis = duration,
            easing = easing
        ),
        label = "rotateWithAnimation"
    )

    this.graphicsLayer {
        rotationZ = rotateState
    }
}

fun Modifier.flipInfinite(duration: Int = 600, delay: Int = 200): Modifier = composed {
    val infiniteTransition = rememberInfiniteTransition(label = "flipInfinite")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = duration,
                delayMillis = delay,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "flipRotationY"
    )

    this.graphicsLayer {
        rotationY = rotation
        cameraDistance = 12f * density
    }
}

fun Modifier.blink(duration: Int = 650, delay: Int = 0): Modifier = composed {
    val infiniteTransition = rememberInfiniteTransition(label = "blink")
    val opacity by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = duration,
                delayMillis = delay,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blinkAlpha"
    )

    this.graphicsLayer {
        alpha = opacity
    }
}

fun Modifier.slideByOffsetX(
    offsetXTo: Dp,
    duration: Int = 300,
    easing: Easing = FastOutSlowInEasing,
    useSpring: Boolean = true
): Modifier = composed {
    val offsetX by animateDpAsState(
        targetValue = offsetXTo,
        animationSpec = if (useSpring) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            tween(durationMillis = duration, easing = easing)
        },
        label = "slideByOffsetX"
    )
    this.offset {
        IntOffset(x = offsetX.roundToPx(), y = 0)
    }
}
