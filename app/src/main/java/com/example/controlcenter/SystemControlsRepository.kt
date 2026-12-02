package com.example.controlcenter

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class SystemControlSnapshot(
    val wifiConnected: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val torchOn: Boolean = false,
    val torchSupported: Boolean = false,
    val airplaneModeOn: Boolean = false,
    val batterySaverOn: Boolean = false,
    val dndActive: Boolean = false,
    val mediaVolumePercent: Int = 50,
    val brightnessPercent: Int = 60,
    val canWriteSettings: Boolean = false
)

class SystemControlsRepository(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private var torchEnabledLocal = false

    fun readSnapshot(): SystemControlSnapshot {
        val network = connectivityManager?.activeNetwork
        val caps = network?.let { connectivityManager.getNetworkCapabilities(it) }
        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val btEnabled = runCatching { bluetoothManager?.adapter?.isEnabled == true }.getOrDefault(false)
        val airplane = Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0
        ) != 0
        val batterySaver = powerManager?.isPowerSaveMode == true
        val dndActive = notificationManager?.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
        val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
        val volPercent = ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)

        val curBright = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(150)
        val brightPercent = ((curBright / 255f) * 100f).toInt().coerceIn(5, 100)

        return SystemControlSnapshot(
            wifiConnected = wifiConnected,
            bluetoothEnabled = btEnabled,
            torchOn = torchEnabledLocal,
            torchSupported = findFlashCameraId() != null,
            airplaneModeOn = airplane,
            batterySaverOn = batterySaver,
            dndActive = dndActive,
            mediaVolumePercent = volPercent,
            brightnessPercent = brightPercent,
            canWriteSettings = Settings.System.canWrite(context)
        )
    }

    fun toggleTorch(): Boolean {
        val id = findFlashCameraId() ?: return false
        return runCatching {
            val next = !torchEnabledLocal
            cameraManager?.setTorchMode(id, next)
            torchEnabledLocal = next
            true
        }.getOrDefault(false)
    }

    fun setMediaVolumePercent(percent: Int) {
        val mgr = audioManager ?: return
        val max = mgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        runCatching { mgr.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val value = ((percent.coerceIn(5, 100) / 100f) * 255f).toInt().coerceIn(10, 255)
        return runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            true
        }.getOrDefault(false)
    }

    fun openConnectivityPanel(): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        return launchSafe(intent)
    }

    fun openBluetoothSettings(): Boolean = launchSafe(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openAirplaneSettings(): Boolean = launchSafe(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun openBatterySaverSettings(): Boolean = launchSafe(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    fun openDisplaySettings(): Boolean = launchSafe(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    fun openHotspotSettings(): Boolean = launchSafe(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    fun openLocationSettings(): Boolean = launchSafe(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    fun openWriteSettingsAccess(): Boolean = launchSafe(
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        }
    )

    fun toggleDndOrOpenSettings(): Boolean {
        val nm = notificationManager ?: return false
        return if (nm.isNotificationPolicyAccessGranted) {
            val next = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(next)
            true
        } else {
            launchSafe(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            false
        }
    }

    private fun launchSafe(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            true
        } else {
            false
        }
    }

    private fun findFlashCameraId(): String? {
        val mgr = cameraManager ?: return null
        return runCatching {
            mgr.cameraIdList.firstOrNull { id ->
                mgr.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
}
