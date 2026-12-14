package com.example.device

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

private const val TAG = "DeviceControlManager"

data class DeviceTelemetry(
    val deviceName: String = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val hardwareArch: String = Build.HARDWARE,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val networkTransport: String = "Offline",
    val isBluetoothEnabled: Boolean? = null,
    val mediaVolumePercent: Int = 0,
    val ringVolumePercent: Int = 0,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val hasTorch: Boolean = false,
    val isTorchOn: Boolean = false
)

class DeviceControlManager(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val activityManager =
        appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    private val _torchState = MutableStateFlow(false)
    val torchState: StateFlow<Boolean> = _torchState.asStateFlow()

    private var torchCameraId: String? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _torchState.value = enabled
            }
        }
    }

    init {
        torchCameraId = findTorchCameraId()
        if (torchCameraId != null) {
            try {
                cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            } catch (e: Exception) {
                Log.w(TAG, "Unable to register torch callback", e)
            }
        }
    }

    private fun findTorchCameraId(): String? {
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = characteristics.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Camera torch lookup failed", e)
            null
        }
    }

    fun readTelemetry(): DeviceTelemetry {
        // Battery
        val batteryIntent = appContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f

        // RAM
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        // Storage
        val stat = StatFs(Environment.getDataDirectory().path)
        val bytesPerBlock = stat.blockSizeLong
        val totalGb = (stat.blockCountLong * bytesPerBlock) / (1024f * 1024f * 1024f)
        val freeGb = (stat.availableBlocksLong * bytesPerBlock) / (1024f * 1024f * 1024f)

        // Network
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        // Bluetooth
        val btEnabled = try {
            val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            btManager?.adapter?.isEnabled
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }

        // Audio
        val mediaMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val mediaCur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val ringMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val ringCur = audioManager.getStreamVolume(AudioManager.STREAM_RING)

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            storageFreeGb = freeGb,
            storageTotalGb = totalGb,
            networkTransport = transport,
            isBluetoothEnabled = btEnabled,
            mediaVolumePercent = ((mediaCur * 100f) / mediaMax).roundToInt(),
            ringVolumePercent = ((ringCur * 100f) / ringMax).roundToInt(),
            ringerMode = audioManager.ringerMode,
            hasTorch = torchCameraId != null,
            isTorchOn = _torchState.value
        )
    }

    fun setTorch(enable: Boolean): Result<Boolean> {
        val id = torchCameraId
            ?: return Result.failure(IllegalStateException("No camera flash unit found on this device."))
        return try {
            cameraManager.setTorchMode(id, enable)
            _torchState.value = enable
            Result.success(enable)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle flashlight", e)
            Result.failure(e)
        }
    }

    fun setMediaVolumePercent(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((clamped / 100f) * max).roundToInt().coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        return ((target * 100f) / max).roundToInt()
    }

    fun setRingVolumePercent(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val target = ((clamped / 100f) * max).roundToInt().coerceIn(0, max)
        return try {
            audioManager.setStreamVolume(AudioManager.STREAM_RING, target, 0)
            ((target * 100f) / max).roundToInt()
        } catch (e: SecurityException) {
            Log.w(TAG, "Ring volume adjustment blocked by DND policy", e)
            ((audioManager.getStreamVolume(AudioManager.STREAM_RING) * 100f) / max).roundToInt()
        }
    }

    fun setRingerMode(mode: Int): Result<Int> {
        return try {
            audioManager.ringerMode = mode
            Result.success(audioManager.ringerMode)
        } catch (e: SecurityException) {
            Log.w(TAG, "DND permission required to alter ringer mode", e)
            Result.failure(e)
        }
    }

    fun openWifiPanel(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        return launchSafe(context, intent, Settings.ACTION_WIFI_SETTINGS)
    }

    fun openInternetPanel(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        }
        return launchSafe(context, intent, Settings.ACTION_SETTINGS)
    }

    fun openVolumePanel(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_VOLUME)
        } else {
            Intent(Settings.ACTION_SOUND_SETTINGS)
        }
        return launchSafe(context, intent, Settings.ACTION_SOUND_SETTINGS)
    }

    fun openBluetoothSettings(context: Context): Boolean =
        launchSafe(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Settings.ACTION_SETTINGS)

    fun openDisplaySettings(context: Context): Boolean =
        launchSafe(context, Intent(Settings.ACTION_DISPLAY_SETTINGS), Settings.ACTION_SETTINGS)

    fun openBatterySettings(context: Context): Boolean =
        launchSafe(context, Intent(Intent.ACTION_POWER_USAGE_SUMMARY), Settings.ACTION_SETTINGS)

    fun openDeveloperOptions(context: Context): Boolean =
        launchSafe(
            context,
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
            Settings.ACTION_DEVICE_INFO_SETTINGS
        )

    private fun launchSafe(context: Context, primary: Intent, fallbackAction: String): Boolean {
        return try {
            primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(primary)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch settings intent", e)
                false
            }
        }
    }

    fun release() {
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
        }
    }
}
