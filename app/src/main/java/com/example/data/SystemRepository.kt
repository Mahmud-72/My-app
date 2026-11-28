package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.InstalledAppInfo
import com.example.model.SystemTelemetry
import com.example.system.SystemLockController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

class SystemRepository(private val context: Context) {

    fun getWorkspaceFallbackRoot(): File {
        val dir = File(context.filesDir, "DeskDroidWorkspace")
        if (!dir.exists()) {
            dir.mkdirs()
            File(dir, "Documents").mkdirs()
            File(dir, "Notes").mkdirs()
            File(dir, "Downloads").mkdirs()
            val readme = File(dir, "Documents/Welcome_DeskDroid.txt")
            if (!readme.exists()) {
                readme.writeText(
                    "DeskDroid OS Workspace\n" +
                        "----------------------\n" +
                        "Grant 'All Files Storage Access' in Permissions Hub to browse your full phone memory (/storage/emulated/0).\n"
                )
            }
        }
        return dir
    }

    fun getPrimaryStorageRoot(): File {
        val ext = Environment.getExternalStorageDirectory()
        return if (ext != null && ext.exists() && ext.canRead()) {
            ext
        } else {
            getWorkspaceFallbackRoot()
        }
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = HashSet<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val isSys = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            InstalledAppInfo(
                packageName = pkg,
                label = label,
                isSystemApp = isSys,
                icon = icon
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun launchInstalledApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppDetails(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    suspend fun listDirectory(path: String): List<FileItemNode> = withContext(Dispatchers.IO) {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val children = dir.listFiles() ?: return@withContext emptyList()
        children.map { file ->
            val ext = if (file.isDirectory) "" else file.extension.lowercase()
            FileItemNode(
                name = file.name,
                path = file.absolutePath,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isDirectory) 0L else file.length(),
                lastModified = file.lastModified(),
                extension = ext,
                category = classifyExtension(file.isDirectory, ext),
                childCount = if (file.isDirectory) (file.list()?.size ?: 0) else 0
            )
        }.sortedWith(
            compareByDescending<FileItemNode> { it.isDirectory }
                .thenBy { it.name.lowercase() }
        )
    }

    suspend fun createFolder(parentPath: String, name: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return@withContext false
        val target = File(parentPath, cleanName)
        !target.exists() && target.mkdirs()
    }

    suspend fun renameFileOrFolder(path: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return@withContext false
        val source = File(path)
        val dest = File(source.parentFile ?: return@withContext false, cleanName)
        source.exists() && !dest.exists() && source.renameTo(dest)
    }

    suspend fun deleteFileOrFolder(path: String): Boolean = withContext(Dispatchers.IO) {
        val target = File(path)
        if (!target.exists()) return@withContext false
        if (target.isDirectory) target.deleteRecursively() else target.delete()
    }

    suspend fun copyFile(sourcePath: String, destDirPath: String): Boolean = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        val destDir = File(destDirPath)
        if (!src.exists() || !destDir.isDirectory) return@withContext false
        val dest = File(destDir, src.name)
        val finalDest = if (dest.exists()) {
            File(destDir, "copy_${System.currentTimeMillis()}_${src.name}")
        } else {
            dest
        }
        runCatching {
            if (src.isDirectory) {
                src.copyRecursively(finalDest, overwrite = false)
            } else {
                src.copyTo(finalDest, overwrite = false)
                true
            }
        }.getOrDefault(false)
    }

    suspend fun readTextFile(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (!file.exists() || file.isDirectory) error("Invalid file")
            if (file.length() > 512 * 1024) {
                file.bufferedReader().use { reader ->
                    val buf = CharArray(64 * 1024)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) + "\n\n... [Truncated large file]" else ""
                }
            } else {
                file.readText()
            }
        }
    }

    suspend fun writeTextFile(path: String, content: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            file.parentFile?.mkdirs()
            file.writeText(content)
            file.absolutePath
        }
    }

    suspend fun collectTelemetry(): SystemTelemetry = withContext(Dispatchers.IO) {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val statPath = runCatching { Environment.getExternalStorageDirectory().path }
            .getOrDefault(context.filesDir.path)
        val statFs = runCatching { StatFs(statPath) }.getOrNull()
        val totalBytes = statFs?.totalBytes ?: 0L
        val availBytes = statFs?.availableBytes ?: 0L
        val totalGb = totalBytes / (1024f * 1024f * 1024f)
        val usedGb = (totalBytes - availBytes).coerceAtLeast(0L) / (1024f * 1024f * 1024f)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEth = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val netLabel = when {
            isWifi -> "Wi-Fi Connected"
            isEth -> "Ethernet"
            isCell -> "Mobile Data"
            else -> "Offline"
        }

        val ip = resolveLocalIpAddress()

        SystemTelemetry(
            batteryPercent = pct,
            isCharging = isCharging,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            networkLabel = netLabel,
            isWifiConnected = isWifi,
            ipAddress = ip,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            isDefaultLauncher = SystemLockController.isDefaultHomeLauncher(context),
            isInLockTaskMode = SystemLockController.isInLockTaskMode(context),
            isDeviceOwner = SystemLockController.isDeviceOwner(context)
        )
    }

    private fun resolveLocalIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "0.0.0.0"
                    }
                }
            }
            "127.0.0.1"
        }.getOrDefault("0.0.0.0")
    }

    private fun classifyExtension(isDir: Boolean, ext: String): FileMimeCategory {
        if (isDir) return FileMimeCategory.FOLDER
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic" -> FileMimeCategory.IMAGE
            "mp4", "mkv", "avi", "mov", "webm", "3gp" -> FileMimeCategory.VIDEO
            "mp3", "wav", "ogg", "m4a", "flac", "aac" -> FileMimeCategory.AUDIO
            "txt", "md", "json", "xml", "kt", "java", "py", "html", "css", "js", "log", "csv", "ini" ->
                FileMimeCategory.TEXT
            "apk" -> FileMimeCategory.APK
            "zip", "rar", "7z", "tar", "gz" -> FileMimeCategory.ARCHIVE
            else -> FileMimeCategory.OTHER
        }
    }
}
