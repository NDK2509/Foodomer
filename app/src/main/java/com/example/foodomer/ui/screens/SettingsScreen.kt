package com.example.foodomer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.database.entities.Category
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonDialog
import com.example.foodomer.ui.components.core.DeleteButton
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.theme.CategoryIcon
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.SettingsEvent
import com.example.foodomer.ui.viewmodels.SettingsViewModel

@Composable
fun SettingsScreen(
    navController: NavController? = null,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val extendedColors = FoodomerThemeTokens.colors

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.Message -> {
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
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HeaderBar(
                navController = navController,
                showBackButton = true,
                modifier = Modifier.padding(horizontal = DEFAULT_PADDING, vertical = 4.dp),
                title = {
                    Text(
                        text = "Settings",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onBackground
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = DEFAULT_PADDING,
                    end = DEFAULT_PADDING,
                    top = 8.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "categories_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Categories",
                                color = MaterialTheme.colors.onBackground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Default categories stay locked; custom ones can be added or removed.",
                                color = extendedColors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(extendedColors.cardAccent)
                                .border(1.dp, extendedColors.cardAccentBorder, RoundedCornerShape(14.dp))
                                .semantics { role = Role.Button }
                                .clickable {
                                    navController?.navigate(Destinations.CreateCategory.route) {
                                        launchSingleTop = true
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add category",
                                tint = MaterialTheme.colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add",
                                color = MaterialTheme.colors.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                items(uiState.categories, key = { it.id }) { category ->
                    SettingsCategoryRow(
                        category = category,
                        onDeleteClick = { viewModel.requestDeleteCategory(category) }
                    )
                }

                item(key = "data_management_section") {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Data Management",
                        color = MaterialTheme.colors.onBackground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colors.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colors.error.copy(alpha = 0.28f),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Clear saved food library",
                                color = MaterialTheme.colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiState.foodsCount} foods • ${uiState.customCategoriesCount} custom categories",
                                color = extendedColors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Removes all foods, history entries, and custom categories. Default categories are preserved.",
                                color = extendedColors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }

                        Button(
                            onClick = viewModel::requestDeleteAllData,
                            enabled = !uiState.isProcessing,
                            shape = RoundedCornerShape(14.dp),
                            elevation = ButtonDefaults.elevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colors.error.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = MaterialTheme.colors.error.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colors.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (uiState.isProcessing) "Deleting Data..." else "Delete All Data",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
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
                .padding(horizontal = DEFAULT_PADDING, vertical = 14.dp)
        )
    }

    // Confirm custom category deletion
    CommonDialog(
        isOpen = uiState.categoryToDelete != null,
        isDestructive = true,
        onConfirm = viewModel::confirmDeleteCategory,
        onDismiss = viewModel::dismissDeleteCategory,
        confirmText = {
            Text(
                text = "Delete",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onError
            )
        }
    ) {
        val target = uiState.categoryToDelete
        val icon = CategoryIcon.fromKey(target?.icon)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(extendedColors.cardAccent)
                    .border(1.dp, extendedColors.cardAccentBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(icon.resId),
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Delete category?",
                color = MaterialTheme.colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            if (target != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = target.name,
                    color = MaterialTheme.colors.primary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Empty custom categories can be deleted safely.",
                color = extendedColors.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }

    // Confirm Delete All Data
    CommonDialog(
        isOpen = uiState.isDeleteAllDialogOpen,
        isDestructive = true,
        confirmEnabled = !uiState.isProcessing,
        dismissEnabled = !uiState.isProcessing,
        onConfirm = viewModel::confirmDeleteAllData,
        onDismiss = viewModel::dismissDeleteAllData,
        confirmText = {
            Text(
                text = "Delete All",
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
                text = "Delete all food data?",
                color = MaterialTheme.colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "This will permanently delete all saved foods, randomization history, and custom categories. Default categories will remain.",
                color = extendedColors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    category: Category,
    onDeleteClick: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    val icon = CategoryIcon.fromKey(category.icon)
    val cardShape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colors.surface)
            .border(1.dp, extendedColors.cardBorder, cardShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(extendedColors.cardAccent)
                .border(1.dp, extendedColors.cardAccentBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon.resId),
                contentDescription = icon.label,
                tint = MaterialTheme.colors.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = category.name,
                    color = MaterialTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (category.isDefault) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(extendedColors.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Default",
                            color = extendedColors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            if (category.description.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = category.description,
                    color = extendedColors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!category.isDefault) {
            DeleteButton(
                onDelete = onDeleteClick,
                contentDescription = "Delete ${category.name}"
            )
        }
    }
}
