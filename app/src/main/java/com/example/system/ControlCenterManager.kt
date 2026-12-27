package com.example.system

import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.model.BatteryTelemetry
import com.example.data.model.ControlCenterState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ControlCenterManager(private val context: Context) {

    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    private var rearFlashCameraId: String? = null
    private var torchCallbackRegistered = false
    private var batteryReceiverRegistered = false

    private val _state = MutableStateFlow(ControlCenterState())
    val state: StateFlow<ControlCenterState> = _state.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == rearFlashCameraId) {
                _state.update { it.copy(torchEnabled = enabled) }
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent != null) {
                _state.update { it.copy(battery = parseBattery(intent)) }
            }
        }
    }

    init {
        rearFlashCameraId = findRearFlashCameraId()
        _state.update { it.copy(torchAvailable = rearFlashCameraId != null) }
        registerCallbacks()
        refresh()
    }

    fun registerCallbacks() {
        if (!torchCallbackRegistered && rearFlashCameraId != null) {
            runCatching {
                cameraManager?.registerTorchCallback(torchCallback, null)
                torchCallbackRegistered = true
            }
        }
        if (!batteryReceiverRegistered) {
            runCatching {
                val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    context.registerReceiver(batteryReceiver, filter)
                }
                batteryReceiverRegistered = true
                sticky?.let { _state.update { s -> s.copy(battery = parseBattery(it)) } }
            }
        }
    }

    fun unregisterCallbacks() {
        if (torchCallbackRegistered) {
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            torchCallbackRegistered = false
        }
        if (batteryReceiverRegistered) {
            runCatching { context.unregisterReceiver(batteryReceiver) }
            batteryReceiverRegistered = false
        }
    }

    fun refresh() {
        val wifi = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
        val bt = runCatching { bluetoothManager?.adapter?.isEnabled == true }.getOrDefault(false)
        val airplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
        val cellular = runCatching {
            val network = connectivityManager?.activeNetwork ?: return@runCatching false
            val caps = connectivityManager.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        }.getOrDefault(false)
        val rotationLocked = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        }.getOrDefault(false)
        val brightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 150) / 255f
        }.getOrDefault(0.6f).coerceIn(0.05f, 1f)
        val volume = runCatching {
            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
            val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
            cur.toFloat() / max.toFloat()
        }.getOrDefault(0.5f).coerceIn(0f, 1f)
        val canWrite = Settings.System.canWrite(context)
        val mediaPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        _state.update {
            it.copy(
                wifiEnabled = wifi,
                bluetoothEnabled = bt,
                airplaneModeOn = airplane,
                cellularConnected = cellular,
                torchAvailable = rearFlashCameraId != null,
                rotationLocked = rotationLocked,
                brightness = brightness,
                volume = volume,
                canWriteSettings = canWrite,
                battery = batteryIntent?.let(::parseBattery) ?: it.battery,
                isMediaPlaying = mediaPlaying,
            )
        }
    }

    fun toggleFlashlight(): Boolean {
        val id = rearFlashCameraId ?: run {
            _state.update { it.copy(feedbackMessage = "No rear camera flash detected.") }
            return false
        }
        val next = !_state.value.torchEnabled
        return try {
            cameraManager?.setTorchMode(id, next)
            _state.update { it.copy(torchEnabled = next, feedbackMessage = null) }
            true
        } catch (e: Exception) {
            _state.update { it.copy(feedbackMessage = e.localizedMessage ?: "Torch unavailable") }
            false
        }
    }

    fun setBrightness(fraction: Float, onWindowBrightnessFallback: ((Float) -> Unit)? = null) {
        val clamped = fraction.coerceIn(0.05f, 1f)
        _state.update { it.copy(brightness = clamped) }
        onWindowBrightnessFallback?.invoke(clamped)
        if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (clamped * 255).toInt().coerceIn(5, 255),
                )
            }
        }
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _state.update { it.copy(volume = clamped) }
        runCatching {
            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: return@runCatching
            val target = (clamped * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun toggleRotationLock(): Boolean {
        if (!Settings.System.canWrite(context)) {
            openWriteSettingsPermission()
            return false
        }
        val nextLocked = !_state.value.rotationLocked
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (nextLocked) 0 else 1,
            )
            _state.update { it.copy(rotationLocked = nextLocked) }
            true
        }.getOrDefault(false)
    }

    fun openWifiPanel() {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_WIFI
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        launchSettingsIntent(Intent(action), fallback = Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    fun openInternetPanel() {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_DATA_ROAMING_SETTINGS
        }
        launchSettingsIntent(Intent(action), fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }

    fun openBluetoothSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openAirplaneSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    }

    fun openDndSettings() {
        launchSettingsIntent(
            Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS),
            fallback = Intent(Settings.ACTION_SOUND_SETTINGS),
        )
    }

    fun openSystemSettings() {
        launchSettingsIntent(Intent(Settings.ACTION_SETTINGS))
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        }
        launchSettingsIntent(intent, fallback = Intent(Settings.ACTION_SETTINGS))
    }

    fun openCamera() {
        launchSettingsIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    }

    fun openCalculator() {
        val calcIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALCULATOR)
        }
        launchSettingsIntent(calcIntent)
    }

    fun sendMediaKey(keyCode: Int) {
        runCatching {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audioManager?.dispatchMediaKeyEvent(down)
            audioManager?.dispatchMediaKeyEvent(up)
            refresh()
        }
    }

    fun clearFeedback() {
        _state.update { it.copy(feedbackMessage = null) }
    }

    private fun launchSettingsIntent(intent: Intent, fallback: Intent? = null) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            if (fallback != null) {
                runCatching {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                }
            }
        }
    }

    private fun findRearFlashCameraId(): String? {
        return runCatching {
            val manager = cameraManager ?: return null
            manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    private fun parseBattery(intent: Intent): BatteryTelemetry {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280)
        val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }
        return BatteryTelemetry(
            percent = pct,
            isCharging = charging,
            temperatureCelsius = tempTenths / 10f,
            healthLabel = health,
        )
    }
}
