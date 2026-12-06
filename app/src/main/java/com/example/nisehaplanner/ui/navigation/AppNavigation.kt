package com.example.nisehaplanner.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.prayers.ConfessionalPrayersCatalog
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.ui.assessment.AssessmentOptionsScreen
import com.example.nisehaplanner.ui.assessment.AssessmentOverviewScreen
import com.example.nisehaplanner.ui.assessment.AssessmentQuestionnaireScreen
import com.example.nisehaplanner.ui.assessment.SelfAssessmentViewModel
import com.example.nisehaplanner.ui.components.GlassAmbientBackground
import com.example.nisehaplanner.ui.components.GlassBox
import com.example.nisehaplanner.ui.components.UpdateAvailableDialog
import com.example.nisehaplanner.ui.examine.ExamineScreen
import com.example.nisehaplanner.ui.examine.ExamineViewModel
import com.example.nisehaplanner.ui.home.HomeScreen
import com.example.nisehaplanner.ui.lock.SecuritySetupScreen
import com.example.nisehaplanner.ui.mylist.MyListScreen
import com.example.nisehaplanner.ui.mylist.MyListViewModel
import com.example.nisehaplanner.ui.planprayers.PlanPrayersScreen
import com.example.nisehaplanner.ui.planprayers.PlanPrayersViewModel
import com.example.nisehaplanner.ui.prayers.PrayerReaderScreen
import com.example.nisehaplanner.ui.prayers.PrayersListScreen
import com.example.nisehaplanner.ui.settings.SettingsScreen
import com.example.nisehaplanner.ui.settings.SettingsViewModel
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme
import com.example.nisehaplanner.ui.update.AppUpdateViewModel
import kotlinx.coroutines.launch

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
    object PrayersList : Screen(
        "prayers_list",
        R.string.prayers_section_title,
        null,
        null
    )
    object PrayerReader : Screen(
        "prayer_reader/{prayerId}",
        R.string.prayers_section_title,
        null,
        null
    ) {
        fun createRoute(prayerId: String): String = "prayer_reader/$prayerId"
    }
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
    appUpdateViewModel: AppUpdateViewModel,
    notificationUpdateTick: Int = 0,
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
    val appLanguage by settingsViewModel.appLanguage.collectAsStateWithLifecycle()
    val updateUiState by appUpdateViewModel.updateUiState.collectAsStateWithLifecycle()
    val showUpdateDialog by appUpdateViewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val selectedCount = selectedSins.size

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        appUpdateViewModel.retryInstallAfterPermission()
    }

    LaunchedEffect(Unit) {
        appUpdateViewModel.checkForUpdates(isManual = false)
    }

    LaunchedEffect(notificationUpdateTick) {
        if (notificationUpdateTick > 0) {
            appUpdateViewModel.checkForUpdates(isManual = true)
        }
    }

    if (showUpdateDialog) {
        UpdateAvailableDialog(
            state = updateUiState,
            installedVersionName = appUpdateViewModel.installedVersionName,
            appLanguage = appLanguage,
            onStartDownload = { info -> appUpdateViewModel.startDownloadAndInstall(info) },
            onRequestInstallPermission = {
                installPermissionLauncher.launch(appUpdateViewModel.createUnknownSourcesIntent())
            },
            onLaunchInstaller = { appUpdateViewModel.retryInstallAfterPermission() },
            onDismiss = { appUpdateViewModel.dismissDialog() }
        )
    }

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
    val isPrayerReaderActive = (currentRoute == Screen.PrayerReader.route)
    var activePrayerId by rememberSaveable {
        mutableStateOf(ConfessionalPrayersCatalog.prayers.first().id)
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(isPrayerReaderActive) {
        if (!isPrayerReaderActive && drawerState.isOpen) {
            drawerState.close()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    fun openPrayerReader(prayerId: String) {
        activePrayerId = prayerId
        val targetRoute = Screen.PrayerReader.createRoute(prayerId)
        navController.navigate(targetRoute) {
            launchSingleTop = true
        }
    }

    fun handleTopBackClick() {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Text(
                    text = stringResource(R.string.prayers_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                )
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    ConfessionalPrayersCatalog.getPrayers(appLanguage).forEach { prayer ->
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = prayer.titleAm,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (prayer.id == activePrayerId) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            },
                            selected = prayer.id == activePrayerId,
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                activePrayerId = prayer.id
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    ) {
        val isDark = LocalIsDarkTheme.current
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                Column {
                    val containerColor = when {
                        isReadingModeActive -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                        isDark -> Color(0xFF102133).copy(alpha = 0.56f)
                        else -> Color.White.copy(alpha = 0.65f)
                    }
                    val contentColor = if (isReadingModeActive) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    TopAppBar(
                        navigationIcon = {
                            val showBackButton = showSecuritySetupOverlay ||
                                isReadingModeActive ||
                                (currentRoute != null && currentRoute != Screen.Home.route)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (showBackButton) {
                                    IconButton(onClick = ::handleTopBackClick) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.navigate_back),
                                            tint = contentColor
                                        )
                                    }
                                }
                                if (!showSecuritySetupOverlay && isPrayerReaderActive) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch { drawerState.open() }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = stringResource(R.string.prayer_menu_open),
                                            tint = contentColor
                                        )
                                    }
                                }
                            }
                        },
                        title = {
                            val titleText = when {
                                showSecuritySetupOverlay -> stringResource(R.string.security_setup_title)
                                isReadingModeActive -> stringResource(R.string.confession_mode)
                                isPrayerReaderActive -> ConfessionalPrayersCatalog.findById(activePrayerId, appLanguage).titleAm
                                currentRoute == Screen.PrayersList.route -> stringResource(R.string.prayers_section_title)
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
                                isPrayerReaderActive -> stringResource(R.string.prayers_section_title)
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

                        AnimatedContent(
                            targetState = titleText to subtitleText,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "top_bar_title"
                        ) { (animatedTitle, animatedSubtitle) ->
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = animatedTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (animatedSubtitle != null) {
                                    Text(
                                        text = animatedSubtitle,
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
                            IconButton(
                                onClick = {
                                    navController.navigate(Screen.Settings.route) {
                                        launchSingleTop = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.settings_title),
                                    tint = MaterialTheme.colorScheme.onSurface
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
                    thickness = 0.6.dp,
                    color = if (isDark) {
                        Color.White.copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.75f)
                    }
                )
            }
        },
        bottomBar = {
            if (!showSecuritySetupOverlay && !isReadingModeActive && currentRoute in bottomNavScreens.map { it.route }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    GlassBox(
                        shape = RoundedCornerShape(34.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomNavScreens.forEach { screen ->
                                val isSelected = currentRoute == screen.route
                                val icon = if (isSelected) screen.selectedIcon else screen.unselectedIcon
                                val pillBg = when {
                                    isSelected && isDark -> Color.White.copy(alpha = 0.18f)
                                    isSelected && !isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                }
                                val itemTint = if (isSelected) {
                                    if (isDark) Color.White else MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val interactionSource = remember { MutableInteractionSource() }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(pillBg)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) {
                                            if (screen == Screen.MyList) {
                                                runProtectedAction { navigateToTab(screen.route) }
                                            } else {
                                                navigateToTab(screen.route)
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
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
                                                    contentDescription = stringResource(screen.titleRes),
                                                    tint = itemTint,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        icon?.let {
                                            Icon(
                                                imageVector = it,
                                                contentDescription = stringResource(screen.titleRes),
                                                tint = itemTint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(screen.titleRes),
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = itemTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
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
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            val bottomRoutes = remember { bottomNavScreens.map { it.route }.toSet() }
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = {
                    if (initialState.destination.route in bottomRoutes && targetState.destination.route in bottomRoutes) {
                        fadeIn(animationSpec = tween(190))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { fullWidth -> (fullWidth * 0.16f).toInt() },
                            animationSpec = tween(240)
                        ) + fadeIn(animationSpec = tween(220))
                    }
                },
                exitTransition = {
                    if (initialState.destination.route in bottomRoutes && targetState.destination.route in bottomRoutes) {
                        fadeOut(animationSpec = tween(140))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -(fullWidth * 0.10f).toInt() },
                            animationSpec = tween(200)
                        ) + fadeOut(animationSpec = tween(160))
                    }
                },
                popEnterTransition = {
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> -(fullWidth * 0.14f).toInt() },
                        animationSpec = tween(240)
                    ) + fadeIn(animationSpec = tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> (fullWidth * 0.18f).toInt() },
                        animationSpec = tween(220)
                    ) + fadeOut(animationSpec = tween(170))
                },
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
                        onOpenPrayers = {
                            navController.navigate(Screen.PrayersList.route) {
                                launchSingleTop = true
                            }
                        },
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
                        appLanguage = appLanguage,
                        onExploreClick = { navigateToTab(Screen.Examine.route) },
                        onProtectAction = ::runProtectedAction
                    )
                }
                composable(Screen.PlanPrayers.route) {
                    PlanPrayersScreen(
                        viewModel = planPrayersViewModel,
                        appLanguage = appLanguage,
                        onOpenPrayer = { prayerId -> openPrayerReader(prayerId) },
                        onProtectAction = ::runProtectedAction
                    )
                }
                composable(Screen.PrayersList.route) {
                    PrayersListScreen(
                        onSelectPrayer = { prayerId -> openPrayerReader(prayerId) },
                        prayers = ConfessionalPrayersCatalog.getPrayers(appLanguage)
                    )
                }
                composable(
                    route = Screen.PrayerReader.route,
                    arguments = listOf(navArgument("prayerId") { type = NavType.StringType })
                ) {
                    PrayerReaderScreen(
                        prayerId = activePrayerId,
                        appLanguage = appLanguage,
                        onSelectPrayer = { targetId ->
                            activePrayerId = targetId
                        }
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
                        appLanguage = appLanguage,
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
                        },
                        updateUiState = updateUiState,
                        installedVersionName = appUpdateViewModel.installedVersionName,
                        onCheckForUpdates = { appUpdateViewModel.checkForUpdates(isManual = true) },
                        onOpenUpdateDialog = { appUpdateViewModel.openDialog() }
                    )
                }
            }

            AnimatedVisibility(
                visible = showSecuritySetupOverlay,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
            ) {
                GlassAmbientBackground(modifier = Modifier.fillMaxSize()) {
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
}
