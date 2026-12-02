package com.example.nisehaplanner.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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

sealed class Screen(val route: String, val titleRes: Int, val icon: ImageVector?) {
    object Examine : Screen("examine", R.string.tab_examine, Icons.Default.Search)
    object MyList : Screen("my_list", R.string.tab_my_list, Icons.Default.List)
    object PlanPrayers : Screen("plan_prayers", R.string.tab_plan_prayers, Icons.Default.DateRange)
    object Settings : Screen("settings", R.string.settings_title, Icons.Default.Settings)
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

    val isConfessionMode by myListViewModel.isConfessionMode.collectAsStateWithLifecycle()

    // Reset confession mode if we navigate away from MyList
    LaunchedEffect(currentRoute) {
        if (currentRoute != Screen.MyList.route && isConfessionMode) {
            myListViewModel.setConfessionMode(false)
        }
    }

    val isReadingModeActive = (currentRoute == Screen.MyList.route && isConfessionMode)

    Scaffold(
        topBar = {
            if (!isReadingModeActive) {
                TopAppBar(
                    title = {
                        val currentScreen = when (currentRoute) {
                            Screen.Examine.route -> stringResource(R.string.tab_examine)
                            Screen.MyList.route -> stringResource(R.string.tab_my_list)
                            Screen.PlanPrayers.route -> stringResource(R.string.tab_plan_prayers)
                            Screen.Settings.route -> stringResource(R.string.settings_title)
                            else -> stringResource(R.string.app_name)
                        }
                        Text(
                            text = currentScreen,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        if (currentRoute != Screen.Settings.route) {
                            IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.settings_title)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        bottomBar = {
            if (!isReadingModeActive && currentRoute in bottomNavScreens.map { it.route }) {
                NavigationBar {
                    bottomNavScreens.forEach { screen ->
                        NavigationBarItem(
                            icon = {
                                screen.icon?.let { icon ->
                                    Icon(imageVector = icon, contentDescription = stringResource(screen.titleRes))
                                }
                            },
                            label = { Text(stringResource(screen.titleRes)) },
                            selected = currentRoute == screen.route,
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
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Examine.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Examine.route) {
                ExamineScreen(viewModel = examineViewModel)
            }
            composable(Screen.MyList.route) {
                MyListScreen(viewModel = myListViewModel)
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
