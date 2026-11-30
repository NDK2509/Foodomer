package com.example.foodomer.ui.components.randomizer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.shadow

object RandomizerStatus {
    const val FREE_STYLE = 0
    const val CATEGORY = 1
}

@Composable
fun RandomizerTab(
    selectedMode: Int = RandomizerStatus.FREE_STYLE,
    onSelectMode: (Int) -> Unit = {}
) {
    val tabIndex = if (selectedMode == RandomizerStatus.CATEGORY) 1 else 0
    val extendedColors = FoodomerThemeTokens.colors

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(extendedColors.surfaceVariant)
            .border(1.dp, extendedColors.cardBorder, CircleShape)
            .padding(4.dp)
    ) {
        val tabWidth = maxWidth / 2
        val targetOffset = tabWidth * tabIndex
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "randomizerTabPill"
        )

        Box(
            modifier = Modifier
                .width(tabWidth)
                .fillMaxHeight()
                .offset { IntOffset(x = animatedOffset.roundToPx(), y = 0) }
                .shadow(
                    color = Color.Black.copy(alpha = 0.08f),
                    offsetY = 2.dp,
                    blurRadius = 6.dp,
                    borderRadius = 999f
                )
                .clip(CircleShape)
                .background(MaterialTheme.colors.surface)
                .border(1.dp, extendedColors.cardBorder, CircleShape)
                .zIndex(1f)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabOption(
                label = "All Dishes",
                isSelected = tabIndex == 0,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode(RandomizerStatus.FREE_STYLE) }
            )
            TabOption(
                label = "By Category",
                isSelected = tabIndex == 1,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode(RandomizerStatus.CATEGORY) }
            )
        }
    }
}

@Composable
private fun TabOption(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val extendedColors = FoodomerThemeTokens.colors
    val textColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colors.primary else extendedColors.textSecondary,
        animationSpec = tween(180),
        label = "randomizerTabText"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .semantics {
                role = Role.Tab
                selected = isSelected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
            color = textColor
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RandomizerTabPreview() {
    FoodomerTheme {
        RandomizerTab(selectedMode = RandomizerStatus.CATEGORY)
    }
}
