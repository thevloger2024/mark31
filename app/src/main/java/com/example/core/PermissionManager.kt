package com.example.core

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.island.Mark31NotificationListenerService

enum class PermissionAccessState {
    Granted,
    NotGranted,
    Restricted,
    Unavailable,
    NotApplicable,
    NeedsUserAction
}

enum class PermissionGroup {
    GROUP_A_INSTALL_TIME,
    GROUP_B_RUNTIME,
    GROUP_C_SPECIAL_OR_ROLE,
    GROUP_D_SYSTEM_ONLY
}

enum class PermissionKey {
    ROLE_HOME,
    NOTIFICATION_LISTENER,
    SYSTEM_ALERT_WINDOW,
    USAGE_ACCESS,
    BIOMETRIC_AUTH,
    POST_NOTIFICATIONS,
    READ_CONTACTS,
    RECORD_AUDIO,
    DND_POLICY,
    PRIVATE_SPACE_ACCESS,
    GROUP_D_SYSTEM_PRIVILEGES
}

data class PermissionEntry(
    val key: PermissionKey,
    val title: String,
    val featureReason: String,
    val group: PermissionGroup,
    val state: PermissionAccessState,
    val fallbackNote: String,
    val runtimePermission: String? = null,
    val canOpenSettings: Boolean = false
)

class PermissionManager(private val context: Context) {

