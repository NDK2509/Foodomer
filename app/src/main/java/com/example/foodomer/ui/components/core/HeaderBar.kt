package com.example.foodomer.ui.components.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens

val ICON_SIZE = 22.dp

@Composable
fun HeaderIcon(
    resourceId: Int,
    contentDescription: String? = null,
    iconColor: Color = MaterialTheme.colors.onBackground,
    containerColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .semantics { role = Role.Button }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(resourceId),
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(ICON_SIZE)
        )
    }
}

@Composable
fun HeaderBar(
    navController: NavController? = null,
    showBackButton: Boolean = false,
    iconColor: Color = MaterialTheme.colors.onBackground,
    iconContainerColor: Color = Color.Transparent,
    iconBorderColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    leftItems: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    rightItems: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.defaultMinSize(minWidth = 48.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (showBackButton) {
                HeaderIcon(
                    resourceId = R.drawable.icon_angle_left,
                    contentDescription = "Navigate back",
                    iconColor = iconColor,
                    containerColor = iconContainerColor,
                    borderColor = iconBorderColor,
                    onClick = {
                        if (navController?.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                            navController.popBackStack()
                        }
                    }
                )
            } else {
                leftItems()
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            title()
        }

        Box(
            modifier = Modifier.defaultMinSize(minWidth = 48.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                rightItems()
                if (!showBackButton) {
                    Spacer(Modifier.size(0.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HeaderBarPreview() {
    FoodomerTheme {
        HeaderBar(
            showBackButton = true,
            iconContainerColor = MaterialTheme.colors.surface,
            iconBorderColor = FoodomerThemeTokens.colors.cardBorder,
            title = {
                Text(
                    text = "Dish Details",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.onBackground
                )
            }
        )
    }
}
