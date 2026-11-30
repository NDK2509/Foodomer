package com.example.foodomer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.navigation.LocalBottomBarPadding
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.Option
import com.example.foodomer.ui.components.core.ScrollSelectionBox
import com.example.foodomer.ui.components.createfood.BlinkedWarning
import com.example.foodomer.ui.components.randomizer.DiceButton
import com.example.foodomer.ui.components.randomizer.FoodImageFrame
import com.example.foodomer.ui.components.randomizer.RandomResultParagraph
import com.example.foodomer.ui.components.randomizer.RandomizerStatus
import com.example.foodomer.ui.components.randomizer.RandomizerTab
import com.example.foodomer.ui.components.randomizer.RandomizerTitle
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.BudgetFilter
import com.example.foodomer.ui.viewmodels.RandomizerEvent
import com.example.foodomer.ui.viewmodels.RandomizerViewModel
import com.example.foodomer.utils.ShakeDetectorEffect

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RandomizerScreen(
    navController: NavController? = null,
    viewModel: RandomizerViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val bottomBarPadding = LocalBottomBarPadding.current
    val extendedColors = FoodomerThemeTokens.colors
    val haptic = LocalHapticFeedback.current

    ShakeDetectorEffect(
        enabled = uiState.shakeEnabled && !uiState.isLoading && uiState.foods.isNotEmpty() && !uiState.isRandomizing,
        onShake = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.randomFood()
        }
    )

    LaunchedEffect(uiState.chosenFood?.id) {
        if (uiState.chosenFood != null && !uiState.isRandomizing) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RandomizerEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    val categoryNamesById = remember(uiState.categories) {
        uiState.categories.associate { it.id to it.name }
    }
    val categoryOptions = remember(uiState.categories) {
        uiState.categories.map { Option(it.name, it.id) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colors.primary)
                    }
                }

                uiState.foods.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = DEFAULT_PADDING)
                            .padding(bottom = bottomBarPadding + 20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BlinkedWarning()
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "You haven't added any foods yet!",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Add a few dishes first, then spin the wheel.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = extendedColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        CommonButton(
                            label = "Add Food",
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.icon_arrow_forward),
                                    contentDescription = null,
                                    tint = LocalContentColor.current,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                navController?.navigate(Destinations.CreateFood.createRoute()) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                else -> {
                    val displayFood = uiState.randomizingFood ?: uiState.foods.firstOrNull()
                    val chosenFood = uiState.chosenFood
                    val hasPickedResult = !uiState.isRandomizing && chosenFood != null
                    val displayCategoryName = displayFood?.categoryId?.let { categoryNamesById[it] }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp, bottom = bottomBarPadding + 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.padding(horizontal = DEFAULT_PADDING)) {
                            RandomizerTitle()
                        }
                        Spacer(Modifier.height(14.dp))

                        Box(modifier = Modifier.padding(horizontal = DEFAULT_PADDING)) {
                            RandomizerTab(
                                selectedMode = uiState.mode,
                                onSelectMode = viewModel::setMode
                            )
                        }

                        AnimatedVisibility(
                            visible = uiState.mode == RandomizerStatus.CATEGORY,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ScrollSelectionBox(
                                    options = categoryOptions,
                                    selectedValue = uiState.selectedCategoryId,
                                    onValueChange = viewModel::chooseCategory,
                                    orientation = Orientation.Horizontal
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Meal-time, Budget, Avoid Recent & Shake controls
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DEFAULT_PADDING)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colors.surface)
                                .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Meal time",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = extendedColors.textSecondary
                                )
                                Text(
                                    text = "${uiState.matchingFoodsCount} matching",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colors.primary
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MealType.entries.forEach { mealType ->
                                    FilterChipPill(
                                        label = mealType.label,
                                        isSelected = mealType in uiState.selectedMealTypes,
                                        onClick = { viewModel.toggleMealType(mealType) }
                                    )
                                }
                            }

                            Text(
                                text = "Max budget",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = extendedColors.textSecondary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BudgetFilter.entries.forEach { budget ->
                                    FilterChipPill(
                                        label = budget.label,
                                        isSelected = uiState.selectedBudget == budget,
                                        onClick = { viewModel.setBudgetFilter(budget) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChipPill(
                                    label = if (uiState.avoidRecent) "Avoid recent: ON" else "Avoid recent",
                                    isSelected = uiState.avoidRecent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setAvoidRecent(!uiState.avoidRecent) }
                                )
                                FilterChipPill(
                                    label = if (uiState.shakeEnabled) "Shake to spin: ON" else "Shake: OFF",
                                    isSelected = uiState.shakeEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setShakeEnabled(!uiState.shakeEnabled) }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        FoodImageFrame(
                            uri = displayFood?.img,
                            contentDescription = displayFood?.name,
                            hasResult = hasPickedResult,
                            categoryBadge = displayCategoryName,
                            modifier = Modifier.padding(horizontal = DEFAULT_PADDING)
                        )

                        Spacer(Modifier.height(8.dp))

                        Box(modifier = Modifier.padding(horizontal = DEFAULT_PADDING)) {
                            RandomResultParagraph(
                                result = chosenFood?.name,
                                isSpinning = uiState.isRandomizing,
                                price = chosenFood?.price,
                                categoryName = chosenFood?.categoryId?.let { categoryNamesById[it] }
                            )
                        }

                        if (hasPickedResult) {
                            val chosenId = chosenFood.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(extendedColors.cardAccent)
                                    .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                                    .semantics { role = Role.Button }
                                    .clickable {
                                        navController?.navigate(Destinations.FoodDetails.routeWithFilledParams(chosenId)) {
                                            launchSingleTop = true
                                        }
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "View dish details",
                                        color = MaterialTheme.colors.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Icon(
                                        painter = painterResource(R.drawable.icon_angle_right),
                                        contentDescription = null,
                                        tint = MaterialTheme.colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }

                        DiceButton(
                            isSpinning = uiState.isRandomizing,
                            onClick = viewModel::randomFood
                        )

                        Spacer(Modifier.height(14.dp))

                        Box(modifier = Modifier.padding(horizontal = DEFAULT_PADDING)) {
                            CommonButton(
                                label = "Food Tournament Bracket",
                                reversedColor = true,
                                fillMaxWidth = true,
                                onClick = {
                                    navController?.navigate(Destinations.Tournament.route) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = DEFAULT_PADDING)
                .padding(bottom = bottomBarPadding + 12.dp)
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (isSelected) extendedColors.cardAccent else extendedColors.surfaceVariant)
            .border(
                1.dp,
                if (isSelected) MaterialTheme.colors.primary else extendedColors.cardBorder,
                CircleShape
            )
            .semantics {
                role = Role.Checkbox
                selected = isSelected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colors.primary else extendedColors.textSecondary,
            maxLines = 1
        )
    }
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
fun RandomizerScreenPreview() {
    FoodomerTheme {
        RandomizerScreen()
    }
}
