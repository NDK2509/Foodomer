package com.example.foodomer.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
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
import com.example.foodomer.database.entities.Food
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.AppViewModelProvider
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.components.createfood.BlinkedWarning
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.ui.viewmodels.TournamentEvent
import com.example.foodomer.ui.viewmodels.TournamentPhase
import com.example.foodomer.ui.viewmodels.TournamentViewModel
import com.example.foodomer.utils.LocationIntentUtils
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.thousandGroupByDot
import kotlinx.coroutines.launch

@Composable
fun TournamentScreen(
    navController: NavController? = null,
    viewModel: TournamentViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extendedColors = FoodomerThemeTokens.colors

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TournamentEvent.Message -> {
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
                        text = "Food Tournament",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onBackground
                    )
                }
            )

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colors.primary)
                    }
                }

                uiState.phase is TournamentPhase.InsufficientFoods -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = DEFAULT_PADDING),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BlinkedWarning()
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "Need at least 2 dishes",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Add at least 2 dishes to run a head-to-head food tournament bracket.",
                            fontSize = 14.sp,
                            color = extendedColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(24.dp))
                        CommonButton(
                            label = "Add Food",
                            onClick = {
                                navController?.navigate(Destinations.CreateFood.createRoute()) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                }

                uiState.phase is TournamentPhase.Setup -> {
                    val setup = uiState.phase as TournamentPhase.Setup
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = DEFAULT_PADDING, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Pick your bracket size",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colors.onBackground
                        )
                        Text(
                            text = "Pit dishes head-to-head in 1v1 rounds until one champion wins your meal!",
                            fontSize = 14.sp,
                            color = extendedColors.textSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TournamentViewModel.SUPPORTED_BRACKET_SIZES.forEach { size ->
                                val enabled = size in uiState.availableBracketSizes
                                val isSelected = setup.bracketSize == size
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            when {
                                                isSelected -> extendedColors.cardAccent
                                                enabled -> MaterialTheme.colors.surface
                                                else -> extendedColors.surfaceVariant.copy(alpha = 0.6f)
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            when {
                                                isSelected -> MaterialTheme.colors.primary
                                                else -> extendedColors.cardBorder
                                            },
                                            RoundedCornerShape(16.dp)
                                        )
                                        .semantics {
                                            role = Role.Tab
                                            selected = isSelected
                                        }
                                        .clickable(enabled = enabled) {
                                            viewModel.selectBracketSize(size)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$size Dishes",
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            isSelected -> MaterialTheme.colors.primary
                                            enabled -> MaterialTheme.colors.onSurface
                                            else -> extendedColors.textSecondary.copy(alpha = 0.5f)
                                        }
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colors.surface)
                                .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Drawn Contenders (${setup.contenders.size})",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colors.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(extendedColors.cardAccent)
                                        .semantics { role = Role.Button }
                                        .clickable { viewModel.reshuffleContenders() }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Reshuffle",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colors.primary
                                    )
                                }
                            }

                            setup.contenders.forEachIndexed { index, food ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(extendedColors.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colors.primary
                                    )
                                    FoodAsyncImage(
                                        uriString = food.img,
                                        contentDescription = food.name,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = food.name.capitalize(),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = uiState.categoryNamesById[food.categoryId].orEmpty(),
                                            fontSize = 11.sp,
                                            color = extendedColors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = "${food.price.thousandGroupByDot()} đ",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colors.primary
                                    )
                                }
                            }
                        }

                        CommonButton(
                            label = "Start Tournament",
                            fillMaxWidth = true,
                            textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                            onClick = viewModel::startTournament
                        )

                        Spacer(Modifier.height(12.dp))
                    }
                }

                uiState.phase is TournamentPhase.InProgress -> {
                    val match = uiState.phase as TournamentPhase.InProgress
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = DEFAULT_PADDING, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(extendedColors.cardAccent)
                                .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${match.roundLabel}  •  Match ${match.matchIndex + 1} of ${match.totalMatchesInRound}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colors.primary
                            )
                        }

                        Text(
                            text = "Tap the dish you crave more!",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.onBackground,
                            textAlign = TextAlign.Center
                        )

                        VersusFoodCard(
                            food = match.leftFood,
                            categoryName = uiState.categoryNamesById[match.leftFood.categoryId],
                            isSelected = match.selectedWinnerId == match.leftFood.id,
                            enabled = !match.isAdvancing,
                            onClick = { viewModel.pickWinner(match.leftFood) }
                        )

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colors.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "VS",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colors.onPrimary
                            )
                        }

                        VersusFoodCard(
                            food = match.rightFood,
                            categoryName = uiState.categoryNamesById[match.rightFood.categoryId],
                            isSelected = match.selectedWinnerId == match.rightFood.id,
                            enabled = !match.isAdvancing,
                            onClick = { viewModel.pickWinner(match.rightFood) }
                        )

                        Spacer(Modifier.height(12.dp))
                    }
                }

                uiState.phase is TournamentPhase.Champion -> {
                    val champState = uiState.phase as TournamentPhase.Champion
                    val champion = champState.champion
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = DEFAULT_PADDING, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(extendedColors.cardAccent)
                                .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Tournament Champion",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colors.primary
                            )
                        }

                        FoodAsyncImage(
                            uriString = champion.img,
                            contentDescription = champion.name,
                            modifier = Modifier
                                .size(190.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(28.dp))
                                .border(3.dp, MaterialTheme.colors.primary, RoundedCornerShape(28.dp))
                        )

                        Text(
                            text = champion.name.capitalize(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colors.onBackground,
                            textAlign = TextAlign.Center
                        )

                        val categoryName = uiState.categoryNamesById[champion.categoryId]
                        Text(
                            text = buildString {
                                if (!categoryName.isNullOrBlank()) {
                                    append(categoryName)
                                    append("  •  ")
                                }
                                append("${champion.price.thousandGroupByDot()} đ")
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.primary
                        )

                        if (champion.restaurantName.isNotBlank() || champion.address.isNotBlank()) {
                            Text(
                                text = listOf(champion.restaurantName, champion.address)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                fontSize = 13.sp,
                                color = extendedColors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        CommonButton(
                            label = if (champState.isSavedToHistory) "Saved to History" else "Save to History",
                            enabled = !champState.isSavedToHistory,
                            isLoading = champState.isSavingHistory,
                            fillMaxWidth = true,
                            onClick = viewModel::saveChampionToHistory
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CommonButton(
                                label = "View Details",
                                reversedColor = true,
                                fillMaxWidth = true,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    navController?.navigate(
                                        Destinations.FoodDetails.routeWithFilledParams(champion.id)
                                    ) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                            if (champion.hasDirectionsTarget) {
                                CommonButton(
                                    label = "Directions",
                                    reversedColor = true,
                                    fillMaxWidth = true,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        LocationIntentUtils.openDirections(context, champion) { msg ->
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        CommonButton(
                            label = "Play Again",
                            reversedColor = true,
                            fillMaxWidth = true,
                            onClick = viewModel::playAgain
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = DEFAULT_PADDING, vertical = 16.dp)
        )
    }
}

@Composable
private fun VersusFoodCard(
    food: Food,
    categoryName: String?,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val extendedColors = FoodomerThemeTokens.colors
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.02f else 1f,
        animationSpec = tween(180),
        label = "versusScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colors.primary else extendedColors.cardBorder,
        animationSpec = tween(180),
        label = "versusBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .background(if (isSelected) extendedColors.cardAccent else MaterialTheme.colors.surface)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(22.dp))
            .semantics { role = Role.Button }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        FoodAsyncImage(
            uriString = food.img,
            contentDescription = food.name,
            modifier = Modifier
                .size(86.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(16.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (!categoryName.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(extendedColors.cardAccent)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = categoryName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.primary
                    )
                }
            }
            Text(
                text = food.name.capitalize(),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${food.price.thousandGroupByDot()} đ",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.primary
            )
            if (food.restaurantName.isNotBlank()) {
                Text(
                    text = food.restaurantName,
                    fontSize = 12.sp,
                    color = extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            painter = painterResource(R.drawable.icon_angle_right),
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colors.primary else extendedColors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
