package com.example.foodomer.ui.components.randomizer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.ui.theme.FoodomerThemeTokens

@Composable
fun RandomizerTitle(
    title: String = "Spin & Decide",
    subtitle: String = "Let chance pick your next delicious meal"
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            color = MaterialTheme.colors.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = FoodomerThemeTokens.colors.textSecondary
        )
    }
}
