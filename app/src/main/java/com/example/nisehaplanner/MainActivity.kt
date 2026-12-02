package com.example.nisehaplanner

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.ui.assessment.SelfAssessmentViewModel
import com.example.nisehaplanner.ui.assessment.SelfAssessmentViewModelFactory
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

    private val repository by lazy {
        (application as NisehaPlannerApplication).repository
    }

    private val userPreferencesRepository by lazy {
        (application as NisehaPlannerApplication).userPreferencesRepository
    }

    private val examineViewModel: ExamineViewModel by viewModels {
        ExamineViewModelFactory(repository)
    }

    private val myListViewModel: MyListViewModel by viewModels {
        MyListViewModelFactory(repository)
    }

    private val planPrayersViewModel: PlanPrayersViewModel by viewModels {
        PlanPrayersViewModelFactory(repository)
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModelFactory(userPreferencesRepository)
    }

    private val selfAssessmentViewModel: SelfAssessmentViewModel by viewModels {
        SelfAssessmentViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val isFlagSecureEnabled by settingsViewModel.isFlagSecureEnabled.collectAsStateWithLifecycle()
            val isBiometricEnabled by settingsViewModel.isBiometricEnabled.collectAsStateWithLifecycle()
            val fontScale by settingsViewModel.fontScale.collectAsStateWithLifecycle()
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val isDynamicColorEnabled by settingsViewModel.isDynamicColorEnabled.collectAsStateWithLifecycle()

            var isUnlocked by remember { mutableStateOf(!isBiometricEnabled) }

            // Handle FLAG_SECURE dynamically
            if (isFlagSecureEnabled) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }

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
                if (isBiometricEnabled && !isUnlocked) {
                    BiometricLockScreen(
                        onUnlocked = { isUnlocked = true }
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