    fun isDefaultLauncher(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName == context.packageName
        }
    }

    fun isNotificationListenerEnabled(): Boolean {
        val component = ComponentName(context, Mark31NotificationListenerService::class.java)
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.split(':').any { ComponentName.unflattenFromString(it) == component }
    }

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasRuntimePermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun checkBiometricState(): PermissionAccessState {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mgr = context.getSystemService(BiometricManager::class.java)
            when (mgr?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)) {
                BiometricManager.BIOMETRIC_SUCCESS -> PermissionAccessState.Granted
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> PermissionAccessState.NeedsUserAction
                else -> PermissionAccessState.Unavailable
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PermissionAccessState.Granted
        } else {
            PermissionAccessState.NotApplicable
        }
    }

    fun buildRoleHomeIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS)
        return if (homeSettings.resolveActivity(context.packageManager) != null) homeSettings else null
    }

    fun openSafeSettingsIntent(key: PermissionKey): Boolean {
        val intent = when (key) {
            PermissionKey.ROLE_HOME -> Intent(Settings.ACTION_HOME_SETTINGS)
            PermissionKey.NOTIFICATION_LISTENER -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            PermissionKey.SYSTEM_ALERT_WINDOW -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            PermissionKey.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            PermissionKey.DND_POLICY -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            PermissionKey.POST_NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            PermissionKey.BIOMETRIC_AUTH -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_BIOMETRIC_ENROLL)
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            true
        } else {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (fallback.resolveActivity(context.packageManager) != null) {
                context.startActivity(fallback)
                true
            } else {
                false
            }
        }
    }

    fun snapshotAll(): List<PermissionEntry> {
        val isHome = isDefaultLauncher()
        val notifListener = isNotificationListenerEnabled()
        val overlay = canDrawOverlays()
        val usage = hasUsageAccess()
        val biometric = checkBiometricState()
        val postNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (hasRuntimePermission(Manifest.permission.POST_NOTIFICATIONS)) {
                PermissionAccessState.Granted
            } else {
                PermissionAccessState.NotGranted
            }
        } else {
            PermissionAccessState.NotApplicable
        }
        val contacts = if (hasRuntimePermission(Manifest.permission.READ_CONTACTS)) {
            PermissionAccessState.Granted
        } else {
            PermissionAccessState.NotGranted
        }
        val mic = if (hasRuntimePermission(Manifest.permission.RECORD_AUDIO)) {
            PermissionAccessState.Granted
        } else {
            PermissionAccessState.NotGranted
        }
        val dndMgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dndState = if (dndMgr?.isNotificationPolicyAccessGranted == true) {
            PermissionAccessState.Granted
        } else {
            PermissionAccessState.NotGranted
        }
        val privateSpaceState = when {
            Build.VERSION.SDK_INT < 35 -> PermissionAccessState.NotApplicable
            !isHome -> PermissionAccessState.NeedsUserAction
            else -> PermissionAccessState.Granted
        }

        return listOf(
            PermissionEntry(
                key = PermissionKey.ROLE_HOME,
                title = "Default Home Launcher (ROLE_HOME)",
                featureReason = "Makes MARK 31 your active Android Home screen and enables Home button return.",
                group = PermissionGroup.GROUP_C_SPECIAL_OR_ROLE,
                state = if (isHome) PermissionAccessState.Granted else PermissionAccessState.NotGranted,
                fallbackNote = "Works inside the app window until set as default launcher.",
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.NOTIFICATION_LISTENER,
                title = "Notification Access (Unified Island)",
                featureReason = "Drives live media controls and grouped notification banners in the Unified Island.",
                group = PermissionGroup.GROUP_C_SPECIAL_OR_ROLE,
                state = if (notifListener) PermissionAccessState.Granted else PermissionAccessState.NotGranted,
                fallbackNote = "In-app timer, battery, and Avi AI still run in the Island without notification access.",
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.SYSTEM_ALERT_WINDOW,
                title = "Display Over Other Apps (Island Mode B)",
                featureReason = "Enables the optional floating Unified Island outside MARK 31.",
                group = PermissionGroup.GROUP_C_SPECIAL_OR_ROLE,
                state = if (overlay) PermissionAccessState.Granted else PermissionAccessState.NotGranted,
                fallbackNote = "Mode A renders the Unified Island inside MARK 31 Home with zero overlay permission.",
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.USAGE_ACCESS,
                title = "Usage Access (Recent Suggestions)",
                featureReason = "Ranks recently used apps in Spotlight and App Library suggestions.",
                group = PermissionGroup.GROUP_C_SPECIAL_OR_ROLE,
                state = if (usage) PermissionAccessState.Granted else PermissionAccessState.NotGranted,
                fallbackNote = "Spotlight searches all installed apps alphabetically without Usage Access.",
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.PRIVATE_SPACE_ACCESS,
                title = "Private Space Container (Android 15+)",
                featureReason = "Displays locked/unlocked Android 15+ private profile apps when holding ROLE_HOME.",
                group = PermissionGroup.GROUP_A_INSTALL_TIME,
                state = privateSpaceState,
                fallbackNote = "On Android 14 and below, MARK 31 uses its local encrypted Ghost Vault.",
                canOpenSettings = !isHome
            ),
            PermissionEntry(
                key = PermissionKey.BIOMETRIC_AUTH,
                title = "Biometric & Device Credential",
                featureReason = "Unlocks Ghost Vault quickly alongside your salted PIN/passphrase.",
                group = PermissionGroup.GROUP_A_INSTALL_TIME,
                state = biometric,
                fallbackNote = "Salted PBKDF2 PIN/Alphanumeric authentication always remains available.",
                canOpenSettings = biometric == PermissionAccessState.NeedsUserAction
            ),
            PermissionEntry(
                key = PermissionKey.POST_NOTIFICATIONS,
                title = "Post Notifications (API 33+)",
                featureReason = "Posts optional MARK 31 timer alerts if enabled.",
                group = PermissionGroup.GROUP_B_RUNTIME,
                state = postNotif,
                fallbackNote = "In-app Unified Island still displays active timers without notification posting.",
                runtimePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.POST_NOTIFICATIONS
                } else null,
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.READ_CONTACTS,
                title = "Contacts (Optional Spotlight Search)",
                featureReason = "Lets you search device contacts directly from Spotlight.",
                group = PermissionGroup.GROUP_B_RUNTIME,
                state = contacts,
                fallbackNote = "Spotlight works for apps and Avi AI without Contacts access.",
                runtimePermission = Manifest.permission.READ_CONTACTS,
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.RECORD_AUDIO,
                title = "Microphone (Optional Avi Voice)",
                featureReason = "Enables spoken prompts to Avi AI via Android SpeechRecognizer.",
                group = PermissionGroup.GROUP_B_RUNTIME,
                state = mic,
                fallbackNote = "Type prompts to Avi AI anytime with zero microphone access.",
                runtimePermission = Manifest.permission.RECORD_AUDIO,
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.DND_POLICY,
                title = "Do Not Disturb Policy Access",
                featureReason = "Reads Focus / DND state for Control Center and banner suppression.",
                group = PermissionGroup.GROUP_C_SPECIAL_OR_ROLE,
                state = dndState,
                fallbackNote = "Control Center opens Android Sound/DND settings directly if not granted.",
                canOpenSettings = true
            ),
            PermissionEntry(
                key = PermissionKey.GROUP_D_SYSTEM_PRIVILEGES,
                title = "System / Privileged APIs (Not Available)",
                featureReason = "STATUS_BAR, FORCE_STOP_PACKAGES, WRITE_SECURE_SETTINGS, MANAGE_USERS, BIND_APPWIDGET shortcut.",
                group = PermissionGroup.GROUP_D_SYSTEM_ONLY,
                state = PermissionAccessState.Unavailable,
                fallbackNote = "Restricted to OEM/system-signed apps. MARK 31 never fakes or requests these privileges.",
                canOpenSettings = false
            )
        )
    }
}
