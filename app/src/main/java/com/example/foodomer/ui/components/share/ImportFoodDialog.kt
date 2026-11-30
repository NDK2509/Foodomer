package com.example.foodomer.ui.components.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.example.foodomer.share.FoodSharePayload
import com.example.foodomer.ui.components.core.CommonDialog
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.thousandGroupByDot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportFoodDialog(
    payload: FoodSharePayload?,
    isImporting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (payload == null) return

    val extendedColors = FoodomerThemeTokens.colors

    CommonDialog(
        isOpen = true,
        isDestructive = false,
        confirmEnabled = !isImporting,
        dismissEnabled = !isImporting,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        dismissText = {
            Text(
                text = "Cancel",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurface
            )
        },
        confirmText = {
            Text(
                text = if (isImporting) "Importing..." else "Import Dish",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onPrimary
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Import Shared Dish",
                color = MaterialTheme.colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(extendedColors.cardAccent)
                        .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = payload.categoryName,
                        color = MaterialTheme.colors.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${payload.price.thousandGroupByDot()} đ",
                    color = MaterialTheme.colors.primary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = payload.name.capitalize(),
                color = MaterialTheme.colors.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (payload.mealTypes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    payload.mealTypes.sortedBy { it.ordinal }.forEach { mealType ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(extendedColors.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = mealType.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.textSecondary
                            )
                        }
                    }
                }
            }

            if (payload.restaurantName.isNotBlank() || payload.address.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(extendedColors.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (payload.restaurantName.isNotBlank()) {
                        Text(
                            text = payload.restaurantName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.onSurface
                        )
                    }
                    if (payload.address.isNotBlank()) {
                        Text(
                            text = payload.address,
                            fontSize = 12.sp,
                            color = extendedColors.textSecondary
                        )
                    }
                }
            }

            if (payload.description.isNotBlank()) {
                Text(
                    text = payload.description,
                    color = extendedColors.textSecondary,
                    fontSize = 13.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = "Matches an existing category or creates it automatically. You can add a dish photo later.",
                color = extendedColors.textSecondary,
                fontSize = 11.sp
            )
        }
    }
}
