package com.example.foodomer.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.navigation.LocalBottomBarPadding
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.CommonDialog
import com.example.foodomer.ui.components.randomhistory.FoodieInsightsCard
import com.example.foodomer.ui.components.randomhistory.HistoryBlock
import com.example.foodomer.ui.components.randomhistory.RandomHistoryTitle
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.RandomHistoryViewModel

@Composable
fun RandomHistoryScreen(
    navController: NavController? = null,
    viewModel: RandomHistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    var showClearDialog by remember { mutableStateOf(false) }
    val bottomBarPadding = LocalBottomBarPadding.current
    val extendedColors = FoodomerThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DEFAULT_PADDING, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RandomHistoryTitle(totalCount = uiState.totalCount)

            if (uiState.totalCount > 0) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .semantics { role = Role.Button }
                        .clickable { showClearDialog = true }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Clear all",
                        color = MaterialTheme.colors.error,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colors.primary)
                }
            }

            uiState.isEmpty -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = DEFAULT_PADDING)
                        .padding(bottom = bottomBarPadding + 20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_history_outlined),
                        contentDescription = null,
                        tint = MaterialTheme.colors.primary.copy(alpha = 0.75f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "No random picks yet",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colors.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Spin the wheel to start recording your daily meal picks.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = extendedColors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    CommonButton(
                        label = "Spin a Meal",
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_spin_filled),
                                contentDescription = null,
                                tint = LocalContentColor.current,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            navController?.navigate(Destinations.Randomizer.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }

            else -> {
                val entries = uiState.groupedHistory.entries.toList()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = DEFAULT_PADDING,
                        end = DEFAULT_PADDING,
                        top = 4.dp,
                        bottom = bottomBarPadding + 20.dp
                    )
                ) {
                    if (uiState.totalCount > 0) {
                        item(key = "foodie_insights_card") {
                            FoodieInsightsCard(
                                insights = uiState.insights,
                                modifier = Modifier.padding(bottom = 14.dp)
                            )
                        }
                    }
                    items(entries, key = { it.key }) { (date, list) ->
                        HistoryBlock(
                            date = date,
                            historyList = list,
                            onItemClick = { item ->
                                if (!item.food.deleted) {
                                    navController?.navigate(
                                        Destinations.FoodDetails.routeWithFilledParams(item.foodId)
                                    ) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    CommonDialog(
        isOpen = showClearDialog,
        isDestructive = true,
        onConfirm = {
            viewModel.clearHistory()
            showClearDialog = false
        },
        onDismiss = { showClearDialog = false },
        confirmText = {
            Text(
                text = "Clear all",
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
                text = "Clear randomization history?",
                color = MaterialTheme.colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "This will remove all ${uiState.totalCount} recorded picks.",
                color = extendedColors.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
