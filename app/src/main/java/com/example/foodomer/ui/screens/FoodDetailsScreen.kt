package com.example.foodomer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.MainApplication
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.components.core.HeaderIcon
import com.example.foodomer.ui.components.share.ShareFoodBottomSheet
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.FoodDetailsUiState
import com.example.foodomer.ui.viewmodels.FoodDetailsViewModel
import com.example.foodomer.utils.LocationIntentUtils
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.formatCommonDate
import com.example.foodomer.utils.thousandGroupByDot
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodDetailsScreen(
    navController: NavController? = null,
    foodId: Int,
    viewModel: FoodDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(foodId) {
        viewModel.loadFood(foodId)
    }

    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val extendedColors = FoodomerThemeTokens.colors
    val loadedFood = (uiState as? FoodDetailsUiState.Success)?.data
    var isShareSheetOpen by remember { mutableStateOf(false) }

    val nfcShareManager = remember(context) {
        (context.applicationContext as? MainApplication)?.container?.nfcShareManager
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = uiState) {
            FoodDetailsUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    HeaderBar(
                        navController = navController,
                        showBackButton = true,
                        modifier = Modifier.padding(horizontal = DEFAULT_PADDING, vertical = 4.dp)
                    )
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colors.primary)
                    }
                }
            }

            FoodDetailsUiState.NotFound -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    HeaderBar(
                        navController = navController,
                        showBackButton = true,
                        modifier = Modifier.padding(horizontal = DEFAULT_PADDING, vertical = 4.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Food item not found",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.onBackground
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "This dish may have been removed.",
                            fontSize = 14.sp,
                            color = extendedColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        CommonButton(
                            label = "Go Back",
                            onClick = { navController?.popBackStack() }
                        )
                    }
                }
            }

            is FoodDetailsUiState.Success -> {
                val foodWithCategory = state.data
                val food = foodWithCategory.food
                val category = foodWithCategory.category

                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                        ) {
                            FoodAsyncImage(
                                uriString = food.img,
                                contentDescription = food.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.42f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.25f)
                                            )
                                        )
                                    )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 272.dp)
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                .background(MaterialTheme.colors.background)
                                .padding(horizontal = DEFAULT_PADDING, vertical = 22.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(CircleShape)
                                        .background(extendedColors.cardAccent)
                                        .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = category.name,
                                        color = MaterialTheme.colors.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = formatCommonDate(food.createdAt),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = extendedColors.textSecondary
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = food.name.capitalize(),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                color = MaterialTheme.colors.onBackground
                            )

                            if (food.mealTypes.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    food.mealTypes.sortedBy { it.ordinal }.forEach { mealType ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(extendedColors.surfaceVariant)
                                                .border(1.dp, extendedColors.cardBorder, CircleShape)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = mealType.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = extendedColors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colors.surface)
                                    .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Price",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = extendedColors.textSecondary
                                )
                                Text(
                                    text = "${food.price.thousandGroupByDot()} đ",
                                    color = MaterialTheme.colors.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                )
                            }

                            if (food.hasDirectionsTarget) {
                                Spacer(Modifier.height(14.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colors.surface)
                                        .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(18.dp))
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Restaurant & Location",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = extendedColors.textSecondary
                                    )
                                    if (food.restaurantName.isNotBlank()) {
                                        Text(
                                            text = food.restaurantName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colors.onSurface
                                        )
                                    }
                                    if (food.address.isNotBlank()) {
                                        Text(
                                            text = food.address,
                                            fontSize = 14.sp,
                                            color = extendedColors.textSecondary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CommonButton(
                                            label = "Directions",
                                            fillMaxWidth = true,
                                            modifier = Modifier.weight(1f),
                                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            onClick = {
                                                LocationIntentUtils.openDirections(context, food) { message ->
                                                    scope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar(message)
                                                    }
                                                }
                                            }
                                        )
                                        if (food.hasCoordinates) {
                                            CommonButton(
                                                label = "View on Map",
                                                reversedColor = true,
                                                fillMaxWidth = true,
                                                modifier = Modifier.weight(1f),
                                                textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                                onClick = {
                                                    navController?.navigate(Destinations.Map.createRoute(food.id)) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colors.surface)
                                    .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(18.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Notes & Location",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = extendedColors.textSecondary
                                )
                                if (food.description.isNotBlank()) {
                                    Text(
                                        text = food.description,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 16.sp,
                                        lineHeight = 23.sp,
                                        color = MaterialTheme.colors.onSurface
                                    )
                                } else {
                                    Text(
                                        text = "No additional notes added yet.",
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 15.sp,
                                        color = extendedColors.textSecondary.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colors.surface)
                            .navigationBarsPadding()
                    ) {
                        Divider(color = extendedColors.divider, thickness = 1.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DEFAULT_PADDING, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CommonButton(
                                label = "Edit dish details",
                                fillMaxWidth = true,
                                textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.icon_angle_right),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = LocalContentColor.current
                                    )
                                },
                                onClick = {
                                    navController?.navigate(Destinations.CreateFood.createRoute(food.id)) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }
                }

                HeaderBar(
                    navController = navController,
                    showBackButton = true,
                    iconColor = MaterialTheme.colors.onSurface,
                    iconContainerColor = MaterialTheme.colors.surface.copy(alpha = 0.88f),
                    iconBorderColor = extendedColors.cardBorder,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = DEFAULT_PADDING, vertical = 8.dp),
                    rightItems = {
                        if (loadedFood != null) {
                            HeaderIcon(
                                resourceId = R.drawable.icon_share,
                                contentDescription = "Share ${loadedFood.food.name}",
                                iconColor = MaterialTheme.colors.onSurface,
                                containerColor = MaterialTheme.colors.surface.copy(alpha = 0.88f),
                                borderColor = extendedColors.cardBorder,
                                onClick = { isShareSheetOpen = true }
                            )
                        }
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = DEFAULT_PADDING, vertical = 16.dp)
        )
    }

    if (loadedFood != null) {
        ShareFoodBottomSheet(
            isOpen = isShareSheetOpen,
            food = loadedFood.food,
            categoryName = loadedFood.category.name,
            nfcShareManager = nfcShareManager,
            onDismiss = { isShareSheetOpen = false },
            onMessage = { message ->
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }
        )
    }
}
