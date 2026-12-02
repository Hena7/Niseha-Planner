package com.example.nisehaplanner.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.nisehaplanner.ui.assessment.AssessmentOptionsScreen
import com.example.nisehaplanner.ui.assessment.AssessmentOverviewScreen
import com.example.nisehaplanner.ui.assessment.AssessmentQuestionnaireScreen
import com.example.nisehaplanner.ui.assessment.SelfAssessmentViewModel
import com.example.nisehaplanner.ui.examine.ExamineScreen
import com.example.nisehaplanner.ui.examine.ExamineViewModel
import com.example.nisehaplanner.ui.home.HomeScreen
import com.example.nisehaplanner.ui.lock.SecuritySetupScreen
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
    object Home : Screen(
        "home",
        R.string.tab_home,
        Icons.Rounded.Home,
        Icons.Outlined.Home
    )
    object Examine : Screen(
        "examine",
        R.string.tab_examine,
        Icons.AutoMirrored.Rounded.ManageSearch,
        Icons.AutoMirrored.Outlined.ManageSearch
    )
    object MyList : Screen(
        "my_list",
        R.string.tab_my_list,
        Icons.AutoMirrored.Rounded.FactCheck,
        Icons.AutoMirrored.Outlined.FactCheck
    )
    object PlanPrayers : Screen(
        "plan_prayers",
        R.string.tab_plan_prayers,
        Icons.AutoMirrored.Rounded.EventNote,
        Icons.AutoMirrored.Outlined.EventNote
    )
    object AssessmentOptions : Screen(
        "assessment_options",
        R.string.assessment_title,
        null,
        null
    )
    object AssessmentOverview : Screen(
        "assessment_overview",
        R.string.questionnaire_overview_title,
        null,
        null
    )
    object AssessmentQuestionnaire : Screen(
        "assessment_questionnaire",
        R.string.assessment_title,
        null,
        null
    )
    object Settings : Screen(
        "settings",
        R.string.settings_title,
        null,
        null
    )
}

