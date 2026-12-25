package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IshoraApplication
import com.example.model.ControlMode
import com.example.model.PermissionStatus
import com.example.model.TrackingTelemetry
import com.example.model.UserSettings
import com.example.service.IshoraTrackingService
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as IshoraApplication).settingsRepository

    val settings: StateFlow<UserSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings(),
    )

    val telemetry: StateFlow<TrackingTelemetry> = IshoraTrackingService.telemetry

    private val _permissions = MutableStateFlow(PermissionHelper.checkStatus(application))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    fun refreshPermissions(context: Context = getApplication()) {
        _permissions.value = PermissionHelper.checkStatus(context)
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repo.updateSettings(transform)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            repo.resetDefaults()
        }
    }

    fun startTracking(context: Context, mode: ControlMode): Boolean {
        refreshPermissions(context)
        val status = _permissions.value
        if (!status.allCoreGranted) {
            return false
        }
        IshoraTrackingService.start(context, mode)
        return true
    }

    fun stopTracking(context: Context) {
        IshoraTrackingService.stop(context)
    }

    fun calibrateCenter(context: Context) {
        IshoraTrackingService.calibrate(context)
    }
}
