package com.example.foodomer.ui.components.randomizer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.thousandGroupByDot

@Composable
fun RandomResultParagraph(
    result: String? = null,
    isSpinning: Boolean = false,
    price: Int? = null,
    categoryName: String? = null
) {
    val extendedColors = FoodomerThemeTokens.colors
    val stateKey = when {
        isSpinning -> "SPINNING"
        !result.isNullOrBlank() -> "RESULT:$result|${price ?: ""}|${categoryName ?: ""}"
        else -> "IDLE"
    }

    AnimatedContent(
        targetState = stateKey,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
                fadeOut(tween(150))
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        label = "randomResultReveal"
    ) { key ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                key == "SPINNING" -> {
                    Text(
                        text = "Choosing something delicious...",
                        color = MaterialTheme.colors.primary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                key.startsWith("RESULT:") -> {
                    val foodName = result.orEmpty()
                    Text(
                        text = "TODAY'S PICK",
                        color = extendedColors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = foodName,
                        color = MaterialTheme.colors.onBackground,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (price != null || !categoryName.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (price != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(extendedColors.cardAccent)
                                        .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${price.thousandGroupByDot()} đ",
                                        color = MaterialTheme.colors.primary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            if (!categoryName.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(CircleShape)
                                        .background(extendedColors.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = categoryName,
                                        color = extendedColors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    Text(
                        text = "Tap the dice to spin a meal",
                        color = extendedColors.textSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RandomResultParagraphPreview() {
    FoodomerTheme {
        RandomResultParagraph(
            result = "Pho Bo Ha Noi",
            price = 55000,
            categoryName = "Breakfast"
        )
    }
}
