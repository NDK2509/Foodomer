package com.example.foodomer.ui.components.createfood

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.foodomer.R
import com.example.foodomer.utils.blink

@Preview(showBackground = true)
@Composable
fun BlinkedWarning() {
    Image(
        painter = painterResource(R.drawable.warning_illustration),
        contentDescription = "Warning illustration",
        modifier = Modifier
            .size(160.dp)
            .blink()
    )
}
