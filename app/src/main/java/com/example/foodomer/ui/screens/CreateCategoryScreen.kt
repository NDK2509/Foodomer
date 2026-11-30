package com.example.foodomer.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.CommonTextInput
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.components.createcategory.CreateCategoryTitleParagraph
import com.example.foodomer.ui.theme.CategoryIcon
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.CreateCategoryEvent
import com.example.foodomer.ui.viewmodels.CreateCategoryViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCategoryScreen(
    navController: NavController? = null,
    viewModel: CreateCategoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val extendedColors = FoodomerThemeTokens.colors
    val selectedIcon = CategoryIcon.fromKey(uiState.selectedIconKey)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateCategoryEvent.Saved -> {
                    Toast.makeText(
                        context,
                        "Added '${event.categoryName}' category!",
                        Toast.LENGTH_SHORT
                    ).show()
                    val popped = navController?.popBackStack() == true
                    if (!popped) {
                        navController?.navigate(Destinations.Home.route) {
                            launchSingleTop = true
                        }
                    }
                }
                is CreateCategoryEvent.Error -> {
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
                    text = "New Category",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.onBackground
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DEFAULT_PADDING)
        ) {
            Spacer(Modifier.height(12.dp))
            CreateCategoryTitleParagraph()
            Spacer(Modifier.height(20.dp))

            // Live preview of the filter chip & badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colors.surface)
                    .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(extendedColors.cardAccent)
                        .border(1.dp, extendedColors.cardAccentBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(selectedIcon.resId),
                        contentDescription = selectedIcon.label,
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.name.trim().ifEmpty { "Category preview" },
                        color = MaterialTheme.colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = uiState.description.trim().ifEmpty { "Icon: ${selectedIcon.label}" },
                        color = extendedColors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            CommonTextInput(
                value = uiState.name,
                onChange = viewModel::setName,
                label = "Category name",
                singleLine = true,
                imeAction = ImeAction.Next,
                isError = uiState.nameError != null,
                errorMessage = uiState.nameError,
                placeholder = { Text("e.g., Breakfast, Seafood, Coffee...") }
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Choose icon",
                color = MaterialTheme.colors.onBackground,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 4
            ) {
                CategoryIcon.entries.forEach { iconOption ->
                    val isSelected = iconOption.key == selectedIcon.key
                    val tileBg by animateColorAsState(
                        targetValue = if (isSelected) extendedColors.cardAccent else MaterialTheme.colors.surface,
                        animationSpec = tween(180),
                        label = "iconTileBg"
                    )
                    val tileBorder by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colors.primary else extendedColors.cardBorder,
                        animationSpec = tween(180),
                        label = "iconTileBorder"
                    )
                    val tileShape = RoundedCornerShape(14.dp)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .width(72.dp)
                            .clip(tileShape)
                            .background(tileBg)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = tileBorder,
                                shape = tileShape
                            )
                            .semantics { role = Role.RadioButton }
                            .clickable { viewModel.setIconKey(iconOption.key) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            painter = painterResource(iconOption.resId),
                            contentDescription = iconOption.label,
                            tint = if (isSelected) MaterialTheme.colors.primary else extendedColors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = iconOption.label,
                            color = if (isSelected) MaterialTheme.colors.primary else extendedColors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            CommonTextInput(
                value = uiState.description,
                onChange = viewModel::setDescription,
                label = "Short description (optional)",
                minLines = 3,
                maxLines = 4,
                isError = uiState.descriptionError != null,
                errorMessage = uiState.descriptionError,
                placeholder = { Text("Describe when or what you eat in this category...") }
            )

            Spacer(Modifier.height(26.dp))

            CommonButton(
                label = if (uiState.isSaving) "Saving..." else "Save Category",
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
                onClick = viewModel::save
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Preview(showSystemUi = true, showBackground = true)
@Composable
fun CreateCategoryScreenPreview() {
    FoodomerTheme {
        CreateCategoryScreen()
    }
}
