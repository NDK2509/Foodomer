package com.example.foodomer.ui.components.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun DeleteButton(
    onDelete: () -> Unit,
    contentDescription: String = "Delete item"
) {
    val errorColor = MaterialTheme.colors.error
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(errorColor.copy(alpha = 0.12f))
            .border(1.dp, errorColor.copy(alpha = 0.25f), shape)
            .semantics { role = Role.Button }
            .clickable(onClick = onDelete),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = contentDescription,
            tint = errorColor,
            modifier = Modifier.size(20.dp)
        )
    }
}
