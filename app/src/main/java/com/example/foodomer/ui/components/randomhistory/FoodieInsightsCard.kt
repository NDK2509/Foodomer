package com.example.foodomer.ui.components.randomhistory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.FoodieInsights
import com.example.foodomer.utils.capitalize
import java.util.Locale

@Composable
fun FoodieInsightsCard(
    insights: FoodieInsights,
    modifier: Modifier = Modifier
) {
    val extendedColors = FoodomerThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colors.surface)
            .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Foodie Insights (7 Days)",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colors.onSurface
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(extendedColors.cardAccent)
                    .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                val streakText = if (insights.activeDayStreak == 1) {
                    "1 day streak"
                } else {
                    "${insights.activeDayStreak} days streak"
                }
                Text(
                    text = streakText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.onSurface
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InsightMetricTile(
                label = "7-Day Spend",
                value = "${formatLongWithDots(insights.weeklySpend)} đ",
                subLabel = "${insights.weeklyPickCount} picks",
                modifier = Modifier.weight(1f)
            )
            InsightMetricTile(
                label = "Avg / Pick",
                value = "${formatLongWithDots(insights.weeklyAverageSpend)} đ",
                subLabel = "past 7 days",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InsightMetricTile(
                label = "Top Dish",
                value = insights.mostPickedFoodName?.capitalize() ?: "—",
                subLabel = if (insights.mostPickedCount > 0) "${insights.mostPickedCount}x picked" else "No picks",
                modifier = Modifier.weight(1f)
            )
            InsightMetricTile(
                label = "Favorite Category",
                value = insights.favoriteCategoryName ?: "—",
                subLabel = if (insights.favoriteCategoryCount > 0) "${insights.favoriteCategoryCount}x picked" else "No category",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InsightMetricTile(
    label: String,
    value: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    val extendedColors = FoodomerThemeTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(extendedColors.surfaceVariant)
            .padding(12.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = extendedColors.textSecondary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subLabel,
            fontSize = 11.sp,
            color = MaterialTheme.colors.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatLongWithDots(amount: Long): String {
    return String.format(Locale.US, "%,d", amount).replace(",", ".")
}
