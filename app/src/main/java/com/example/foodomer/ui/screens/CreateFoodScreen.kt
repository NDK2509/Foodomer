package com.example.foodomer.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.CommonTextInput
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.components.core.Option
import com.example.foodomer.ui.components.core.ScrollSelectionBox
import com.example.foodomer.ui.components.createfood.BlinkedWarning
import com.example.foodomer.ui.components.createfood.CreateFoodTitle
import com.example.foodomer.ui.components.createfood.ImageSelector
import com.example.foodomer.ui.components.createfood.LocationPickerDialog
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.CategoriesLoadState
import com.example.foodomer.ui.viewmodels.CreateFoodEvent
import com.example.foodomer.ui.viewmodels.CreateFoodViewModel
import com.example.foodomer.utils.saveUriIntoExternalStorage
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateFoodScreen(
    navController: NavController? = null,
    foodId: Int? = null,
    viewModel: CreateFoodViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val categoriesState by viewModel.categoriesState.collectAsState()
    val imgUri by viewModel.imgUri.collectAsState()
    val context = LocalContext.current
    val extendedColors = FoodomerThemeTokens.colors
    var isLocationPickerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(foodId) {
        if (foodId != null && foodId > 0) {
            viewModel.loadFood(foodId)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateFoodEvent.Saved -> {
                    val action = if (event.isEdit) "Updated" else "Added"
                    Toast.makeText(context, "$action ${event.foodName}!", Toast.LENGTH_SHORT).show()
                    val popped = navController?.popBackStack() == true
                    if (!popped) {
                        navController?.navigate(Destinations.Home.route) {
                            launchSingleTop = true
                        }
                    }
                }
                is CreateFoodEvent.Error -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        HeaderBar(
            navController = navController,
            showBackButton = true,
            modifier = Modifier.padding(horizontal = DEFAULT_PADDING, vertical = 4.dp),
            title = {
                Text(
                    text = if (uiState.isEditMode) "Edit Dish" else "Add Dish",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.onBackground
                )
            }
        )

        when (val catState = categoriesState) {
            CategoriesLoadState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colors.primary)
                }
            }

            is CategoriesLoadState.Loaded -> {
                val categories = catState.categories
                if (categories.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = DEFAULT_PADDING),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BlinkedWarning()
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "No categories yet!",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Create at least one category before adding a food.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = extendedColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        CommonButton(
                            label = "Create Category",
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.icon_arrow_forward),
                                    contentDescription = null,
                                    tint = LocalContentColor.current,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                navController?.navigate(Destinations.CreateCategory.route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = DEFAULT_PADDING)
                    ) {
                        Spacer(Modifier.height(8.dp))
                        CreateFoodTitle(isEditMode = uiState.isEditMode)
                        Spacer(Modifier.height(20.dp))

                        if (uiState.isLoadingFood) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colors.primary)
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ImageSelector(
                                    uri = imgUri,
                                    existingUriString = uiState.existingImgUri,
                                    width = 148.dp,
                                    isError = uiState.imageError != null,
                                    onSelected = viewModel::setImgUri,
                                    onClear = viewModel::clearImage
                                )
                                uiState.imageError?.let { error ->
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = error,
                                        color = MaterialTheme.colors.error,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(Modifier.height(20.dp))

                            Text(
                                text = "Category",
                                color = MaterialTheme.colors.onBackground,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            val categoryOptions = remember(categories) {
                                categories.map { Option(it.name, it.id) }
                            }
                            ScrollSelectionBox(
                                options = categoryOptions,
                                selectedValue = uiState.categoryId,
                                onValueChange = viewModel::setCategoryId,
                                orientation = Orientation.Vertical
                            )
                            uiState.categoryError?.let { error ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = error,
                                    color = MaterialTheme.colors.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        CommonTextInput(
                            value = uiState.name,
                            onChange = viewModel::setName,
                            label = "Dish name",
                            singleLine = true,
                            imeAction = ImeAction.Next,
                            isError = uiState.nameError != null,
                            errorMessage = uiState.nameError,
                            placeholder = { Text("e.g., Pho Bo, Ramen...") }
                        )

                        Spacer(Modifier.height(16.dp))

                        CommonTextInput(
                            value = uiState.price,
                            onChange = viewModel::setPrice,
                            label = "Price",
                            singleLine = true,
                            type = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                            isError = uiState.priceError != null,
                            errorMessage = uiState.priceError,
                            placeholder = { Text("e.g., 55.000") },
                            trailingIcon = {
                                Text(
                                    text = "đ",
                                    color = extendedColors.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            }
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "Best for meal time (optional)",
                            color = MaterialTheme.colors.onBackground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MealType.entries.forEach { mealType ->
                                val isSelected = mealType in uiState.mealTypes
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) extendedColors.cardAccent else MaterialTheme.colors.surface
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colors.primary else extendedColors.cardBorder,
                                            CircleShape
                                        )
                                        .semantics {
                                            role = Role.Checkbox
                                            selected = isSelected
                                        }
                                        .clickable { viewModel.toggleMealType(mealType) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mealType.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colors.primary else extendedColors.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        CommonTextInput(
                            value = uiState.restaurantName,
                            onChange = viewModel::setRestaurantName,
                            label = "Restaurant name (optional)",
                            singleLine = true,
                            imeAction = ImeAction.Next,
                            placeholder = { Text("e.g., Pho Hoa Pasteur") }
                        )

                        Spacer(Modifier.height(12.dp))

                        CommonTextInput(
                            value = uiState.address,
                            onChange = viewModel::setAddress,
                            label = "Address (optional)",
                            singleLine = true,
                            imeAction = ImeAction.Next,
                            placeholder = { Text("e.g., 260C Pasteur, District 3") }
                        )

                        Spacer(Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colors.surface)
                                .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Map Pin (optional)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colors.onSurface
                                    )
                                    Text(
                                        text = if (uiState.hasCoordinates) {
                                            String.format(
                                                Locale.US,
                                                "Pinned: %.5f, %.5f",
                                                uiState.latitude,
                                                uiState.longitude
                                            )
                                        } else {
                                            "Pin exact coordinates on OpenStreetMap"
                                        },
                                        fontSize = 12.sp,
                                        color = if (uiState.hasCoordinates) {
                                            MaterialTheme.colors.primary
                                        } else {
                                            extendedColors.textSecondary
                                        }
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (uiState.hasCoordinates) {
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(CircleShape)
                                                .background(extendedColors.surfaceVariant)
                                                .semantics { role = Role.Button }
                                                .clickable { viewModel.clearCoordinates() }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Clear pin",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colors.error
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .background(extendedColors.cardAccent)
                                            .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                                            .semantics { role = Role.Button }
                                            .clickable { isLocationPickerOpen = true }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (uiState.hasCoordinates) "Move Pin" else "Pick on Map",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colors.primary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = "Notes & description (optional)",
                            color = MaterialTheme.colors.onBackground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Favorite topping, spice level, or quick reminder",
                            color = extendedColors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Spacer(Modifier.height(8.dp))
                        CommonTextInput(
                            value = uiState.description,
                            onChange = viewModel::setDescription,
                            minLines = 3,
                            maxLines = 5,
                            isError = uiState.descriptionError != null,
                            errorMessage = uiState.descriptionError,
                            placeholder = { Text("Add notes about the dish or place...") }
                        )

                        Spacer(Modifier.height(24.dp))

                        CommonButton(
                            label = when {
                                uiState.isSaving -> "Saving..."
                                uiState.isEditMode -> "Update Food"
                                else -> "Save"
                            },
                            isLoading = uiState.isSaving,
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
                                viewModel.saveFood { pickedUri ->
                                    saveUriIntoExternalStorage(context, pickedUri)
                                }
                            }
                        )

                        Spacer(Modifier.height(28.dp))
                    }
                }
            }
        }
    }

    LocationPickerDialog(
        isOpen = isLocationPickerOpen,
        initialLatitude = uiState.latitude,
        initialLongitude = uiState.longitude,
        onConfirm = { lat, lng ->
            viewModel.setCoordinates(lat, lng)
            isLocationPickerOpen = false
        },
        onDismiss = { isLocationPickerOpen = false }
    )
}
