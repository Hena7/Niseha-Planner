package com.example.nisehaplanner.ui.update

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nisehaplanner.data.preferences.UserPreferencesRepository
import com.example.nisehaplanner.data.update.AppUpdateInfo
import com.example.nisehaplanner.data.update.AppUpdateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class UpdateErrorReason {
    CHECK_FAILED,
    DOWNLOAD_FAILED,
    INSTALL_FAILED
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val installedVersionName: String) : UpdateUiState
    data class UpdateAvailable(
        val info: AppUpdateInfo,
        val installedVersionName: String
    ) : UpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float
    ) : UpdateUiState
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean
    ) : UpdateUiState
    data class Error(
        val info: AppUpdateInfo?,
        val reason: UpdateErrorReason
    ) : UpdateUiState
}

class AppUpdateViewModel(
    application: Application,
    private val userPreferencesRepository: UserPreferencesRepository
) : AndroidViewModel(application) {

    private val appContext = getApplication<Application>()
    private var hasPerformedAutoCheck = false

    val installedVersionName: String = AppUpdateManager.getInstalledVersion(appContext).second

    private val _updateUiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    fun checkForUpdates(isManual: Boolean) {
        if (!isManual) {
            if (hasPerformedAutoCheck) return
            hasPerformedAutoCheck = true
            if (!AppUpdateManager.isNetworkAvailable(appContext)) return
        }

        if (_updateUiState.value is UpdateUiState.Checking ||
            _updateUiState.value is UpdateUiState.Downloading
        ) {
            return
        }

        viewModelScope.launch {
            _updateUiState.value = UpdateUiState.Checking
            val result = runCatching { AppUpdateManager.fetchLatestUpdate() }
            val remote = result.getOrNull()

            if (result.isFailure || remote == null) {
                _updateUiState.value = if (isManual) {
                    UpdateUiState.Error(null, UpdateErrorReason.CHECK_FAILED)
                } else {
                    UpdateUiState.Idle
                }
                return@launch
            }

            val (installedCode, installedName) = AppUpdateManager.getInstalledVersion(appContext)
            if (AppUpdateManager.isUpdateAvailable(remote, installedCode)) {
                val dismissedCode = userPreferencesRepository.getDismissedUpdateVersionCode()
                _updateUiState.value = UpdateUiState.UpdateAvailable(remote, installedName)
                if (isManual || remote.versionCode != dismissedCode) {
                    _showUpdateDialog.value = true
                }
            } else {
                _updateUiState.value = UpdateUiState.UpToDate(installedName)
            }
        }
    }

    fun startDownloadAndInstall(info: AppUpdateInfo) {
        if (_updateUiState.value is UpdateUiState.Downloading) return
        _showUpdateDialog.value = true
        _updateUiState.value = UpdateUiState.Downloading(info, progress = 0f)

        viewModelScope.launch {
            val downloadResult = runCatching {
                AppUpdateManager.downloadAndVerifyApk(
                    context = appContext,
                    info = info,
                    onProgress = { progress ->
                        _updateUiState.value = UpdateUiState.Downloading(info, progress)
                    }
                )
            }

            val apkFile = downloadResult.getOrNull()
            if (downloadResult.isFailure || apkFile == null) {
                _updateUiState.value = UpdateUiState.Error(info, UpdateErrorReason.DOWNLOAD_FAILED)
                return@launch
            }

            if (AppUpdateManager.canRequestPackageInstalls(appContext)) {
                _updateUiState.value = UpdateUiState.ReadyToInstall(
                    info = info,
                    apkFile = apkFile,
                    needsInstallPermission = false
                )
                if (!AppUpdateManager.launchApkInstaller(appContext, apkFile)) {
                    _updateUiState.value = UpdateUiState.Error(info, UpdateErrorReason.INSTALL_FAILED)
                }
            } else {
                _updateUiState.value = UpdateUiState.ReadyToInstall(
                    info = info,
                    apkFile = apkFile,
                    needsInstallPermission = true
                )
            }
        }
    }

    fun retryInstallAfterPermission() {
        val current = _updateUiState.value as? UpdateUiState.ReadyToInstall ?: return
        if (!current.apkFile.exists()) {
            startDownloadAndInstall(current.info)
            return
        }
        val canInstall = AppUpdateManager.canRequestPackageInstalls(appContext)
        _updateUiState.value = current.copy(needsInstallPermission = !canInstall)
        if (canInstall && !AppUpdateManager.launchApkInstaller(appContext, current.apkFile)) {
            _updateUiState.value = UpdateUiState.Error(current.info, UpdateErrorReason.INSTALL_FAILED)
        }
    }

    fun createUnknownSourcesIntent(): Intent = AppUpdateManager.createUnknownAppSourcesIntent(appContext)

    fun openDialog() {
        when (_updateUiState.value) {
            is UpdateUiState.UpdateAvailable,
            is UpdateUiState.Downloading,
            is UpdateUiState.ReadyToInstall -> _showUpdateDialog.value = true
            is UpdateUiState.Error -> {
                if ((_updateUiState.value as UpdateUiState.Error).info != null) {
                    _showUpdateDialog.value = true
                }
            }
            else -> Unit
        }
    }

    fun dismissDialog() {
        _showUpdateDialog.value = false
        val available = _updateUiState.value as? UpdateUiState.UpdateAvailable ?: return
        viewModelScope.launch {
            userPreferencesRepository.setDismissedUpdateVersionCode(available.info.versionCode)
        }
    }
}

class AppUpdateViewModelFactory(
    private val application: Application,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return AppUpdateViewModel(application, userPreferencesRepository) as T
    }
}
