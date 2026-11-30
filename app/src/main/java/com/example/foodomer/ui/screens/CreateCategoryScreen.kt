package com.example.foodomer.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.viewmodels.CreateCategoryEvent
import com.example.foodomer.ui.viewmodels.CreateCategoryViewModel

@Composable
fun CreateCategoryScreen(
    navController: NavController? = null,
    viewModel: CreateCategoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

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
            Spacer(Modifier.height(24.dp))

            CommonTextInput(
                value = uiState.name,
                onChange = viewModel::setName,
                label = "Category name",
                singleLine = true,
                imeAction = ImeAction.Next,
                isError = uiState.nameError != null,
                errorMessage = uiState.nameError,
                placeholder = { Text("e.g., Breakfast, Street Food...") }
            )

            Spacer(Modifier.height(20.dp))

            CommonTextInput(
                value = uiState.description,
                onChange = viewModel::setDescription,
                label = "Short description",
                minLines = 4,
                maxLines = 5,
                isError = uiState.descriptionError != null,
                errorMessage = uiState.descriptionError,
                placeholder = { Text("Describe when or what you eat in this category...") }
            )

            Spacer(Modifier.height(28.dp))

            CommonButton(
                label = if (uiState.isSaving) "Saving..." else "Save",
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
