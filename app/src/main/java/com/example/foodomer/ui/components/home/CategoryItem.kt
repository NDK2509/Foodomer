package com.example.foodomer.ui.components.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.R
import com.example.foodomer.database.entities.Category
import com.example.foodomer.ui.components.core.DeleteButton
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import kotlin.math.abs

private val categoryImages = intArrayOf(
    R.drawable.category_illu_1,
    R.drawable.category_illu_2,
    R.drawable.category_illu_3,
    R.drawable.category_illu_4,
    R.drawable.category_illu_5
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryItem(
    category: Category,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var isLongPressed by remember(category.id) { mutableStateOf(false) }
    val illustrationImg = remember(category.id) {
        categoryImages[abs(category.id) % categoryImages.size]
    }
    val extendedColors = FoodomerThemeTokens.colors
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) extendedColors.cardAccent else MaterialTheme.colors.surface,
        animationSpec = tween(200),
        label = "categoryBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colors.primary else extendedColors.cardBorder,
        animationSpec = tween(200),
        label = "categoryBorder"
    )
    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .width(178.dp)
            .height(104.dp)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = cardShape
            )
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
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colors.surface.copy(alpha = 0.85f)
                        else extendedColors.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(illustrationImg),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    color = if (isSelected) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (category.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = category.description,
                        color = extendedColors.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = isLongPressed,
            enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.92f, animationSpec = tween(160)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colors.surface.copy(alpha = 0.94f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                DeleteButton(
                    onDelete = {
                        isLongPressed = false
                        onDelete()
                    },
                    contentDescription = "Delete ${category.name}"
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap card to cancel",
                    color = extendedColors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewCategoryItem() {
    FoodomerTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryItem(
                category = Category(1, "Breakfast", "Morning picks"),
                isSelected = false
            )
            CategoryItem(
                category = Category(2, "Lunch", "Midday favorites"),
                isSelected = true
            )
        }
    }
}
