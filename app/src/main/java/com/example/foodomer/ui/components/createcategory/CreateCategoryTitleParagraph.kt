package com.example.foodomer.ui.components.createcategory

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

@Preview(showBackground = true)
@Composable
fun CreateCategoryTitleParagraph() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Create a category",
            color = MaterialTheme.colors.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Group dishes by meal time (Breakfast, Lunch) or cuisine to spin them together.",
            color = FoodomerThemeTokens.colors.textSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CreateCategoryTitleParagraphPreview() {
    FoodomerTheme {
        CreateCategoryTitleParagraph()
    }
}
