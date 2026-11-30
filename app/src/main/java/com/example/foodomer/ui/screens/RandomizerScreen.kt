package com.example.foodomer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.foodomer.ui.components.randomizer.RandomizerStatus
import com.example.foodomer.ui.components.randomizer.RandomizerTab
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.BudgetFilter
import com.example.foodomer.ui.viewmodels.RandomizerEvent
import com.example.foodomer.ui.viewmodels.RandomizerUiState
import com.example.foodomer.ui.viewmodels.RandomizerViewModel
import com.example.foodomer.utils.LocationIntentUtils
import com.example.foodomer.utils.ShakeDetectorEffect
import com.example.foodomer.utils.thousandGroupByDot
import kotlinx.coroutines.launch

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isFilterSheetOpen by remember { mutableStateOf(false) }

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
    val activeFilterCount = uiState.selectedMealTypes.size +
        (if (uiState.selectedBudget != BudgetFilter.ANY) 1 else 0) +
        (if (uiState.avoidRecent) 1 else 0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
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
                        .padding(top = 10.dp, bottom = bottomBarPadding + 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Compact Header Row: Title + Match Count + Filter Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DEFAULT_PADDING),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spin & Decide",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                color = MaterialTheme.colors.onBackground
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${uiState.matchingFoodsCount} matching dishes",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colors.primary
                                )
                                if (uiState.shakeEnabled) {
                                    Text(
                                        text = "• Shake ready",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = extendedColors.textSecondary
                                    )
                                }
                            }
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeFilterCount > 0) extendedColors.cardAccent else MaterialTheme.colors.surface
                                    )
                                    .border(
                                        1.dp,
                                        if (activeFilterCount > 0) MaterialTheme.colors.primary else extendedColors.cardBorder,
                                        CircleShape
                                    )
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "Spin filters ($activeFilterCount active)"
                                    }
                                    .clickable { isFilterSheetOpen = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.icon_tune),
                                    contentDescription = null,
                                    tint = if (activeFilterCount > 0) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colors.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = activeFilterCount.toString(),
                                        color = MaterialTheme.colors.onPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Mode Segmented Control
                    Box(modifier = Modifier.padding(horizontal = DEFAULT_PADDING)) {
                        RandomizerTab(
                            selectedMode = uiState.mode,
                            onSelectMode = viewModel::setMode
                        )
                    }

                    // Category Chip Strip in By Category mode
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

                    // Compact Removable Active-Filter Summary Strip
                    AnimatedVisibility(
                        visible = activeFilterCount > 0,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        ActiveFilterSummaryRow(
                            uiState = uiState,
                            onRemoveMealType = viewModel::toggleMealType,
                            onClearBudget = { viewModel.setBudgetFilter(BudgetFilter.ANY) },
                            onDisableAvoidRecent = { viewModel.setAvoidRecent(false) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Hero Spotlight Card (expands to fill center viewport cleanly)
                    FoodImageFrame(
                        uri = displayFood?.img,
                        contentDescription = displayFood?.name,
                        hasResult = hasPickedResult,
                        isSpinning = uiState.isRandomizing,
                        categoryBadge = displayCategoryName,
                        foodName = displayFood?.name,
                        priceText = displayFood?.price?.let { "${it.thousandGroupByDot()} đ" },
                        restaurantName = displayFood?.restaurantName?.takeIf { it.isNotBlank() }
                            ?: displayFood?.address?.takeIf { it.isNotBlank() },
                        onClick = if (hasPickedResult) {
                            {
                                navController?.navigate(Destinations.FoodDetails.routeWithFilledParams(chosenFood.id)) {
                                    launchSingleTop = true
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = DEFAULT_PADDING)
                    )

                    // Quick Result Actions (View Details + Directions)
                    AnimatedVisibility(
                        visible = hasPickedResult,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        if (chosenFood != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DEFAULT_PADDING)
                                    .padding(top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QuickActionPill(
                                    label = "View Details",
                                    isPrimary = true,
                                    onClick = {
                                        navController?.navigate(Destinations.FoodDetails.routeWithFilledParams(chosenFood.id)) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                                if (chosenFood.hasDirectionsTarget) {
                                    QuickActionPill(
                                        label = "Directions",
                                        iconRes = R.drawable.icon_map,
                                        isPrimary = false,
                                        onClick = {
                                            LocationIntentUtils.openDirections(context, chosenFood) { message ->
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

                    Spacer(Modifier.height(12.dp))

                    // Bottom Control Dock: Shake Toggle | Spin DiceButton | 1v1 Tournament
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DEFAULT_PADDING),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ControlCircleAction(
                            iconRes = R.drawable.icon_shake,
                            label = if (uiState.shakeEnabled) "Shake On" else "Shake Off",
                            contentDescription = if (uiState.shakeEnabled) "Shake to spin enabled" else "Shake to spin disabled",
                            isActive = uiState.shakeEnabled,
                            onClick = { viewModel.setShakeEnabled(!uiState.shakeEnabled) }
                        )

                        DiceButton(
                            size = 72.dp,
                            isSpinning = uiState.isRandomizing,
                            onClick = viewModel::randomFood
                        )

                        ControlCircleAction(
                            iconRes = R.drawable.icon_trophy,
                            label = "1v1 Battle",
                            contentDescription = "Open Food Tournament Bracket",
                            isActive = false,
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = DEFAULT_PADDING)
                .padding(bottom = bottomBarPadding + 12.dp)
        )
    }

    SpinFiltersDialog(
        isOpen = isFilterSheetOpen,
        uiState = uiState,
        onDismiss = { isFilterSheetOpen = false },
        onToggleMealType = viewModel::toggleMealType,
        onSelectBudget = viewModel::setBudgetFilter,
        onToggleAvoidRecent = { viewModel.setAvoidRecent(!uiState.avoidRecent) },
        onToggleShake = { viewModel.setShakeEnabled(!uiState.shakeEnabled) },
        onResetFilters = {
            uiState.selectedMealTypes.toList().forEach { viewModel.toggleMealType(it) }
            viewModel.setBudgetFilter(BudgetFilter.ANY)
            viewModel.setAvoidRecent(false)
        }
    )
}

@Composable
private fun ActiveFilterSummaryRow(
    uiState: RandomizerUiState,
    onRemoveMealType: (MealType) -> Unit,
    onClearBudget: () -> Unit,
    onDisableAvoidRecent: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    val chips = buildList {
        uiState.selectedMealTypes.forEach { meal ->
            add("meal_${meal.name}" to (meal.label to { onRemoveMealType(meal) }))
        }
        if (uiState.selectedBudget != BudgetFilter.ANY) {
            add("budget" to (uiState.selectedBudget.label to onClearBudget))
        }
        if (uiState.avoidRecent) {
            add("avoid_recent" to ("Avoid recent" to onDisableAvoidRecent))
        }
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = DEFAULT_PADDING),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        items(chips, key = { it.first }) { (_, labelAndAction) ->
            val (label, onRemove) = labelAndAction
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(extendedColors.cardAccent)
                    .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                    .semantics { role = Role.Button }
                    .clickable(onClick = onRemove)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onSurface
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove $label filter",
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    isPrimary: Boolean,
    iconRes: Int? = null,
    onClick: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (isPrimary) extendedColors.cardAccent else MaterialTheme.colors.surface)
            .border(
                1.dp,
                if (isPrimary) extendedColors.cardAccentBorder else extendedColors.cardBorder,
                CircleShape
            )
            .semantics { role = Role.Button }
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                color = if (isPrimary) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ControlCircleAction(
    iconRes: Int,
    label: String,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(if (isActive) extendedColors.cardAccent else MaterialTheme.colors.surface)
                .border(
                    1.dp,
                    if (isActive) MaterialTheme.colors.primary else extendedColors.cardBorder,
                    CircleShape
                )
                .semantics {
                    role = Role.Button
                    this.contentDescription = contentDescription
                }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) MaterialTheme.colors.primary else extendedColors.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpinFiltersDialog(
    isOpen: Boolean,
    uiState: RandomizerUiState,
    onDismiss: () -> Unit,
    onToggleMealType: (MealType) -> Unit,
    onSelectBudget: (BudgetFilter) -> Unit,
    onToggleAvoidRecent: () -> Unit,
    onToggleShake: () -> Unit,
    onResetFilters: () -> Unit
) {
    if (!isOpen) return

    BackHandler(enabled = true, onBack = onDismiss)
    val extendedColors = FoodomerThemeTokens.colors

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .navigationBarsPadding(),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colors.surface,
                elevation = 16.dp,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = DEFAULT_PADDING, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(extendedColors.divider)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Spin Filters",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colors.onSurface
                            )
                            Text(
                                text = "${uiState.matchingFoodsCount} matching dishes",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colors.primary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .semantics { role = Role.Button }
                                .clickable(onClick = onResetFilters)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Reset",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = extendedColors.textSecondary
                            )
                        }
                    }

                    Text(
                        text = "Meal time",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MealType.entries.forEach { mealType ->
                            FilterChipPill(
                                label = mealType.label,
                                isSelected = mealType in uiState.selectedMealTypes,
                                onClick = { onToggleMealType(mealType) }
                            )
                        }
                    }

                    Text(
                        text = "Max budget",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BudgetFilter.entries.forEach { budget ->
                            FilterChipPill(
                                label = budget.label,
                                isSelected = uiState.selectedBudget == budget,
                                onClick = { onSelectBudget(budget) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChipPill(
                            label = if (uiState.avoidRecent) "Avoid recent: ON" else "Avoid recent: OFF",
                            isSelected = uiState.avoidRecent,
                            modifier = Modifier.weight(1f),
                            onClick = onToggleAvoidRecent
                        )
                        FilterChipPill(
                            label = if (uiState.shakeEnabled) "Shake to spin: ON" else "Shake: OFF",
                            isSelected = uiState.shakeEnabled,
                            modifier = Modifier.weight(1f),
                            onClick = onToggleShake
                        )
                    }

                    CommonButton(
                        label = "Apply (${uiState.matchingFoodsCount} dishes)",
                        fillMaxWidth = true,
                        onClick = onDismiss
                    )
                }
            }
        }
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colors.onSurface else extendedColors.textSecondary,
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
