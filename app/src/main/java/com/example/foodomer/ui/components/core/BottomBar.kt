package com.example.foodomer.ui.components.core

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.foodomer.R
import com.example.foodomer.navigation.Destinations
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.shadow

data class BottomBarItemProps(
    val activeIcon: Painter,
    val inactiveIcon: Painter,
    val label: String,
    val destination: String,
    val contentDescription: String
)

private val NAV_ICON_SIZE = 25.dp

@Composable
fun BottomBarItem(
    props: BottomBarItemProps,
    onClick: () -> Unit = {},
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val colors = FoodomerThemeTokens.colors

    val tint by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colors.onPrimary else colors.bottomBarInactive,
        animationSpec = tween(durationMillis = 220),
        label = "bottomBarIconTint"
    )
    val targetScale = when {
        isPressed -> 0.88f
        isActive -> 1.12f
        else -> 1f
    }
    val iconScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bottomBarIconScale"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isActive
                contentDescription = props.contentDescription
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!isActive) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = isActive,
            animationSpec = tween(durationMillis = 220),
            label = "bottomBarIconCrossfade"
        ) { active ->
            Icon(
                painter = if (active) props.activeIcon else props.inactiveIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(NAV_ICON_SIZE)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
    }
}

@Composable
fun BottomBar(
    navController: NavController,
    items: List<BottomBarItemProps>,
    isShown: Boolean = true
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val selectedIndex = remember(currentRoute, items) {
        val idx = items.indexOfFirst { it.destination == currentRoute }
        if (idx >= 0) idx else 0
    }
    val colors = FoodomerThemeTokens.colors

    AnimatedVisibility(
        visible = isShown && items.isNotEmpty(),
        enter = slideInVertically(
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { it } + fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
        exit = slideOutVertically(
            animationSpec = tween(200)
        ) { it } + fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .widthIn(min = 210.dp, max = 264.dp)
                    .height(60.dp)
                    .shadow(
                        color = Color.Black.copy(alpha = 0.16f),
                        offsetY = 8.dp,
                        blurRadius = 22.dp,
                        borderRadius = 999f
                    )
                    .clip(CircleShape)
                    .background(colors.bottomBarContainer)
                    .border(1.dp, colors.bottomBarBorder, CircleShape)
                    .padding(5.dp)
            ) {
                val slotWidth = maxWidth / items.size
                val tabTransition = updateTransition(
                    targetState = selectedIndex,
                    label = "bottomBarTabTransition"
                )

                val pillStart by tabTransition.animateDp(
                    transitionSpec = {
                        if (targetState > initialState) {
                            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                        } else {
                            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                        }
                    },
                    label = "bottomBarPillStart"
                ) { idx -> slotWidth * idx }

                val pillEnd by tabTransition.animateDp(
                    transitionSpec = {
                        if (targetState > initialState) {
                            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                        } else {
                            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                        }
                    },
                    label = "bottomBarPillEnd"
                ) { idx -> slotWidth * (idx + 1) }

                val renderedStart = minOf(pillStart, pillEnd)
                val renderedWidth = (maxOf(pillStart, pillEnd) - renderedStart).coerceAtLeast(slotWidth * 0.9f)

                // Liquid-elastic gradient active pill
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = renderedStart.roundToPx(), y = 0) }
                        .width(renderedWidth)
                        .fillMaxHeight()
                        .shadow(
                            color = MaterialTheme.colors.primary.copy(alpha = 0.34f),
                            offsetY = 3.dp,
                            blurRadius = 10.dp,
                            borderRadius = 999f
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(colors.ctaGradientStart, colors.ctaGradientEnd)
                            )
                        )
                        .zIndex(1f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        BottomBarItem(
                            props = item,
                            isActive = idx == selectedIndex,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                navController.navigate(item.destination) {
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
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BottomBarPreview() {
    FoodomerTheme {
        BottomBar(
            navController = rememberNavController(),
            items = listOf(
                BottomBarItemProps(
                    activeIcon = painterResource(R.drawable.ic_nav_home_filled),
                    inactiveIcon = painterResource(R.drawable.ic_nav_home_outlined),
                    label = "Home",
                    destination = Destinations.Home.route,
                    contentDescription = "Home"
                ),
                BottomBarItemProps(
                    activeIcon = painterResource(R.drawable.ic_nav_spin_filled),
                    inactiveIcon = painterResource(R.drawable.ic_nav_spin_outlined),
                    label = "Spin",
                    destination = Destinations.Randomizer.route,
                    contentDescription = "Randomizer"
                ),
                BottomBarItemProps(
                    activeIcon = painterResource(R.drawable.ic_nav_history_filled),
                    inactiveIcon = painterResource(R.drawable.ic_nav_history_outlined),
                    label = "History",
                    destination = Destinations.History.route,
                    contentDescription = "History"
                )
            )
        )
    }
}
