package com.example.foodomer.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens

@Composable
fun WelcomeScreen(navController: NavController? = null) {
    val extendedColors = FoodomerThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = DEFAULT_PADDING, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val base = min(maxWidth, maxHeight)
            val w = maxWidth
            val h = maxHeight

            Image(
                painter = painterResource(R.drawable.noodle_1),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.04f, y = h * 0.04f)
                    .size(base * 0.22f)
                    .rotate(-24f)
            )
            Image(
                painter = painterResource(R.drawable.instant_noodle_with_shrimp),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.72f, y = h * 0.10f)
                    .size(base * 0.22f)
                    .rotate(26f)
            )
            Image(
                painter = painterResource(R.drawable.ribs_dish),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.28f, y = h * 0.18f)
                    .width(base * 0.42f)
                    .aspectRatio(2f)
                    .rotate(12f)
            )
            Image(
                painter = painterResource(R.drawable.shrimp_salad),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.02f, y = h * 0.45f)
                    .width(base * 0.26f)
                    .aspectRatio(2f)
                    .rotate(24f)
            )
            Image(
                painter = painterResource(R.drawable.dumpling),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.70f, y = h * 0.50f)
                    .size(base * 0.24f)
                    .rotate(-28f)
            )
            Image(
                painter = painterResource(R.drawable.skeleton_app_icon),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(base * 0.42f)
            )
            Image(
                painter = painterResource(R.drawable.rice),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.08f, y = h * 0.68f)
                    .size(base * 0.30f)
                    .rotate(18f)
            )
            Image(
                painter = painterResource(R.drawable.fruit_salad),
                contentDescription = null,
                modifier = Modifier
                    .offset(x = w * 0.56f, y = h * 0.76f)
                    .width(base * 0.38f)
                    .aspectRatio(2f)
                    .rotate(-8f)
            )
        }

        Spacer(Modifier.height(16.dp))

        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "Foodomer logo",
            modifier = Modifier
                .width(230.dp)
                .aspectRatio(3f)
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Decide what to eat in seconds",
            color = extendedColors.textSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        CommonButton(
            label = "Let's start!",
            fillMaxWidth = true,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.icon_arrow_forward),
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(20.dp)
                )
            },
            textStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
            onClick = {
                navController?.navigate(Destinations.Home.route) {
                    popUpTo(Destinations.Welcome.route) { inclusive = true }
                    launchSingleTop = true
                }
            }
        )
    }
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
fun WelcomeScreenPreview() {
    FoodomerTheme {
        WelcomeScreen()
    }
}
