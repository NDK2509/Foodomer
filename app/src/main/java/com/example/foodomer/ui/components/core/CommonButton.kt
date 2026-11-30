package com.example.foodomer.ui.components.core

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.foodomer.R
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens

@Composable
fun CommonButton(
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    textStyle: TextStyle = LocalTextStyle.current,
    onClick: () -> Unit = {},
    label: String = "",
    icon: (@Composable () -> Unit)? = null,
    reversedColor: Boolean = false,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fillMaxWidth: Boolean = false
) {
    val isInteractive = enabled && !isLoading
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && isInteractive) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "commonButtonPressScale"
    )

    val extendedColors = FoodomerThemeTokens.colors
    val contentColor = if (reversedColor) MaterialTheme.colors.primary else MaterialTheme.colors.onPrimary
    val useGradient = !reversedColor && isInteractive
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(extendedColors.ctaGradientStart, extendedColors.ctaGradientEnd)
    )
    val fallbackBackgroundColor = when {
        reversedColor -> MaterialTheme.colors.surface
        !isInteractive -> MaterialTheme.colors.primary.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    val widthModifier = if (fillMaxWidth) {
        Modifier.fillMaxWidth()
    } else {
        Modifier.widthIn(min = 210.dp, max = 300.dp)
    }

    Button(
        onClick = onClick,
        enabled = isInteractive,
        interactionSource = interactionSource,
        modifier = modifier
            .then(widthModifier)
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = CircleShape,
        border = if (reversedColor) BorderStroke(1.5.dp, MaterialTheme.colors.primary) else null,
        elevation = ButtonDefaults.elevation(
            defaultElevation = if (reversedColor) 0.dp else 4.dp,
            pressedElevation = if (reversedColor) 0.dp else 2.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (useGradient) Color.Transparent else fallbackBackgroundColor,
            contentColor = contentColor,
            disabledBackgroundColor = if (reversedColor) {
                MaterialTheme.colors.surface.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colors.primary.copy(alpha = 0.45f)
            },
            disabledContentColor = contentColor.copy(alpha = 0.72f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .then(
                    if (useGradient) Modifier.background(gradientBrush, CircleShape)
                    else Modifier
                )
                .padding(horizontal = 22.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val resolvedContentColor = if (isInteractive) contentColor else contentColor.copy(alpha = 0.72f)
            CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = resolvedContentColor,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = label,
                        modifier = textModifier,
                        textAlign = TextAlign.Center,
                        color = resolvedContentColor,
                        style = textStyle.merge(TextStyle(fontWeight = FontWeight.Bold))
                    )
                    if (icon != null) {
                        Spacer(Modifier.width(8.dp))
                        icon()
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CommonButtonPreview() {
    FoodomerTheme {
        CommonButton(
            label = "Let's start!",
            icon = {
                Icon(
                    painter = painterResource(R.drawable.icon_arrow_forward),
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(20.dp)
                )
            }
        )
    }
}
