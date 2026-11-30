package com.example.foodomer.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.components.core.HeaderIcon
import com.example.foodomer.ui.components.map.OsmFoodMapView
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.MapViewModel
import com.example.foodomer.utils.CurrentLocationUtils
import com.example.foodomer.utils.LocationIntentUtils
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.thousandGroupByDot
import kotlinx.coroutines.launch

@Composable
fun MapScreen(
    navController: NavController? = null,
    focusFoodId: Int? = null,
    viewModel: MapViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(focusFoodId) {
        viewModel.focusFood(focusFoodId)
    }

    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val extendedColors = FoodomerThemeTokens.colors

    var hasLocationPermission by remember {
        mutableStateOf(CurrentLocationUtils.hasLocationPermission(context))
    }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var centerOnUserNonce by remember { mutableIntStateOf(0) }
    var isLocating by remember { mutableStateOf(false) }

    fun moveToCurrentLocation() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            try {
                val coords = CurrentLocationUtils.fetchCurrentLocation(context)
                if (coords != null) {
                    userLocation = coords
                    centerOnUserNonce += 1
                } else {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Unable to get current location. Check GPS settings.")
                }
            } finally {
                isLocating = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            CurrentLocationUtils.hasLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            moveToCurrentLocation()
        } else {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Location permission denied. Enable it in settings to center on you.")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colors.primary)
                }
            }

            uiState.pinnedFoods.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = DEFAULT_PADDING),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icon_map),
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "No Pinned Restaurants Yet",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colors.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Add a restaurant pin when creating or editing a dish to explore spots on the map.",
                        fontSize = 14.sp,
                        color = extendedColors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    CommonButton(
                        label = "Add Dish",
                        onClick = {
                            navController?.navigate(Destinations.CreateFood.createRoute()) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            else -> {
                OsmFoodMapView(
                    foods = uiState.pinnedFoods,
                    selectedFood = uiState.selectedFood,
                    onSelectFood = viewModel::selectFood,
                    userLocation = userLocation,
                    centerOnUserNonce = centerOnUserNonce,
                    showMyLocationOverlay = hasLocationPermission,
                    modifier = Modifier.fillMaxSize()
                )

                val selected = uiState.selectedFood
                if (selected != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = DEFAULT_PADDING, vertical = 16.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colors.surface,
                        elevation = 10.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(22.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FoodAsyncImage(
                                    uriString = selected.img,
                                    contentDescription = selected.name,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(14.dp))
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val catName = uiState.categoryNamesById[selected.categoryId]
                                        if (catName != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(extendedColors.cardAccent)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = catName,
                                                    color = MaterialTheme.colors.primary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${selected.price.thousandGroupByDot()} đ",
                                            color = MaterialTheme.colors.primary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = selected.name.capitalize(),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (selected.restaurantName.isNotBlank() || selected.address.isNotBlank()) {
                                        Text(
                                            text = listOf(selected.restaurantName, selected.address)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • "),
                                            fontSize = 12.sp,
                                            color = extendedColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CommonButton(
                                    label = "Details",
                                    reversedColor = true,
                                    fillMaxWidth = true,
                                    modifier = Modifier.weight(1f),
                                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    onClick = {
                                        navController?.navigate(
                                            Destinations.FoodDetails.routeWithFilledParams(selected.id)
                                        ) {
                                            launchSingleTop = true
                                        }
                                    }
                                )

                                CommonButton(
                                    label = "Directions",
                                    fillMaxWidth = true,
                                    modifier = Modifier.weight(1f),
                                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                    onClick = {
                                        LocationIntentUtils.openDirections(context, selected) { message ->
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(message)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        HeaderBar(
            navController = navController,
            showBackButton = true,
            iconColor = MaterialTheme.colors.onSurface,
            iconContainerColor = MaterialTheme.colors.surface.copy(alpha = 0.92f),
            iconBorderColor = extendedColors.cardBorder,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = DEFAULT_PADDING, vertical = 8.dp),
            title = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colors.surface.copy(alpha = 0.92f))
                        .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Food Map (${uiState.pinnedFoods.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onSurface
                    )
                }
            },
            rightItems = {
                if (uiState.pinnedFoods.isNotEmpty()) {
                    if (isLocating) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colors.surface.copy(alpha = 0.92f))
                                .border(1.dp, extendedColors.cardBorder, CircleShape)
                                .semantics { role = Role.Button },
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.2.dp,
                                color = MaterialTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        HeaderIcon(
                            resourceId = R.drawable.icon_my_location,
                            contentDescription = "Go to current location",
                            iconColor = MaterialTheme.colors.primary,
                            containerColor = MaterialTheme.colors.surface.copy(alpha = 0.92f),
                            borderColor = extendedColors.cardBorder,
                            onClick = {
                                if (CurrentLocationUtils.hasLocationPermission(context)) {
                                    hasLocationPermission = true
                                    moveToCurrentLocation()
                                } else {
                                    permissionLauncher.launch(CurrentLocationUtils.LOCATION_PERMISSIONS)
                                }
                            }
                        )
                    }
                }
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = DEFAULT_PADDING, vertical = 20.dp)
        )
    }
}
