package com.example.foodomer.ui.components.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens

data class Option<V>(
    val name: String,
    val value: V
)

@Composable
fun <V> ScrollSelectionBox(
    options: List<Option<V>>,
    onValueChange: (V) -> Unit,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    selectedValue: V? = null,
    activeColor: Color = MaterialTheme.colors.primary,
    inactiveColor: Color = FoodomerThemeTokens.colors.textSecondary,
    orientation: Orientation = Orientation.Vertical
) {
    if (options.isEmpty()) {
        Box(
            modifier = modifier.padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No options available",
                color = inactiveColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        return
    }

    val selectedIndex = if (selectedValue != null) {
        options.indexOfFirst { it.value == selectedValue }.takeIf { it >= 0 } ?: 0
    } else {
        0
    }

    // Ensure callers receive a valid default selection when none is selected yet.
    LaunchedEffect(options, selectedValue) {
        val targetIdx = if (selectedValue != null) {
            options.indexOfFirst { it.value == selectedValue }
        } else {
            -1
        }
        if (selectedValue == null || targetIdx < 0) {
            onValueChange(options[0].value)
        }
    }

    when (orientation) {
        Orientation.Horizontal -> {
            val listState = rememberLazyListState()
            LaunchedEffect(selectedIndex, options.size) {
                if (selectedIndex in options.indices) {
                    listState.animateScrollToItem(selectedIndex)
                }
            }

            LazyRow(
                state = listState,
                modifier = modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = DEFAULT_PADDING),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(
                    items = options,
                    key = { index, option -> option.value ?: "opt_$index" }
                ) { index, option ->
                    SelectionChip(
                        label = option.name,
                        isSelected = index == selectedIndex,
                        activeColor = activeColor,
                        inactiveColor = inactiveColor,
                        textModifier = textModifier,
                        onClick = { onValueChange(option.value) }
                    )
                }
            }
        }

        Orientation.Vertical -> {
            val extendedColors = FoodomerThemeTokens.colors
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colors.surface)
                    .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    options.forEachIndexed { index, option ->
                        SelectionChip(
                            label = option.name,
                            isSelected = index == selectedIndex,
                            activeColor = activeColor,
                            inactiveColor = inactiveColor,
                            textModifier = textModifier,
                            onClick = { onValueChange(option.value) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionChip(
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    textModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    val bgColor = if (isSelected) extendedColors.cardAccent else MaterialTheme.colors.surface
    val borderColor = if (isSelected) activeColor else extendedColors.cardBorder
    val borderWidth = if (isSelected) 1.5.dp else 1.dp

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .semantics {
                role = Role.Tab
                selected = isSelected
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(borderWidth, borderColor, CircleShape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (isSelected) activeColor else inactiveColor,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                modifier = textModifier
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewScrollSelectionBox() {
    FoodomerTheme {
        ScrollSelectionBox(
            options = listOf(
                Option("Breakfast", 1),
                Option("Lunch", 2),
                Option("Dinner", 3),
                Option("Snacks", 4)
            ),
            selectedValue = 2,
            onValueChange = {},
            orientation = Orientation.Horizontal
        )
    }
}
