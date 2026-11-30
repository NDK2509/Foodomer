package com.example.foodomer.ui.components.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.database.entities.Food
import com.example.foodomer.ui.components.core.DeleteButton
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.thousandGroupByDot

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FoodItem(
    food: Food,
    modifier: Modifier = Modifier,
    categoryName: String? = null,
    pickCount: Int = 0,
    onClick: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var isLongPressed by remember(food.id) { mutableStateOf(false) }
    val colors = FoodomerThemeTokens.colors
    val cardShape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colors.surface)
            .border(1.dp, colors.cardBorder, cardShape)
            .combinedClickable(
                onClick = {
                    if (isLongPressed) {
                        isLongPressed = false
                    } else {
                        onClick()
                    }
                },
                onLongClick = {
                    isLongPressed = !isLongPressed
                }
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodAsyncImage(
            uriString = food.img,
            contentDescription = food.name,
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = food.name,
                color = MaterialTheme.colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${food.price.thousandGroupByDot()} đ",
                color = MaterialTheme.colors.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (!categoryName.isNullOrBlank()) {
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = categoryName,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Crossfade(
            targetState = isLongPressed,
            animationSpec = tween(durationMillis = 180),
            label = "foodItemActionCrossfade"
        ) { showDelete ->
            if (showDelete) {
                DeleteButton(
                    onDelete = {
                        isLongPressed = false
                        onDelete()
                    },
                    contentDescription = "Delete ${food.name}"
                )
            } else {
                val isNew = pickCount <= 0
                val pickLabel = if (isNew) "New" else "${pickCount}x"
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isNew) colors.cardAccent else colors.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pickLabel,
                        color = if (isNew) MaterialTheme.colors.primary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewFoodItem() {
    FoodomerTheme {
        FoodItem(
            food = Food(
                id = 1,
                categoryId = 1,
                name = "Pho Bo Ha Noi",
                price = 55000,
                img = "",
                description = "Hot beef noodle soup"
            ),
            categoryName = "Breakfast",
            pickCount = 4
        )
    }
}
