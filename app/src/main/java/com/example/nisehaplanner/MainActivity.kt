package com.example.nisehaplanner

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.update.AppUpdateManager
import com.example.nisehaplanner.ui.assessment.SelfAssessmentViewModel
import com.example.nisehaplanner.ui.assessment.SelfAssessmentViewModelFactory
import com.example.nisehaplanner.ui.components.GlassAmbientBackground
import com.example.nisehaplanner.ui.examine.ExamineViewModel
import com.example.nisehaplanner.ui.examine.ExamineViewModelFactory
import com.example.nisehaplanner.ui.lock.BiometricLockScreen
import com.example.nisehaplanner.ui.mylist.MyListViewModel
import com.example.nisehaplanner.ui.mylist.MyListViewModelFactory
import com.example.nisehaplanner.ui.navigation.AppNavigation
import com.example.nisehaplanner.ui.planprayers.PlanPrayersViewModel
import com.example.nisehaplanner.ui.planprayers.PlanPrayersViewModelFactory
import com.example.nisehaplanner.ui.settings.SettingsViewModel
import com.example.nisehaplanner.ui.settings.SettingsViewModelFactory
import com.example.nisehaplanner.ui.theme.NisehaPlannerTheme
import com.example.nisehaplanner.ui.update.AppUpdateViewModel
import com.example.nisehaplanner.ui.update.AppUpdateViewModelFactory
import com.example.nisehaplanner.ui.welcome.WelcomeScreen

private enum class LaunchStage {
    WELCOME,
    LOCKED,
    APP
}

class MainActivity : AppCompatActivity() {

    private val app by lazy { application as NisehaPlannerApplication }

    private val examineViewModel: ExamineViewModel by viewModels {
        ExamineViewModelFactory(app.repository)
    }

    private val myListViewModel: MyListViewModel by viewModels {
        MyListViewModelFactory(app.repository)
    }

    private val planPrayersViewModel: PlanPrayersViewModel by viewModels {
        PlanPrayersViewModelFactory(app.repository)
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModelFactory(
            app.userPreferencesRepository,
            app.securityManager,
            app.repository
        )
    }

    private val selfAssessmentViewModel: SelfAssessmentViewModel by viewModels {
        SelfAssessmentViewModelFactory(app.repository)
    }

    private val appUpdateViewModel: AppUpdateViewModel by viewModels {
        AppUpdateViewModelFactory(app, app.userPreferencesRepository)
    }

    private var notificationUpdateTick by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppUpdateManager.EXTRA_TRIGGER_UPDATE_CHECK, false)) {
            notificationUpdateTick++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(AppUpdateManager.EXTRA_TRIGGER_UPDATE_CHECK, false) == true) {
            notificationUpdateTick++
        }
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        setContent {
            val hasPasswordSet by settingsViewModel.hasPasswordSet.collectAsStateWithLifecycle()
            val isSessionUnlocked by settingsViewModel.isSessionUnlocked.collectAsStateWithLifecycle()
            val isBiometricEnabled by settingsViewModel.isBiometricEnabled.collectAsStateWithLifecycle()
            val cooldownEndEpochMillis by settingsViewModel.cooldownEndEpochMillis.collectAsStateWithLifecycle()
            val fontScale by settingsViewModel.fontScale.collectAsStateWithLifecycle()
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val isDynamicColorEnabled by settingsViewModel.isDynamicColorEnabled.collectAsStateWithLifecycle()
            val loadedAppLanguage by settingsViewModel.loadedAppLanguage.collectAsStateWithLifecycle(initialValue = null)

            LaunchedEffect(loadedAppLanguage) {
                val targetLanguage = loadedAppLanguage ?: return@LaunchedEffect
                val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                val currentCode = currentTags.substringBefore(',').substringBefore('-').ifBlank { null }
                when {
                    targetLanguage == AppLanguage.TIGRINYA && currentCode != AppLanguage.TIGRINYA.code -> {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(AppLanguage.TIGRINYA.code)
                        )
                    }
                    targetLanguage == AppLanguage.AMHARIC && currentCode != null && currentCode != AppLanguage.AMHARIC.code -> {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(AppLanguage.AMHARIC.code)
                        )
                    }
                }
            }

            // Keep FLAG_SECURE enforced
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

            val useDarkTheme = when (themeMode) {
                1 -> false // Force Light
                2 -> true  // Force Dark
                else -> isSystemInDarkTheme() // System default
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { useDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { useDarkTheme }
                )
                onDispose {}
            }

            NisehaPlannerTheme(
                darkTheme = useDarkTheme,
                dynamicColor = isDynamicColorEnabled,
                fontScale = fontScale
            ) {
                GlassAmbientBackground {
                    var showWelcomeSplash by rememberSaveable { mutableStateOf(true) }
                    val isLocked = hasPasswordSet && !isSessionUnlocked
                    val currentStage = when {
                        showWelcomeSplash -> LaunchStage.WELCOME
                        isLocked -> LaunchStage.LOCKED
                        else -> LaunchStage.APP
                    }
                    AnimatedContent(
                        targetState = currentStage,
                        transitionSpec = {
                            when (targetState) {
                                LaunchStage.WELCOME -> fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                LaunchStage.LOCKED -> (fadeIn(tween(340)) + scaleIn(initialScale = 1.02f, animationSpec = tween(340))) togetherWith
                                    fadeOut(tween(260))
                                LaunchStage.APP -> (fadeIn(tween(340)) + scaleIn(initialScale = 0.98f, animationSpec = tween(340))) togetherWith
                                    fadeOut(tween(260))
                            }
                        },
                        label = "launch_stage_transition"
                    ) { stage ->
                        when (stage) {
                            LaunchStage.WELCOME -> {
                                WelcomeScreen(
                                    onFinished = { showWelcomeSplash = false }
                                )
                            }
                            LaunchStage.LOCKED -> {
                                BiometricLockScreen(
                                    isBiometricEnabled = isBiometricEnabled,
                                    cooldownEndEpochMillis = cooldownEndEpochMillis,
                                    onUnlockWithPassword = { password ->
                                        settingsViewModel.verifyAndUnlock(password)
                                    },
                                    onUnlockWithBiometric = {
                                        settingsViewModel.unlockWithBiometric()
                                    },
                                    onCooldownExpired = {
                                        settingsViewModel.clearExpiredCooldown()
                                    },
                                    onConfirmForgotPasswordWipe = {
                                        settingsViewModel.wipeAllDataAndResetSecurity()
                                    }
                                )
                            }
                            LaunchStage.APP -> {
                                AppNavigation(
                                    examineViewModel = examineViewModel,
                                    myListViewModel = myListViewModel,
                                    planPrayersViewModel = planPrayersViewModel,
                                    settingsViewModel = settingsViewModel,
                                    selfAssessmentViewModel = selfAssessmentViewModel,
                                    appUpdateViewModel = appUpdateViewModel,
                                    notificationUpdateTick = notificationUpdateTick
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
