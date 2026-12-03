package com.example.nisehaplanner

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                    val isLocked = hasPasswordSet && !isSessionUnlocked
                    AnimatedContent(
                        targetState = isLocked,
                        transitionSpec = {
                            if (!targetState) {
                                (fadeIn(tween(260)) + scaleIn(initialScale = 0.98f, animationSpec = tween(260))) togetherWith
                                    fadeOut(tween(180))
                            } else {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                            }
                        },
                        label = "lock_app_transition"
                    ) { locked ->
                        if (locked) {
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
                        } else {
                            AppNavigation(
                                examineViewModel = examineViewModel,
                                myListViewModel = myListViewModel,
                                planPrayersViewModel = planPrayersViewModel,
                                settingsViewModel = settingsViewModel,
                                selfAssessmentViewModel = selfAssessmentViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
