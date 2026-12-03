package com.example.nisehaplanner.ui.lock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.security.CryptoEngine
import com.example.nisehaplanner.data.security.UnlockResult
import com.example.nisehaplanner.ui.components.GlassBox
import com.example.nisehaplanner.ui.components.GlassCard
import com.example.nisehaplanner.ui.components.StaggeredEntrance
import com.example.nisehaplanner.ui.components.rememberScreenVisible
import com.example.nisehaplanner.ui.theme.EthiopicSerifFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BiometricLockScreen(
    isBiometricEnabled: Boolean,
    cooldownEndEpochMillis: Long,
    onUnlockWithPassword: (String) -> UnlockResult,
    onUnlockWithBiometric: () -> Boolean,
    onCooldownExpired: () -> Unit,
    onConfirmForgotPasswordWipe: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val canUseBiometrics = remember { BiometricHelper.isBiometricAvailable(context) }
    val coroutineScope = rememberCoroutineScope()
    val cardBringIntoView = remember { BringIntoViewRequester() }
    val shakeOffset = remember { Animatable(0f) }
    val visible = rememberScreenVisible()

    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val remainingCooldownMs = (cooldownEndEpochMillis - nowMillis).coerceAtLeast(0L)
    val isInCooldown = remainingCooldownMs > 0L
    val remainingSeconds = ceil(remainingCooldownMs / 1000.0).toInt()

    LaunchedEffect(cooldownEndEpochMillis) {
        if (cooldownEndEpochMillis > 0L) {
            while (true) {
                val now = System.currentTimeMillis()
                nowMillis = now
                if (now >= cooldownEndEpochMillis) {
                    onCooldownExpired()
                    errorMessage = null
                    break
                }
                delay(250L)
            }
        }
    }

    val triggerBiometric = {
        if (isBiometricEnabled && canUseBiometrics && !isInCooldown) {
            BiometricHelper.showBiometricPrompt(
                context = context,
                onSucceeded = {
                    onUnlockWithBiometric()
                }
            )
        }
    }

    LaunchedEffect(isBiometricEnabled, canUseBiometrics, isInCooldown) {
        if (isBiometricEnabled && canUseBiometrics && !isInCooldown) {
            triggerBiometric()
        }
    }

    fun submitPassword() {
        if (isInCooldown || password.isEmpty()) return
        when (val result = onUnlockWithPassword(password)) {
            is UnlockResult.Success -> {
                password = ""
                errorMessage = null
            }
            is UnlockResult.InvalidPassword -> {
                password = ""
                errorMessage = context.getString(R.string.wrong_password_attempts, result.remainingAttempts)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                coroutineScope.launch {
                    for (dx in listOf(-22f, 22f, -14f, 14f, -6f, 0f)) {
                        shakeOffset.animateTo(dx, tween(42))
                    }
                }
            }
            is UnlockResult.CooldownActive -> {
                password = ""
                nowMillis = System.currentTimeMillis()
                errorMessage = null
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordWipeDialog(
            onDismiss = { showForgotDialog = false },
            onConfirmWipe = {
                showForgotDialog = false
                onConfirmForgotPasswordWipe()
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StaggeredEntrance(visible = visible, index = 0) {
            GlassBox(
                shape = RoundedCornerShape(24.dp),
                isHighlighted = true,
                modifier = Modifier.size(88.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_confession_banner),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        StaggeredEntrance(visible = visible, index = 1) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.lock_screen_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = EthiopicSerifFamily
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.enter_password_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        StaggeredEntrance(visible = visible, index = 2) {
            GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                .bringIntoViewRequester(cardBringIntoView),
            shape = RoundedCornerShape(26.dp),
            isHighlighted = true
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { input ->
                        if (input.length <= CryptoEngine.MAX_PASSWORD_LENGTH) {
                            password = input
                        }
                    },
                    enabled = !isInCooldown,
                    label = { Text(stringResource(R.string.password_label)) },
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submitPassword() }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusEvent { focusState ->
                            if (focusState.isFocused) {
                                coroutineScope.launch {
                                    delay(200)
                                    cardBringIntoView.bringIntoView()
                                }
                            }
                        }
                )

                if (isInCooldown) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.cooldown_message, remainingSeconds),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                } else if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { submitPassword() },
                    enabled = !isInCooldown && password.length >= CryptoEngine.MIN_PASSWORD_LENGTH,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.unlock_with_password),
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isBiometricEnabled && canUseBiometrics) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = triggerBiometric,
                        enabled = !isInCooldown,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.unlock_with_biometric),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(16.dp))

        StaggeredEntrance(visible = visible, index = 3) {
            TextButton(onClick = { showForgotDialog = true }) {
                Text(
                    text = stringResource(R.string.forgot_password_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ForgotPasswordWipeDialog(
    onDismiss: () -> Unit,
    onConfirmWipe: () -> Unit
) {
    var confirmKeywordInput by remember { mutableStateOf("") }
    val requiredKeyword = stringResource(R.string.forgot_wipe_keyword)
    val isKeywordMatched = confirmKeywordInput.trim() == requiredKeyword

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.forgot_wipe_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.forgot_wipe_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.forgot_wipe_type_instruction),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = confirmKeywordInput,
                    onValueChange = { confirmKeywordInput = it },
                    placeholder = { Text(requiredKeyword) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmWipe,
                enabled = isKeywordMatched,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.forgot_wipe_confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
