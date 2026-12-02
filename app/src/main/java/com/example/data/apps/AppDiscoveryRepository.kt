package com.example.data.apps

import android.app.ActivityOptions
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.ContactsContract
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import androidx.core.net.toUri

enum class AppCategory(val title: String) {
    COMMUNICATION("Social & Comms"),
    PRODUCTIVITY("Productivity"),
    MEDIA("Media & Photo"),
    GAMES("Games"),
    UTILITIES("Tools & System"),
    OTHER("Other")
}

data class InstalledApp(
    val appKey: String, // packageName#userSerial
    val packageName: String,
    val componentName: String,
    val userSerial: Long,
    val originalLabel: String,
    val category: AppCategory,
    val isPrivateProfile: Boolean = false,
    val isSuspended: Boolean = false,
    val lastUsedMs: Long = 0L
)

data class ContactSearchResult(
    val id: String,
    val displayName: String,
    val phoneNumber: String?
)

data class AppShortcutItem(
    val id: String,
    val shortLabel: String,
    val longLabel: String?,
    val packageName: String,
    val userSerial: Long
)

sealed interface PackageSyncEvent {
    data object FullRefresh : PackageSyncEvent
    data class PackageRemoved(val packageName: String, val userSerial: Long) : PackageSyncEvent
}

class AppDiscoveryRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager

    // Bounded LRU cache for app icons to prevent per-frame bitmap decoding
    private val iconCache = object : LruCache<String, ImageBitmap>(180) {}

    fun observePackageEvents(): Flow<PackageSyncEvent> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
                if (packageName != null) {
                    evictPrefix(packageName)
                    val serial = user?.let { userManager.getSerialNumberForUser(it) } ?: 0L
                    trySend(PackageSyncEvent.PackageRemoved(packageName, serial))
                } else {
                    trySend(PackageSyncEvent.FullRefresh)
                }
            }

            override fun onPackageAdded(packageName: String?, user: UserHandle?) {
                trySend(PackageSyncEvent.FullRefresh)
            }

            override fun onPackageChanged(packageName: String?, user: UserHandle?) {
                packageName?.let { evictPrefix(it) }
                trySend(PackageSyncEvent.FullRefresh)
            }

            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                trySend(PackageSyncEvent.FullRefresh)
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                trySend(PackageSyncEvent.FullRefresh)
            }
        }
        launcherApps.registerCallback(callback)
        trySend(PackageSyncEvent.FullRefresh)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    private fun evictPrefix(packageName: String) {
        iconCache.snapshot().keys
            .filter { it.startsWith("$packageName#") }
            .forEach { iconCache.remove(it) }
    }

    suspend fun loadInstalledApps(includeUsageStats: Boolean): List<InstalledApp> = withContext(Dispatchers.IO) {
        val usageMap = if (includeUsageStats) loadRecentUsageMap() else emptyMap()
        val profiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { launcherApps.profiles }.getOrDefault(listOf(Process.myUserHandle()))
        } else {
            listOf(Process.myUserHandle())
        }
        val results = mutableListOf<InstalledApp>()

        for (profile in profiles) {
            val serial = userManager.getSerialNumberForUser(profile)
            val isPrivate = isPrivateSpaceProfile(profile)
            val activities: List<LauncherActivityInfo> = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                if (pkg == context.packageName) continue
                val appKey = "$pkg#$serial"
                val suspended = (info.applicationInfo.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
                results += InstalledApp(
                    appKey = appKey,
                    packageName = pkg,
                    componentName = info.componentName.flattenToString(),
                    userSerial = serial,
                    originalLabel = info.label?.toString().orEmpty().ifBlank { pkg },
                    category = categorize(info.applicationInfo),
                    isPrivateProfile = isPrivate,
                    isSuspended = suspended,
                    lastUsedMs = usageMap[pkg] ?: 0L
                )
            }
        }
        results.sortedBy { it.originalLabel.lowercase() }
    }

    suspend fun loadAppIcon(app: InstalledApp): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(app.appKey)?.let { return@withContext it }
        val profile = userManager.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()
        val component = ComponentName.unflattenFromString(app.componentName) ?: return@withContext null
        val activities = runCatching {
            launcherApps.getActivityList(app.packageName, profile)
        }.getOrDefault(emptyList())
        val match = activities.firstOrNull { it.componentName == component } ?: activities.firstOrNull()
        val drawable = runCatching {
            match?.getBadgedIcon(0) ?: context.packageManager.getApplicationIcon(app.packageName)
        }.getOrNull() ?: return@withContext null

        val bmp = drawableToBitmap(drawable, sizePx = 144).asImageBitmap()
        iconCache.put(app.appKey, bmp)
        bmp
    }

    fun getCachedIcon(appKey: String): ImageBitmap? = iconCache.get(appKey)

    fun launchApp(app: InstalledApp): Result<Unit> {
        return runCatching {
            val profile = userManager.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()
            val component = ComponentName.unflattenFromString(app.componentName)
                ?: throw IllegalArgumentException("Invalid component ${app.componentName}")
            val opts = ActivityOptions.makeBasic()
            launcherApps.startMainActivity(component, profile, null, opts.toBundle())
        }
    }

    suspend fun loadAppShortcuts(app: InstalledApp): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) {
            return@withContext emptyList()
        }
        val profile = userManager.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(app.packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        runCatching {
            launcherApps.getShortcuts(query, profile).orEmpty()
                .filter { it.isEnabled }
                .take(5)
                .map { info ->
                    AppShortcutItem(
                        id = info.id,
                        shortLabel = info.shortLabel?.toString().orEmpty().ifBlank { info.id },
                        longLabel = info.longLabel?.toString(),
                        packageName = app.packageName,
                        userSerial = app.userSerial
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: AppShortcutItem): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            return Result.failure(UnsupportedOperationException("App shortcuts require Android 7.1+"))
        }
        return runCatching {
            val profile = userManager.getUserForSerialNumber(shortcut.userSerial) ?: Process.myUserHandle()
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, profile)
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = "package:$packageName".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = "package:$packageName".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        }
    }

    suspend fun searchContacts(query: String): List<ContactSearchResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val results = mutableListOf<ContactSearchResult>()
        runCatching {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("%${query.trim()}%")
            context.contentResolver.query(uri, projection, selection, args, "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC")?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < 8) {
                    results += ContactSearchResult(
                        id = cursor.getString(idIdx),
                        displayName = cursor.getString(nameIdx).orEmpty(),
                        phoneNumber = cursor.getString(numIdx)
                    )
                }
            }
        }
        results
    }

    private fun isPrivateSpaceProfile(profile: UserHandle): Boolean {
        if (Build.VERSION.SDK_INT < 35) return false
        return runCatching {
            val info = launcherApps.getLauncherUserInfo(profile)
            val method = info?.javaClass?.getMethod("getUserType")
            val userType = method?.invoke(info) as? String
            userType == "android.os.usertype.profile.PRIVATE"
        }.getOrDefault(false)
    }

    private fun loadRecentUsageMap(): Map<String, Long> {
        return runCatching {
            val mgr = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
            val end = System.currentTimeMillis()
            val start = end - 7L * 24L * 60L * 60L * 1000L
            val stats = mgr.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) ?: return emptyMap()
            val merged = HashMap<String, Long>(stats.size)
            for (stat in stats) {
                val prev = merged[stat.packageName] ?: 0L
                if (stat.lastTimeUsed > prev) {
                    merged[stat.packageName] = stat.lastTimeUsed
                }
            }
            merged
        }.getOrDefault(emptyMap())
    }

    private fun categorize(info: ApplicationInfo): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.COMMUNICATION
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.UTILITIES
            }
        }
        val pkg = info.packageName.lowercase()
        return when {
            listOf("msg", "chat", "mail", "dial", "phone", "whats", "tele", "disc", "gram").any { it in pkg } -> AppCategory.COMMUNICATION
            listOf("cam", "photo", "music", "spot", "tube", "play", "gallery", "vlc").any { it in pkg } -> AppCategory.MEDIA
            listOf("game", "craft", "pubg", "freefire", "chess", "unity").any { it in pkg } -> AppCategory.GAMES
            listOf("note", "doc", "cal", "task", "drive", "office", "keep").any { it in pkg } -> AppCategory.PRODUCTIVITY
            listOf("set", "clock", "calc", "file", "browser", "chrome", "map", "tool").any { it in pkg } -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val targetSize = sizePx.coerceAtLeast(1)
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return Bitmap.createScaledBitmap(drawable.bitmap, targetSize, targetSize, true)
        }
        val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, targetSize, targetSize)
        drawable.draw(canvas)
        return bitmap
    }
}
