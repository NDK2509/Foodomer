package com.example.foodomer.ui.components.core

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.foodomer.R
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.theme.OrangePrimary

@Composable
fun CommonDialog(
    isOpen: Boolean,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    dismissEnabled: Boolean = true,
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {},
    dismissText: @Composable () -> Unit = {
        Text(
            "Cancel",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.onSurface
        )
    },
    confirmText: @Composable () -> Unit = {
        Text(
            "Confirm",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDestructive) MaterialTheme.colors.onError else MaterialTheme.colors.onPrimary
        )
    },
    content: @Composable () -> Unit = {}
) {
    if (!isOpen) return

    BackHandler(enabled = dismissEnabled, onBack = onDismiss)

    val extendedColors = FoodomerThemeTokens.colors
    val confirmColor = if (isDestructive) MaterialTheme.colors.error else MaterialTheme.colors.primary

    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colors.surface,
            elevation = 12.dp,
            border = BorderStroke(1.dp, extendedColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    content()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = dismissEnabled,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extendedColors.cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            backgroundColor = MaterialTheme.colors.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        dismissText()
                    }
                    Button(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.elevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = confirmColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        confirmText()
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun PreviewCommonDialog() {
    FoodomerTheme {
        CommonDialog(isOpen = true, isDestructive = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.fruit_salad),
                    contentDescription = null,
                    modifier = Modifier
                        .width(84.dp)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colors.background)
                        .border(2.dp, OrangePrimary, CircleShape)
                )
                Column {
                    Text(
                        "Delete this dish?",
                        color = MaterialTheme.colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Fruit Salad",
                        color = OrangePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
