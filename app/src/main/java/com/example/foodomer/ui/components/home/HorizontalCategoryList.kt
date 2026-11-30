package com.example.foodomer.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.database.entities.Category
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens

@Composable
fun HorizontalCategoryList(
    items: List<Category>,
    selectedCategoryId: Int? = null,
    onItemClick: (Category) -> Unit = {},
    onAddClick: () -> Unit = {},
    onDeleteItem: (Category) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        ListTitle(
            label = "Categories",
            modifier = Modifier.padding(horizontal = DEFAULT_PADDING),
            onAddClick = onAddClick,
            addContentDescription = "Add category"
        )
        Spacer(Modifier.height(6.dp))
        if (items.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = DEFAULT_PADDING, vertical = 4.dp)
            ) {
                items(items, key = { it.id }) { category ->
                    CategoryItem(
                        category = category,
                        isSelected = category.id == selectedCategoryId,
                        onClick = { onItemClick(category) },
                        onDelete = { onDeleteItem(category) }
                    )
                }
            }
        } else {
            Text(
                text = "No categories yet. Tap Add to create one!",
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = FoodomerThemeTokens.colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DEFAULT_PADDING, vertical = 12.dp)
            )
        }
    }
}
