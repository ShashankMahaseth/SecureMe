package com.example.secureme.presentation.applock

import android.app.Application
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.domain.model.AppInfo
import com.example.secureme.domain.usecase.VerifyAppLockPinUseCase
import com.example.secureme.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AppLockViewModel @Inject constructor(
    private val application: Application,
    private val secureDataStore: SecureDataStore,
    private val verifyAppLockPinUseCase: VerifyAppLockPinUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppLockUiState>(AppLockUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _authRequest = MutableSharedFlow<AuthRequest>()
    val authRequest = _authRequest.asSharedFlow()

    private val _captureSignal = MutableSharedFlow<String>()
    val captureSignal = _captureSignal.asSharedFlow()

    private val _lockoutTimeRemaining = MutableStateFlow(0L)
    val lockoutTimeRemaining = _lockoutTimeRemaining.asStateFlow()

    private var allApps = listOf<AppInfo>()
    private var pendingAppToggle: AppInfo? = null
    private var timerJob: Job? = null
    private val INITIAL_LOCKOUT = 30000L // 30 seconds

    init {
        checkSecuritySetup()
        checkLockout()
    }

    private fun checkLockout() {
        val lockoutTimestamp = secureDataStore.getAppLockLockoutTimestamp()
        val duration = secureDataStore.getAppLockLockoutDuration().takeIf { it > 0 } ?: INITIAL_LOCKOUT
        val currentTime = System.currentTimeMillis()
        
        if (currentTime < lockoutTimestamp + duration) {
            startTimer(lockoutTimestamp + duration - currentTime)
        }
    }

    private fun startTimer(initialTimeMs: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = initialTimeMs
            while (remaining > 0) {
                _lockoutTimeRemaining.value = remaining / 1000
                delay(1000)
                remaining -= 1000
            }
            _lockoutTimeRemaining.value = 0
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.value = AppLockUiState.Loading
            val lockedApps = secureDataStore.getLockedApps()
            
            allApps = withContext(Dispatchers.IO) {
                val pm = application.packageManager
                val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                
                val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                val resolveInfo = pm.resolveActivity(homeIntent, 0)
                val launcherPackage = resolveInfo?.activityInfo?.packageName
                
                apps.filter { 
                    val isSystem = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    val isSelf = it.packageName == application.packageName
                    val isLauncherOrSysUi = it.packageName == launcherPackage || it.packageName == "com.android.systemui"
                    
                    !isSystem && !isSelf && !isLauncherOrSysUi
                }.map { app ->
                    AppInfo(
                        name = app.loadLabel(pm).toString(),
                        packageName = app.packageName,
                        icon = app.loadIcon(pm),
                        isLocked = lockedApps.contains(app.packageName)
                    )
                }.sortedWith(compareByDescending<AppInfo> { it.isLocked }.thenBy { it.name })
            }
            filterApps()
        }
    }


    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        filterApps()
    }

    private fun filterApps() {
        val query = _searchQuery.value.lowercase()
        val filtered = if (query.isEmpty()) {
            allApps
        } else {
            allApps.filter { it.name.lowercase().contains(query) || it.packageName.lowercase().contains(query) }
        }
        _uiState.value = AppLockUiState.Success(filtered)
    }

    fun requestToggleLock(appInfo: AppInfo) {
        pendingAppToggle = appInfo
        viewModelScope.launch {
            if (secureDataStore.getAppLockPinHash() == null) {
                _authRequest.emit(AuthRequest.SetupRequired)
            } else if (appInfo.isLocked) {
                _authRequest.emit(AuthRequest.PinOnly(appInfo))
            } else {
                _authRequest.emit(AuthRequest.FullAuth(appInfo))
            }
        }
    }

    fun onAuthSuccess() {
        val app = pendingAppToggle ?: return
        viewModelScope.launch {
            if (app.isLocked) {
                secureDataStore.removeLockedApp(app.packageName)
            } else {
                secureDataStore.addLockedApp(app.packageName)
            }
            
            // TACTICAL ENGINE ADJUSTMENT:
            // AppLockService polling service is completely disabled to satisfy the requirement to remove the persistent notification.
            // The system now relies exclusively on the high-performance Accessibility Service (AppLockerService).
            val lockedApps = secureDataStore.getLockedApps()
            secureDataStore.setAppLockServiceEnabled(lockedApps.isNotEmpty())
            
            allApps = allApps.map {
                if (it.packageName == app.packageName) it.copy(isLocked = !it.isLocked) else it
            }.sortedWith(compareByDescending<AppInfo> { it.isLocked }.thenBy { it.name })
            filterApps()
            pendingAppToggle = null
        }
    }

    private val _isAccessibilityEnabled = MutableStateFlow(false)
    val isAccessibilityEnabled = _isAccessibilityEnabled.asStateFlow()

    private val _isUsageAccessEnabled = MutableStateFlow(false)
    val isUsageAccessEnabled = _isUsageAccessEnabled.asStateFlow()

    private val _isOverlayEnabled = MutableStateFlow(false)
    val isOverlayEnabled = _isOverlayEnabled.asStateFlow()

    fun updatePermissionStates() {
        _isAccessibilityEnabled.value = isAccessibilityServiceEnabled()
        _isUsageAccessEnabled.value = hasUsageStatsPermission()
        _isOverlayEnabled.value = hasOverlayPermission()
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponentName = android.content.ComponentName(application, com.example.secureme.service.AppLockerService::class.java)
        val enabledServicesSetting = android.provider.Settings.Secure.getString(
            application.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        
        val colonSplitter = android.text.TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)
        while (colonSplitter.hasNext()) {
            val componentNameString = colonSplitter.next()
            val enabledService = android.content.ComponentName.unflattenFromString(componentNameString)
            if (enabledService != null && enabledService == expectedComponentName) {
                return true
            }
        }
        return false
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = application.getSystemService(android.content.Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                application.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                application.packageName
            )
        }
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }

    private fun hasOverlayPermission(): Boolean {
        return android.provider.Settings.canDrawOverlays(application)
    }

    private fun checkSecuritySetup() {
        loadApps()
    }

    fun verifyPin(pin: String, onResult: (Boolean, String?) -> Unit) {
        if (_lockoutTimeRemaining.value > 0) {
            onResult(false, "System locked for ${_lockoutTimeRemaining.value}s")
            return
        }

        viewModelScope.launch {
            val isValid = verifyAppLockPinUseCase(pin)
            if (isValid) {
                secureDataStore.setAppLockFailedAttempts(0)
                secureDataStore.setAppLockLockoutDuration(INITIAL_LOCKOUT)
                onResult(true, null)
            } else {
                val attempts = secureDataStore.getAppLockFailedAttempts() + 1
                secureDataStore.setAppLockFailedAttempts(attempts)
                
                if (attempts >= 3) {
                    val uid = authRepository.getCurrentUser() ?: "unknown"
                    _captureSignal.emit(uid)
                    
                    val currentDuration = secureDataStore.getAppLockLockoutDuration().takeIf { it > 0 } ?: INITIAL_LOCKOUT
                    secureDataStore.setAppLockLockoutTimestamp(System.currentTimeMillis())
                    
                    startTimer(currentDuration)
                    secureDataStore.setAppLockLockoutDuration(currentDuration * 2)
                    
                    onResult(false, "Max attempts reached. Evidence captured. System locked for ${currentDuration / 1000}s.")
                } else {
                    onResult(false, "Incorrect PIN. Attempt $attempts/3")
                }
            }
        }
    }

    fun isBiometricEnabled(): Boolean {
        return secureDataStore.isBiometricEnabled()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}


sealed class AppLockUiState {
    object Loading : AppLockUiState()
    object SetupRequired : AppLockUiState()
    data class Success(val apps: List<AppInfo>) : AppLockUiState()
    data class Error(val message: String) : AppLockUiState()
}

sealed class AuthRequest {
    object SetupRequired : AuthRequest()
    data class PinOnly(val app: AppInfo) : AuthRequest()
    data class FullAuth(val app: AppInfo) : AuthRequest()
}
