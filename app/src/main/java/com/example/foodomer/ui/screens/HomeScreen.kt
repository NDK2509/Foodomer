package com.example.foodomer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.navigation.LocalBottomBarPadding
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonDialog
import com.example.foodomer.ui.components.core.CommonTextInput
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.components.core.HeaderIcon
import com.example.foodomer.ui.components.home.HorizontalCategoryList
import com.example.foodomer.ui.components.home.VerticalFoodList
import com.example.foodomer.ui.components.home.WelcomeParagraph
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.HomeEvent
import com.example.foodomer.ui.viewmodels.HomeViewModel

@Composable
fun HomeScreen(
    navController: NavController? = null,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val bottomBarPadding = LocalBottomBarPadding.current
    val extendedColors = FoodomerThemeTokens.colors

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.text)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HeaderBar(
                navController = navController,
                modifier = Modifier.padding(horizontal = DEFAULT_PADDING, vertical = 4.dp),
                leftItems = {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colors.onBackground)) {
                                append("Foodomer")
                            }
                            withStyle(SpanStyle(color = MaterialTheme.colors.primary)) {
                                append(".")
                            }
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    )
                },
                rightItems = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeaderIcon(
                            resourceId = R.drawable.icon_map,
                            contentDescription = "Open food map",
                            iconColor = MaterialTheme.colors.onBackground,
                            containerColor = MaterialTheme.colors.surface,
                            borderColor = extendedColors.cardBorder,
                            onClick = {
                                navController?.navigate(Destinations.Map.createRoute()) {
                                    launchSingleTop = true
                                }
                            }
                        )
                        HeaderIcon(
                            resourceId = R.drawable.icon_qr_code_scanner,
                            contentDescription = "Scan food QR code",
                            iconColor = MaterialTheme.colors.onBackground,
                            containerColor = MaterialTheme.colors.surface,
                            borderColor = extendedColors.cardBorder,
                            onClick = {
                                navController?.navigate(Destinations.QrScanner.route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                        HeaderIcon(
                            resourceId = R.drawable.icon_search,
                            contentDescription = if (uiState.isSearchVisible) "Close search" else "Search foods",
                            iconColor = if (uiState.isSearchVisible) MaterialTheme.colors.primary else MaterialTheme.colors.onBackground,
                            containerColor = if (uiState.isSearchVisible) extendedColors.cardAccent else MaterialTheme.colors.surface,
                            borderColor = if (uiState.isSearchVisible) extendedColors.cardAccentBorder else extendedColors.cardBorder,
                            onClick = viewModel::toggleSearch
                        )
                    }
                }
            )

            AnimatedVisibility(
                visible = uiState.isSearchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                CommonTextInput(
                    value = uiState.searchQuery,
                    onChange = viewModel::setSearchQuery,
                    singleLine = true,
                    imeAction = ImeAction.Search,
                    placeholder = { Text("Search food by name or note...") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.icon_search),
                            contentDescription = null,
                            tint = extendedColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colors.primary
                                )
                            }
                        }
                    },
                    modifier = Modifier.padding(horizontal = DEFAULT_PADDING, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.padding(horizontal = DEFAULT_PADDING)) {
                WelcomeParagraph()
            }

            Spacer(Modifier.height(6.dp))
            HorizontalCategoryList(
                items = uiState.categories,
                selectedCategoryId = uiState.selectedCategoryId,
                onItemClick = { category -> viewModel.toggleCategoryFilter(category.id) },
                onAddClick = {
                    navController?.navigate(Destinations.CreateCategory.route) {
                        launchSingleTop = true
                    }
                },
                onDeleteItem = viewModel::requestDeleteCategory
            )

            if (uiState.selectedCategoryId != null || uiState.searchQuery.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DEFAULT_PADDING, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeCategoryName = uiState.selectedCategoryId?.let { uiState.categoryNamesById[it] }
                    val filterLabel = buildString {
                        if (activeCategoryName != null) append(activeCategoryName)
                        if (activeCategoryName != null && uiState.searchQuery.isNotBlank()) append("  •  ")
                        if (uiState.searchQuery.isNotBlank()) append("\"${uiState.searchQuery.trim()}\"")
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(CircleShape)
                            .background(extendedColors.cardAccent)
                            .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = filterLabel,
                            color = MaterialTheme.colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .semantics { role = Role.Button }
                            .clickable { viewModel.clearFilters() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Clear filter",
                            color = MaterialTheme.colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colors.primary)
                }
            } else {
                val emptyMessage = when {
                    uiState.totalFoodsCount == 0 -> "No foods yet. Tap Add to save your first meal!"
                    else -> "No matching foods found for this filter."
                }
                VerticalFoodList(
                    items = uiState.foods,
                    modifier = Modifier.weight(1f),
                    categoryNamesById = uiState.categoryNamesById,
                    pickCountsByFoodId = uiState.pickCountsByFoodId,
                    emptyMessage = emptyMessage,
                    bottomContentPadding = bottomBarPadding + 20.dp,
                    onAddClick = {
                        navController?.navigate(Destinations.CreateFood.createRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onItemDelete = viewModel::requestDeleteFood,
                    onItemClick = { food ->
                        navController?.navigate(Destinations.FoodDetails.routeWithFilledParams(food.id)) {
                            launchSingleTop = true
                        }
                    }
                )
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

    // Confirm food deletion dialog
    CommonDialog(
        isOpen = uiState.isDeleteDialogOpen,
        isDestructive = true,
        onConfirm = viewModel::deleteFood,
        onDismiss = viewModel::closeDeleteDialog,
        confirmText = {
            Text(
                text = "Delete",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onError
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FoodAsyncImage(
                uriString = uiState.willDeleteFood?.img,
                contentDescription = uiState.willDeleteFood?.name,
                modifier = Modifier
                    .size(72.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(16.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Remove this food?",
                    color = MaterialTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                uiState.willDeleteFood?.name?.let { foodName ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = foodName,
                        color = MaterialTheme.colors.primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Past history entries will stay safe.",
                    color = extendedColors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }

    // Confirm category deletion dialog
    CommonDialog(
        isOpen = uiState.isDeleteCategoryDialogOpen,
        isDestructive = true,
        onConfirm = viewModel::confirmDeleteCategory,
        onDismiss = viewModel::closeDeleteCategoryDialog,
        confirmText = {
            Text(
                text = "Delete",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onError
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Remove this category?",
                color = MaterialTheme.colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            uiState.willDeleteCategory?.name?.let { name ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = name,
                    color = MaterialTheme.colors.primary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Empty categories can be removed; history entries stay preserved.",
                color = extendedColors.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
