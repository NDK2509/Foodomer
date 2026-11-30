package com.example.foodomer.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.database.entities.Food
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens

@Composable
fun VerticalFoodList(
    items: List<Food>,
    modifier: Modifier = Modifier,
    categoryNamesById: Map<Int, String> = emptyMap(),
    pickCountsByFoodId: Map<Int, Int> = emptyMap(),
    emptyMessage: String = "No foods yet. Tap Add to save your first meal!",
    bottomContentPadding: Dp = 20.dp,
    onItemClick: (food: Food) -> Unit = {},
    onItemDelete: (food: Food) -> Unit = {},
    onAddClick: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ListTitle(
            label = "Foods",
            modifier = Modifier.padding(horizontal = DEFAULT_PADDING),
            onAddClick = onAddClick,
            addContentDescription = "Add food"
        )
        Spacer(Modifier.height(6.dp))
        if (items.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = DEFAULT_PADDING,
                    end = DEFAULT_PADDING,
                    top = 2.dp,
                    bottom = bottomContentPadding
                )
            ) {
                items(items, key = { it.id }) { food ->
                    FoodItem(
                        food = food,
                        categoryName = categoryNamesById[food.categoryId],
                        pickCount = pickCountsByFoodId[food.id] ?: 0,
                        onClick = { onItemClick(food) },
                        onDelete = { onItemDelete(food) }
                    )
                }
            }
        } else {
            Text(
                text = emptyMessage,
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = FoodomerThemeTokens.colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DEFAULT_PADDING, vertical = 28.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewFoodList() {
    FoodomerTheme {
        VerticalFoodList(
            items = listOf(
                Food(1, 1, "Bun Cha", 45000, "", "Grilled pork & noodles"),
                Food(2, 1, "Banh Mi", 25000, "", "Crispy baguette")
            ),
            categoryNamesById = mapOf(1 to "Lunch"),
            pickCountsByFoodId = mapOf(1 to 3)
        )
    }
}
