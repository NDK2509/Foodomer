package com.example.foodomer.ui.components.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foodomer.database.entities.Category
import com.example.foodomer.ui.theme.CategoryIcon
import com.example.foodomer.ui.theme.DEFAULT_PADDING

@Composable
fun HorizontalCategoryList(
    items: List<Category>,
    selectedCategoryId: Int? = null,
    onSelectAll: () -> Unit = {},
    onItemClick: (Category) -> Unit = {}
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = DEFAULT_PADDING, vertical = 2.dp)
    ) {
        item(key = "all") {
            CategoryFilterChip(
                label = "All",
                iconResId = CategoryIcon.UTENSILS.resId,
                isSelected = selectedCategoryId == null,
                onClick = onSelectAll
            )
        }
        items(items, key = { it.id }) { category ->
            val icon = CategoryIcon.fromKey(category.icon)
            CategoryFilterChip(
                label = category.name,
                iconResId = icon.resId,
                isSelected = category.id == selectedCategoryId,
                onClick = { onItemClick(category) }
            )
        }
    }
}
