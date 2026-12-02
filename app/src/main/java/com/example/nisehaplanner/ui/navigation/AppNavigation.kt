package com.example.nisehaplanner.ui.navigation

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.nisehaplanner.R
import com.example.nisehaplanner.ui.examine.ExamineScreen
import com.example.nisehaplanner.ui.examine.ExamineViewModel
import com.example.nisehaplanner.ui.mylist.MyListScreen
import com.example.nisehaplanner.ui.mylist.MyListViewModel
import com.example.nisehaplanner.ui.planprayers.PlanPrayersScreen
import com.example.nisehaplanner.ui.planprayers.PlanPrayersViewModel
import com.example.nisehaplanner.ui.settings.SettingsScreen
import com.example.nisehaplanner.ui.settings.SettingsViewModel

sealed class Screen(
    val route: String,
    val titleRes: Int,
    val selectedIcon: ImageVector?,
    val unselectedIcon: ImageVector?
) {
    object Examine : Screen(
        "examine",
        R.string.tab_examine,
        Icons.Rounded.ManageSearch,
        Icons.Outlined.ManageSearch
    )
    object MyList : Screen(
        "my_list",
        R.string.tab_my_list,
        Icons.Rounded.FactCheck,
        Icons.Outlined.FactCheck
    )
    object PlanPrayers : Screen(
        "plan_prayers",
        R.string.tab_plan_prayers,
        Icons.Rounded.EventNote,
        Icons.Outlined.EventNote
    )
    object Settings : Screen(
        "settings",
        R.string.settings_title,
        null,
        null
    )
}

val bottomNavScreens = listOf(
    Screen.Examine,
    Screen.MyList,
    Screen.PlanPrayers
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    examineViewModel: ExamineViewModel,
    myListViewModel: MyListViewModel,
    planPrayersViewModel: PlanPrayersViewModel,
    settingsViewModel: SettingsViewModel,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val isConfessionMode by myListViewModel.isConfessionMode.collectAsStateWithLifecycle()
    val selectedSins by myListViewModel.selectedSins.collectAsStateWithLifecycle()
    val selectedCount = selectedSins.size

    // Reset confession mode if we navigate away from MyList
    LaunchedEffect(currentRoute) {
        if (currentRoute != Screen.MyList.route && isConfessionMode) {
            myListViewModel.setConfessionMode(false)
        }
    }

    val isReadingModeActive = (currentRoute == Screen.MyList.route && isConfessionMode)

    fun handleTopBackClick() {
        when {
            isReadingModeActive -> myListViewModel.setConfessionMode(false)
            navController.previousBackStackEntry != null -> navController.popBackStack()
            currentRoute != Screen.Examine.route -> {
                navController.navigate(Screen.Examine.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            else -> backDispatcher?.onBackPressed()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                val containerColor = if (isReadingModeActive) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
                val contentColor = if (isReadingModeActive) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                TopAppBar(
                    navigationIcon = {
                        FilledTonalIconButton(
                            onClick = ::handleTopBackClick,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(38.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isReadingModeActive) {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                },
                                contentColor = contentColor
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_back),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    title = {
                        val titleText = when {
                            isReadingModeActive -> stringResource(R.string.confession_mode)
                            currentRoute == Screen.Examine.route -> stringResource(R.string.tab_examine)
                            currentRoute == Screen.MyList.route -> stringResource(R.string.tab_my_list)
                            currentRoute == Screen.PlanPrayers.route -> stringResource(R.string.tab_plan_prayers)
                            currentRoute == Screen.Settings.route -> stringResource(R.string.settings_title)
                            else -> stringResource(R.string.app_name)
                        }
                        val subtitleText = when {
                            isReadingModeActive -> stringResource(R.string.confession_mode_subtitle)
                            currentRoute == Screen.MyList.route && selectedCount > 0 -> {
                                if (selectedCount == 1) {
                                    stringResource(R.string.selected_count_one)
                                } else {
                                    stringResource(R.string.selected_count_format, selectedCount)
                                }
                            }
                            currentRoute != Screen.Settings.route -> stringResource(R.string.app_name)
                            else -> null
                        }

                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitleText != null) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isReadingModeActive) {
                                        contentColor.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (isReadingModeActive) {
                            FilledTonalButton(
                                onClick = { myListViewModel.setConfessionMode(false) },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.confession_mode_exit),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (currentRoute != Screen.Settings.route) {
                            FilledTonalIconButton(
                                onClick = {
                                    navController.navigate(Screen.Settings.route) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(38.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.settings_title),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = containerColor,
                        titleContentColor = contentColor
                    )
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                )
            }
        },
        bottomBar = {
            if (!isReadingModeActive && currentRoute in bottomNavScreens.map { it.route }) {
                Column {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavScreens.forEach { screen ->
                            val isSelected = currentRoute == screen.route
                            val icon = if (isSelected) screen.selectedIcon else screen.unselectedIcon
                            NavigationBarItem(
                                icon = {
                                    if (screen == Screen.MyList && selectedCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.secondary,
                                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                                ) {
                                                    Text(selectedCount.toString())
                                                }
                                            }
                                        ) {
                                            icon?.let {
                                                Icon(
                                                    imageVector = it,
                                                    contentDescription = stringResource(screen.titleRes)
                                                )
                                            }
                                        }
                                    } else {
                                        icon?.let {
                                            Icon(
                                                imageVector = it,
                                                contentDescription = stringResource(screen.titleRes)
                                            )
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(screen.titleRes),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                selected = isSelected,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                onClick = {
                                    navController.navigate(screen.route) {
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
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Examine.route,
            enterTransition = { fadeIn(animationSpec = tween(200)) },
            exitTransition = { fadeOut(animationSpec = tween(160)) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Examine.route) {
                ExamineScreen(viewModel = examineViewModel)
            }
            composable(Screen.MyList.route) {
                MyListScreen(
                    viewModel = myListViewModel,
                    onExploreClick = {
                        navController.navigate(Screen.Examine.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Screen.PlanPrayers.route) {
                PlanPrayersScreen(viewModel = planPrayersViewModel)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(viewModel = settingsViewModel)
            }
        }
    }
}
