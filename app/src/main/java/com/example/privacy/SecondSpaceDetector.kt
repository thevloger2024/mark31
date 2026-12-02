package com.example.privacy

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.UserManager
import android.provider.Settings

data class SecondSpaceCapabilities(
    val apiLevel: Int,
    val privateSpaceSupported: Boolean,
    val privateSpaceActiveInLauncher: Boolean,
    val multiUserSupported: Boolean,
    val oemSpaceHint: String,
    val summaryMessage: String
)

class SecondSpaceDetector(private val context: Context) {

    fun inspect(isDefaultLauncher: Boolean): SecondSpaceCapabilities {
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val multiUser = userManager?.let { UserManager.supportsMultipleUsers() } ?: false
        val privateSpaceSupported = Build.VERSION.SDK_INT >= 35
        val profileCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { launcherApps?.profiles?.size ?: 1 }.getOrDefault(1)
        } else {
            1
        }
        val privateActive = privateSpaceSupported && isDefaultLauncher && profileCount > 1

        val manufacturer = Build.MANUFACTURER.orEmpty()
        val oemHint = when {
            manufacturer.contains("xiaomi", ignoreCase = true) ||
                manufacturer.contains("redmi", ignoreCase = true) ||
                manufacturer.contains("poco", ignoreCase = true) ->
                "Xiaomi / HyperOS Second Space is OEM-managed in System Settings > Additional settings."
            manufacturer.contains("samsung", ignoreCase = true) ->
                "Samsung Secure Folder is Knox-managed in System Settings > Security & privacy."
            manufacturer.contains("oneplus", ignoreCase = true) ||
                manufacturer.contains("oppo", ignoreCase = true) ||
                manufacturer.contains("realme", ignoreCase = true) ->
                "ColorOS / OxygenOS System Cloner is OEM-managed in System Settings > Privacy."
            else ->
                "On Android 15+, Private Space provides an OS-isolated profile. Older builds use Android Users or MARK 31's local Ghost Vault."
        }

        val summary = when {
            privateActive -> "Android Private Space profile detected and bound to MARK 31."
            privateSpaceSupported && !isDefaultLauncher ->
                "Android 15+ Private Space supported. Set MARK 31 as Default Launcher to display the Private Space container."
            privateSpaceSupported ->
                "Android 15+ ready. Set up Private Space in Android Security Settings to isolate separate app copies."
            multiUser ->
                "Device supports Android Multiple Users via system Settings. MARK 31 provides Ghost Vault locally and never simulates OS user isolation."
            else ->
                "Device policy restricts secondary OS users. Ghost Vault provides encrypted launcher-level hiding locally."
        }

        return SecondSpaceCapabilities(
            apiLevel = Build.VERSION.SDK_INT,
            privateSpaceSupported = privateSpaceSupported,
            privateSpaceActiveInLauncher = privateActive,
            multiUserSupported = multiUser,
            oemSpaceHint = oemHint,
            summaryMessage = summary
        )
    }

    fun openSystemSecurityOrUsers(): Boolean {
        val candidates = listOf(
            Intent("android.settings.PRIVATE_SPACE_SETTINGS"),
            Intent("android.settings.USER_SETTINGS"),
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return true
            }
        }
        return false
    }
}
