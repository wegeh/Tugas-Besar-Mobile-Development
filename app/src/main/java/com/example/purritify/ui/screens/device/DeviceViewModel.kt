package com.example.purritify.ui.screens.device

import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.Manifest
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.mediarouter.media.MediaRouter
import androidx.mediarouter.media.MediaRouter.RouteInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject


@HiltViewModel
class DeviceViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    data class AudioDevice(
        val id: String,
        val name: String,
        val type: DeviceType,
        val isConnected: Boolean = false
    )

    enum class DeviceType {
        PHONE,
        BLUETOOTH,
        SPEAKER,
        CAST
    }

    private val _devices = MutableStateFlow<List<AudioDevice>>(emptyList())
    val devices: StateFlow<List<AudioDevice>> = _devices.asStateFlow()

    private val _currentDevice = MutableStateFlow<AudioDevice?>(null)
    val currentDevice: StateFlow<AudioDevice?> = _currentDevice.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasBluetoothPermission = MutableStateFlow(false)
    val hasBluetoothPermission: StateFlow<Boolean> = _hasBluetoothPermission.asStateFlow()

    private lateinit var mediaRouter: MediaRouter

    init {
        checkBluetoothPermissions()
        initMediaRouter()
        scanForDevices()
    }

    private fun checkBluetoothPermissions() {
        val context = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasConnectPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            val hasScanPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
            _hasBluetoothPermission.value = hasConnectPermission && hasScanPermission
        } else {
            _hasBluetoothPermission.value = true
        }
    }

    private fun initMediaRouter() {
        val context = getApplication<Application>()
        mediaRouter = MediaRouter.getInstance(context)
        Log.d("DeviceViewModel", "MediaRouter initialized")
    }

    fun scanForDevices() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val devicesList = mutableListOf<AudioDevice>()
                val routes = mediaRouter.routes
                Log.d("DeviceViewModel", "routes: $routes")

                var selectedRoute: RouteInfo? = null

                routes.forEach { route ->
                    val isSelected = route.isSelected
                    Log.d("DeviceViewModel", "Route: ${route.name} (${route.id}), selected=$isSelected")
                    if (isSelected) selectedRoute = route

                    devicesList.add(
                        AudioDevice(
                            id = route.id,
                            name = route.name.toString(),
                            type = DeviceType.CAST, // treat all as CAST for simplicity
                            isConnected = isSelected
                        )
                    )
                }

                // Set currentDevice
                selectedRoute?.let {
                    Log.d("DeviceViewModel", "Selected route: ${it.name} (${it.id})")
                    _currentDevice.value = AudioDevice(
                        id = it.id,
                        name = it.name.toString(),
                        type = DeviceType.CAST,
                        isConnected = true
                    )
                } ?: run {
                    // fallback ke default route (This phone)
                    val defaultRoute = mediaRouter.defaultRoute
                    Log.d("DeviceViewModel", "No selected route. Fallback to: ${defaultRoute.name} (${defaultRoute.id})")
                    val fallback = AudioDevice(
                        id = defaultRoute.id,
                        name = "This phone",
                        type = DeviceType.PHONE,
                        isConnected = true
                    )
                    _currentDevice.value = fallback
                    devicesList.add(fallback)
                }

                // Jangan tampilkan currentDevice di daftar bawah
                _devices.value = devicesList.filter { it.id != _currentDevice.value?.id }

            } catch (e: Exception) {
                Log.e("DeviceViewModel", "Error while scanning devices", e)
            } finally {
                _isScanning.value = false
            }
        }
    }


    fun connectToDevice(deviceId: String) {
        Log.d("DeviceViewModel", "Clicked route: ${deviceId}")
        val route = mediaRouter.routes.find { it.id == deviceId }
        if (route != null && !route.isSelected) {
            Log.d("DeviceViewModel", "Switching to route: ${route.name}")
            mediaRouter.selectRoute(route)
            _currentDevice.value = AudioDevice(
                id = route.id,
                name = route.name.toString(),
                type = DeviceType.CAST,
                isConnected = true
            )
        } else if (deviceId == "this_phone") {
            Log.d("DeviceViewModel", "Switching to this phone speaker")
            mediaRouter.selectRoute(mediaRouter.defaultRoute)
            _currentDevice.value = _devices.value.find { it.id == "this_phone" }
        } else {
            Log.d("DeviceViewModel", "Already on selected device or route not found")
        }
    }

    fun openBluetoothSettings() {
        val context = getApplication<Application>()
        val intent = Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    fun resetToDefaultAudioOutput() {
        Log.d("DeviceViewModel", "Resetting to default route")
        mediaRouter.selectRoute(mediaRouter.defaultRoute)
        _currentDevice.value = _devices.value.find { it.id == "this_phone" }
    }
}