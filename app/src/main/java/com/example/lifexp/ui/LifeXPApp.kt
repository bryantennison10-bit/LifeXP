package com.example.lifexp.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.NavBackStackEntry
import com.example.lifexp.ui.components.ConfettiOverlay
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lifexp.ui.viewmodel.BadgeViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.lifexp.ui.screens.HabitDetailScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.lifexp.ui.components.GradientBackground
import com.example.lifexp.ui.navigation.Routes
import com.example.lifexp.ui.navigation.TopLevelDestination
import com.example.lifexp.ui.screens.CalendarScreen
import com.example.lifexp.ui.screens.FocusScreen
import com.example.lifexp.ui.screens.HabitsScreen
import com.example.lifexp.ui.screens.HomeScreen
import com.example.lifexp.ui.screens.InsightsScreen
import com.example.lifexp.ui.screens.JournalScreen
import com.example.lifexp.ui.screens.ProfileScreen

@Composable
fun LifeXPApp() {
    val badgeViewModel: BadgeViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val unlockedBadge by badgeViewModel.current.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }
    val topRoutes = remember { TopLevelDestination.entries.map { it.route }.toSet() }
    fun NavBackStackEntry.isTopLevel() = destination.route in topRoutes

    GradientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    LifeXPBottomBar(
                        currentRoute = currentRoute,
                        onSelect = { destination ->
                            navController.navigate(destination.route) {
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
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.Home.route,
                modifier = Modifier.padding(innerPadding),
                // Switching tabs: soft fade + gentle zoom. Opening or closing a detail screen: slide.
                enterTransition = {
                    if (initialState.isTopLevel() && targetState.isTopLevel()) {
                        fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.94f)
                    } else {
                        slideInHorizontally(tween(340)) { it / 3 } + fadeIn(tween(340))
                    }
                },
                exitTransition = {
                    if (initialState.isTopLevel() && targetState.isTopLevel()) {
                        fadeOut(tween(140))
                    } else {
                        slideOutHorizontally(tween(340)) { -it / 5 } + fadeOut(tween(220))
                    }
                },
                popEnterTransition = {
                    slideInHorizontally(tween(340)) { -it / 5 } + fadeIn(tween(340))
                },
                popExitTransition = {
                    slideOutHorizontally(tween(340)) { it / 3 } + fadeOut(tween(240))
                }
            ) {
                composable(TopLevelDestination.Home.route) {
                    HomeScreen(
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                        onOpenProfile = { navController.navigate(Routes.PROFILE) }
                    )
                }
                composable(TopLevelDestination.Focus.route) {
                    FocusScreen(
                        onBackToHome = {
                            navController.navigate(TopLevelDestination.Home.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(TopLevelDestination.Habits.route) {
                    HabitsScreen(onOpenHabit = { navController.navigate(Routes.habitDetail(it)) })
                }
                composable(
                    route = Routes.HABIT_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.LongType })
                ) { entry ->
                    HabitDetailScreen(
                        habitId = entry.arguments?.getLong("id") ?: 0L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TopLevelDestination.Journal.route) { JournalScreen() }
                composable(TopLevelDestination.Insights.route) { InsightsScreen() }
                composable(Routes.CALENDAR) { CalendarScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.PROFILE) { ProfileScreen(onBack = { navController.popBackStack() }) }
            }
        }
        // Confetti when something great happens (e.g. a task is completed); sits above everything.
        ConfettiOverlay()
    }

    unlockedBadge?.let { badge ->
        AlertDialog(
            onDismissRequest = badgeViewModel::dismiss,
            icon = { BadgePop(badge.emoji) },
            title = { Text("Badge unlocked!") },
            text = {
                Text("${badge.title}\n${badge.description}")
            },
            confirmButton = {
                TextButton(onClick = badgeViewModel::dismiss) { Text("Awesome") }
            }
        )
    }
}

@Composable
private fun BadgePop(emoji: String) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow),
        label = "badgeScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (shown) 0f else -25f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "badgeTilt"
    )
    Text(
        emoji,
        style = MaterialTheme.typography.displayMedium,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationZ = tilt
        }
    )
}

@Composable
private fun LifeXPBottomBar(
    currentRoute: String?,
    onSelect: (TopLevelDestination) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        tonalElevation = 0.dp
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            // The selected tab's icon pops up with a little spring.
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.18f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "navIconScale"
            )
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(
                        destination.icon,
                        contentDescription = destination.label,
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                    )
                },
                label = { Text(destination.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = primary,
                    selectedTextColor = primary,
                    indicatorColor = primary.copy(alpha = 0.18f),
                    unselectedIconColor = muted,
                    unselectedTextColor = muted
                )
            )
        }
    }
}
