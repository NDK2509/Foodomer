package com.example.foodomer.ui.components.randomhistory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.HistoryWithFood
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.formatTimeOnly
import com.example.foodomer.utils.thousandGroupByDot

@Composable
fun HistoryBlock(
    date: String,
    historyList: List<HistoryWithFood>,
    modifier: Modifier = Modifier,
    onItemClick: (HistoryWithFood) -> Unit = {}
) {
    val colors = FoodomerThemeTokens.colors
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = date,
            color = colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(MaterialTheme.colors.surface)
                .border(1.dp, colors.cardBorder, cardShape)
        ) {
            historyList.forEachIndexed { index, item ->
                HistoryElement(
                    history = item,
                    onClick = { onItemClick(item) }
                )
                if (index < historyList.lastIndex) {
                    Divider(
                        color = colors.divider,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryElement(
    history: HistoryWithFood,
    onClick: () -> Unit = {}
) {
    val time = formatTimeOnly(history.createdAt)
    val colors = FoodomerThemeTokens.colors
    val isArchived = history.food.deleted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isArchived, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodAsyncImage(
            uriString = history.food.img,
            contentDescription = history.food.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = history.food.name,
                color = if (isArchived) colors.textSecondary else MaterialTheme.colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${history.food.price.thousandGroupByDot()} đ",
                    color = MaterialTheme.colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isArchived) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Removed",
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Text(
            text = time,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = colors.textSecondary
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HistoryBlockPreview() {
    FoodomerTheme {
        HistoryBlock(
            date = "Mon, 30 Nov, 2026",
            historyList = listOf(
                HistoryWithFood(1, 1, 1732944000000L, Food(1, 1, "Pho Bo", 55000, "", "Beef noodle")),
                HistoryWithFood(2, 2, 1732940400000L, Food(2, 1, "Bun Cha", 45000, "", "Grilled pork", deleted = true))
            )
        )
    }
}