val bottomNavScreens = listOf(
    Screen.Home,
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
    selfAssessmentViewModel: SelfAssessmentViewModel,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val isConfessionMode by myListViewModel.isConfessionMode.collectAsStateWithLifecycle()
    val selectedSins by myListViewModel.selectedSins.collectAsStateWithLifecycle()
    val daysSinceLastConfession by planPrayersViewModel.daysSinceLastConfession.collectAsStateWithLifecycle()
    val hasSeenDisclaimer by settingsViewModel.hasSeenDisclaimer.collectAsStateWithLifecycle()
    val hasPasswordSet by settingsViewModel.hasPasswordSet.collectAsStateWithLifecycle()
    val requiresSecuritySetupRedirect by settingsViewModel.requiresSecuritySetupRedirect.collectAsStateWithLifecycle()
    val selectedCount = selectedSins.size

    var showSecuritySetupOverlay by remember { mutableStateOf(false) }
    var isJitTriggered by remember { mutableStateOf(false) }
    var pendingProtectedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun runProtectedAction(action: () -> Unit) {
        if (hasPasswordSet) {
            action()
        } else {
            pendingProtectedAction = action
            isJitTriggered = true
            showSecuritySetupOverlay = true
        }
    }

    LaunchedEffect(requiresSecuritySetupRedirect) {
        if (requiresSecuritySetupRedirect) {
            settingsViewModel.consumeSecuritySetupRedirect()
            navigateToTab(Screen.Home.route)
            pendingProtectedAction = null
            isJitTriggered = false
            showSecuritySetupOverlay = true
        }
    }

    BackHandler(enabled = showSecuritySetupOverlay) {
        showSecuritySetupOverlay = false
        pendingProtectedAction = null
        isJitTriggered = false
    }

    // Reset confession mode if we navigate away from MyList
    LaunchedEffect(currentRoute) {
        if (currentRoute != Screen.MyList.route && isConfessionMode) {
            myListViewModel.setConfessionMode(false)
        }
    }

    val isReadingModeActive = (currentRoute == Screen.MyList.route && isConfessionMode)

    fun handleTopBackClick() {
        when {
            showSecuritySetupOverlay -> {
                showSecuritySetupOverlay = false
                pendingProtectedAction = null
                isJitTriggered = false
            }
            isReadingModeActive -> myListViewModel.setConfessionMode(false)
            navController.previousBackStackEntry != null -> navController.popBackStack()
            currentRoute != Screen.Home.route -> navigateToTab(Screen.Home.route)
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
                            showSecuritySetupOverlay -> stringResource(R.string.security_setup_title)
                            isReadingModeActive -> stringResource(R.string.confession_mode)
                            currentRoute == Screen.Home.route -> stringResource(R.string.app_name)
                            currentRoute == Screen.Examine.route -> stringResource(R.string.tab_examine)
                            currentRoute == Screen.MyList.route -> stringResource(R.string.tab_my_list)
                            currentRoute == Screen.PlanPrayers.route -> stringResource(R.string.tab_plan_prayers)
                            currentRoute == Screen.AssessmentOptions.route -> stringResource(R.string.assessment_title)
                            currentRoute == Screen.AssessmentOverview.route -> stringResource(R.string.assessment_title)
                            currentRoute == Screen.AssessmentQuestionnaire.route -> stringResource(R.string.assessment_title)
                            currentRoute == Screen.Settings.route -> stringResource(R.string.settings_title)
                            else -> stringResource(R.string.app_name)
                        }
                        val subtitleText = when {
                            showSecuritySetupOverlay -> stringResource(R.string.app_name)
                            isReadingModeActive -> stringResource(R.string.confession_mode_subtitle)
                            currentRoute == Screen.Home.route -> stringResource(R.string.home_subtitle)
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
                        if (showSecuritySetupOverlay) {
                            // No extra top-bar actions during security setup
                        } else if (isReadingModeActive) {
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
            if (!showSecuritySetupOverlay && !isReadingModeActive && currentRoute in bottomNavScreens.map { it.route }) {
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
                                    if (screen == Screen.MyList) {
                                        runProtectedAction { navigateToTab(screen.route) }
                                    } else {
                                        navigateToTab(screen.route)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = { fadeIn(animationSpec = tween(200)) },
                exitTransition = { fadeOut(animationSpec = tween(160)) },
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        selectedSinsCount = selectedCount,
                        daysSinceLastConfession = daysSinceLastConfession,
                        hasSeenDisclaimer = hasSeenDisclaimer,
                        onMarkDisclaimerSeen = { settingsViewModel.markDisclaimerSeen() },
                        onStartSelfAssessment = {
                            navController.navigate(Screen.AssessmentOptions.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenPrayers = { navigateToTab(Screen.PlanPrayers.route) },
                        onOpenMyList = { runProtectedAction { navigateToTab(Screen.MyList.route) } }
                    )
                }
                composable(Screen.Examine.route) {
                    ExamineScreen(
                        viewModel = examineViewModel,
                        onProtectAction = ::runProtectedAction
                    )
                }
                composable(Screen.MyList.route) {
                    MyListScreen(
                        viewModel = myListViewModel,
                        onExploreClick = { navigateToTab(Screen.Examine.route) },
                        onProtectAction = ::runProtectedAction
                    )
                }
                composable(Screen.PlanPrayers.route) {
                    PlanPrayersScreen(
                        viewModel = planPrayersViewModel,
                        onProtectAction = ::runProtectedAction
                    )
                }
                composable(Screen.AssessmentOptions.route) {
                    AssessmentOptionsScreen(
                        viewModel = selfAssessmentViewModel,
                        onContinueGuided = {
                            navController.navigate(Screen.AssessmentOverview.route) {
                                launchSingleTop = true
                            }
                        },
                        onContinueChecklist = { over18, married, servant ->
                            examineViewModel.setGuideScope(over18, married, servant)
                            navigateToTab(Screen.Examine.route)
                        }
                    )
                }
                composable(Screen.AssessmentOverview.route) {
                    AssessmentOverviewScreen(
                        viewModel = selfAssessmentViewModel,
                        onStartPart = { part ->
                            selfAssessmentViewModel.startNewSession(part)
                            navController.navigate(Screen.AssessmentQuestionnaire.route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Screen.AssessmentQuestionnaire.route) {
                    AssessmentQuestionnaireScreen(
                        viewModel = selfAssessmentViewModel,
                        onFinishAssessment = { navigateToTab(Screen.MyList.route) },
                        onProtectAction = ::runProtectedAction
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onOpenSecuritySetup = {
                            isJitTriggered = false
                            pendingProtectedAction = null
                            showSecuritySetupOverlay = true
                        }
                    )
                }
            }

            if (showSecuritySetupOverlay) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    SecuritySetupScreen(
                        showJitNotice = isJitTriggered,
                        onPasswordCreated = { pwd -> settingsViewModel.setupPassword(pwd) },
                        onBiometricChoice = { enabled -> settingsViewModel.setBiometricEnabled(enabled) },
                        onSetupCompleted = {
                            showSecuritySetupOverlay = false
                            isJitTriggered = false
                            val action = pendingProtectedAction
                            pendingProtectedAction = null
                            action?.invoke()
                        },
                        onCancel = {
                            showSecuritySetupOverlay = false
                            isJitTriggered = false
                            pendingProtectedAction = null
                        }
                    )
                }
            }
        }
    }
}
