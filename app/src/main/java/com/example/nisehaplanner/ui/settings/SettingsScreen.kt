package com.example.nisehaplanner.ui.settings

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.security.CryptoEngine
import com.example.nisehaplanner.data.security.UnlockResult
import com.example.nisehaplanner.ui.components.GlassBox
import com.example.nisehaplanner.ui.components.GlassCard
import com.example.nisehaplanner.ui.components.StaggeredEntrance
import com.example.nisehaplanner.ui.components.rememberScreenVisible
import com.example.nisehaplanner.ui.lock.BiometricHelper
import com.example.nisehaplanner.ui.lock.PasswordRuleRow
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme
import com.example.nisehaplanner.ui.update.UpdateErrorReason
import com.example.nisehaplanner.ui.update.UpdateUiState
import kotlin.math.ceil

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenSecuritySetup: () -> Unit = {},
    updateUiState: UpdateUiState = UpdateUiState.Idle,
    installedVersionName: String = "1.1",
    onCheckForUpdates: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasPasswordSet by viewModel.hasPasswordSet.collectAsStateWithLifecycle()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val fontScale by viewModel.fontScale.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isDynamicColorEnabled by viewModel.isDynamicColorEnabled.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    val canUseBiometrics = remember { BiometricHelper.isBiometricAvailable(context) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    val visible = rememberScreenVisible()

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onChangePassword = { current, newPass ->
                viewModel.changePassword(current, newPass)
            },
            onPasswordChanged = {
                showChangePasswordDialog = false
                Toast.makeText(
                    context,
                    context.getString(R.string.password_changed_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Security & Privacy Group
        item {
            StaggeredEntrance(visible = visible, index = 0) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionTitle(title = stringResource(R.string.security_privacy))
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column {
                    // Password Setup / Change Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (hasPasswordSet) {
                                    showChangePasswordDialog = true
                                } else {
                                    onOpenSecuritySetup()
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (hasPasswordSet) R.string.change_password_title else R.string.setup_password_title
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    if (hasPasswordSet) R.string.password_set_status else R.string.password_not_set_status
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )

                    // Biometric Unlock Toggle Row
                    val biometricSubtitle = when {
                        !hasPasswordSet -> stringResource(R.string.biometric_requires_password)
                        !canUseBiometrics -> stringResource(R.string.biometric_unavailable)
                        else -> stringResource(R.string.biometric_desc)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !hasPasswordSet) {
                                onOpenSecuritySetup()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.biometric_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = biometricSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = hasPasswordSet && canUseBiometrics && isBiometricEnabled,
                            enabled = hasPasswordSet && canUseBiometrics,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    BiometricHelper.showBiometricPrompt(
                                        context = context,
                                        onSucceeded = { viewModel.setBiometricEnabled(true) }
                                    )
                                } else {
                                    viewModel.setBiometricEnabled(false)
                                }
                            }
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )

                    // Screen Protection (Always Enabled)
                    SettingsSwitchRow(
                        title = stringResource(R.string.flag_secure_title),
                        subtitle = stringResource(R.string.flag_secure_always_on),
                        checked = true,
                        enabled = false,
                        onCheckedChange = {}
                    )
                }
            }
                }
            }
        }

        // Appearance & Font Group
        item {
            StaggeredEntrance(visible = visible, index = 1) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionTitle(title = stringResource(R.string.appearance))
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column {
                    // App Language Selector
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.language_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedPillSelector(
                            options = listOf(
                                AppLanguage.AMHARIC to stringResource(R.string.language_amharic),
                                AppLanguage.TIGRINYA to stringResource(R.string.language_tigrinya)
                            ),
                            selectedValue = appLanguage,
                            onSelect = { selectedLanguage ->
                                if (selectedLanguage != appLanguage) {
                                    viewModel.setAppLanguage(selectedLanguage)
                                }
                            }
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )

                    // Theme Mode Selector
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.theme_mode_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedPillSelector(
                            options = listOf(
                                0 to stringResource(R.string.theme_mode_system),
                                1 to stringResource(R.string.theme_mode_light),
                                2 to stringResource(R.string.theme_mode_dark)
                            ),
                            selectedValue = themeMode,
                            onSelect = { viewModel.setThemeMode(it) }
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )

                    // Font Size Selector
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.font_size_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SegmentedPillSelector(
                            options = listOf(
                                0.9f to stringResource(R.string.font_size_small),
                                1.0f to stringResource(R.string.font_size_normal),
                                1.2f to stringResource(R.string.font_size_large)
                            ),
                            selectedValue = fontScale,
                            onSelect = { viewModel.setFontScale(it) }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.dynamic_color_title),
                            subtitle = null,
                            checked = isDynamicColorEnabled,
                            enabled = true,
                            onCheckedChange = { viewModel.setDynamicColorEnabled(it) }
                        )
                    }
                }
            }
                }
            }
        }

        // About App Section (ስለ መተግበሪያው)
        item {
            StaggeredEntrance(visible = visible, index = 2) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionTitle(title = stringResource(R.string.about_app))
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                isHighlighted = true
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_confession_banner),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.app_version_format, installedVersionName),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.privacy_guarantee),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )

                    val updateStatusText = when (updateUiState) {
                        is UpdateUiState.Checking -> stringResource(R.string.update_checking_desc)
                        is UpdateUiState.UpToDate -> stringResource(
                            R.string.update_up_to_date_desc,
                            updateUiState.installedVersionName
                        )
                        is UpdateUiState.UpdateAvailable -> stringResource(
                            R.string.update_available_desc,
                            updateUiState.info.versionName
                        )
                        is UpdateUiState.Downloading -> stringResource(
                            R.string.update_downloading_progress,
                            (updateUiState.progress * 100).toInt().coerceIn(0, 100)
                        )
                        is UpdateUiState.ReadyToInstall -> stringResource(
                            R.string.update_available_desc,
                            updateUiState.info.versionName
                        )
                        is UpdateUiState.Error -> when (updateUiState.reason) {
                            UpdateErrorReason.CHECK_FAILED -> stringResource(R.string.update_error_check_desc)
                            UpdateErrorReason.DOWNLOAD_FAILED -> stringResource(R.string.update_download_failed)
                            UpdateErrorReason.INSTALL_FAILED -> stringResource(R.string.update_install_failed)
                        }
                        UpdateUiState.Idle -> stringResource(R.string.update_check_idle_desc)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (updateUiState) {
                                    is UpdateUiState.UpdateAvailable,
                                    is UpdateUiState.Downloading,
                                    is UpdateUiState.ReadyToInstall -> onOpenUpdateDialog()
                                    else -> onCheckForUpdates()
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.update_check_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = updateStatusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (updateUiState is UpdateUiState.UpdateAvailable) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (updateUiState is UpdateUiState.Checking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_enda_iyesus_gibi_gubae),
                            contentDescription = stringResource(R.string.branding_org_name),
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.branding_attribution_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.branding_org_name),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.branding_prepared_by),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
                }
            }
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onChangePassword: (current: String, newPassword: String) -> UnlockResult,
    onPasswordChanged: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isLengthValid = CryptoEngine.isValidPassword(newPassword)
    val isMatchValid = newPassword.isNotEmpty() && newPassword == confirmPassword
    val canSubmit = currentPassword.isNotEmpty() && isLengthValid && isMatchValid

    val visualTransformation = if (showPasswords) {
        VisualTransformation.None
    } else {
        PasswordVisualTransformation()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.change_password_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { showPasswords = !showPasswords }) {
                    Icon(
                        imageVector = if (showPasswords) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { if (it.length <= CryptoEngine.MAX_PASSWORD_LENGTH) currentPassword = it },
                    label = { Text(stringResource(R.string.current_password_label)) },
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { if (it.length <= CryptoEngine.MAX_PASSWORD_LENGTH) newPassword = it },
                    label = { Text(stringResource(R.string.new_password_label)) },
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { if (it.length <= CryptoEngine.MAX_PASSWORD_LENGTH) confirmPassword = it },
                    label = { Text(stringResource(R.string.confirm_password_label)) },
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                PasswordRuleRow(
                    text = stringResource(R.string.password_rule_length),
                    satisfied = isLengthValid,
                    isDark = isDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                PasswordRuleRow(
                    text = stringResource(R.string.password_rule_match),
                    satisfied = isMatchValid,
                    isDark = isDark
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(50),
                enabled = canSubmit,
                onClick = {
                    when (val result = onChangePassword(currentPassword, newPassword)) {
                        is UnlockResult.Success -> onPasswordChanged()
                        is UnlockResult.InvalidPassword -> {
                            errorMessage = context.getString(
                                R.string.wrong_password_attempts,
                                result.remainingAttempts
                            )
                        }
                        is UnlockResult.CooldownActive -> {
                            val sec = ceil(
                                (result.cooldownEndEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L) / 1000.0
                            ).toInt()
                            errorMessage = context.getString(R.string.cooldown_message, sec)
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.save_password_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun <T> SegmentedPillSelector(
    options: List<Pair<T, String>>,
    selectedValue: T,
    onSelect: (T) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    GlassBox(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (value, label) ->
                val isSelected = selectedValue == value
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isSelected && isDark -> Color.White.copy(alpha = 0.18f)
                        isSelected && !isDark -> MaterialTheme.colorScheme.secondaryContainer
                        else -> Color.Transparent
                    },
                    border = if (isSelected) {
                        BorderStroke(
                            1.dp,
                            if (isDark) Color.White.copy(alpha = 0.28f)
                            else MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        )
                    } else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(value) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
