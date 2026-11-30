package com.example.foodomer.ui.components.core

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private val NAV_ICON_SIZE = 22.dp

@Composable
fun BottomBarItem(
    props: BottomBarItemProps,
    onClick: () -> Unit = {},
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = FoodomerThemeTokens.colors

    val tint by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colors.primary else colors.bottomBarInactive,
        animationSpec = tween(durationMillis = 200),
        label = "bottomBarIconTint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isActive) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bottomBarIconScale"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isActive
                if (props.contentDescription != props.label) {
                    contentDescription = props.contentDescription
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isActive,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = if (isActive) props.activeIcon else props.inactiveIcon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(NAV_ICON_SIZE)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = props.label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .shadow(
                        color = Color.Black.copy(alpha = 0.14f),
                        offsetY = 8.dp,
                        blurRadius = 20.dp,
                        borderRadius = 999f
                    )
                    .clip(CircleShape)
                    .background(colors.bottomBarContainer)
                    .border(1.dp, colors.bottomBarBorder, CircleShape)
                    .padding(5.dp)
            ) {
                val slotWidth = maxWidth / items.size
                val targetOffset = slotWidth * selectedIndex
                val animatedOffset by animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "bottomBarPillOffset"
                )

                // Sliding active pill indicator
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .fillMaxHeight()
                        .offset { IntOffset(x = animatedOffset.roundToPx(), y = 0) }
                        .clip(CircleShape)
                        .background(colors.bottomBarActivePill)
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
