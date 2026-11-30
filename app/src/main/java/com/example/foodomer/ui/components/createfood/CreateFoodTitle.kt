package com.example.foodomer.ui.components.createfood

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens

@Composable
fun CreateFoodTitle(isEditMode: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isEditMode) "Update dish details" else "Add a new dish",
            color = MaterialTheme.colors.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isEditMode) {
                "Refine the photo, price, or notes for this dish."
            } else {
                "Save a favorite meal or restaurant to spin later."
            },
            color = FoodomerThemeTokens.colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CreateFoodTitlePreview() {
    FoodomerTheme {
        CreateFoodTitle()
    }
}
