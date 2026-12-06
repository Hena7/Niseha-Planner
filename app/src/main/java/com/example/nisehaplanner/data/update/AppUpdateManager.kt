package com.example.nisehaplanner.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class AppUpdateInfo(
    @SerializedName("versionCode") val versionCode: Int = 0,
    @SerializedName("versionName") val versionName: String = "",
    @SerializedName("apkUrl") val apkUrl: String = "",
    @SerializedName("releaseNotesAm") val releaseNotesAm: String = "",
    @SerializedName("releaseNotesTi") val releaseNotesTi: String = ""
) {
    fun releaseNotesFor(language: AppLanguage): String {
        return when (language) {
            AppLanguage.TIGRINYA -> releaseNotesTi.ifBlank { releaseNotesAm }
            AppLanguage.AMHARIC -> releaseNotesAm
        }
    }
}

object AppUpdateManager {

    const val UPDATE_MANIFEST_URL =
        "https://raw.githubusercontent.com/Hena7/Niseha-Planner/master/version.json"
    const val EXTRA_TRIGGER_UPDATE_CHECK =
        "com.example.nisehaplanner.EXTRA_TRIGGER_UPDATE_CHECK"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val JSON_READ_TIMEOUT_MS = 12_000
    private const val APK_READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5
    private const val UPDATES_DIR = "updates"

    private val gson = Gson()

    fun isValidHttpsUpdateUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val host = runCatching { URI(trimmed).host?.lowercase() }.getOrNull() ?: return false
        return host == "github.com" ||
            host == "raw.githubusercontent.com" ||
            host.endsWith(".github.com") ||
            host.endsWith(".githubusercontent.com")
    }

    fun parseUpdateInfo(json: String): AppUpdateInfo? {
        val parsed = runCatching { gson.fromJson(json, AppUpdateInfo::class.java) }.getOrNull()
            ?: return null
        if (parsed.versionCode <= 0 || parsed.versionName.isBlank()) return null
        if (!isValidHttpsUpdateUrl(parsed.apkUrl)) return null
        return parsed.copy(
            versionName = parsed.versionName.trim(),
            apkUrl = parsed.apkUrl.trim(),
            releaseNotesAm = parsed.releaseNotesAm.trim(),
            releaseNotesTi = parsed.releaseNotesTi.trim()
        )
    }

    fun isUpdateAvailable(remote: AppUpdateInfo?, currentVersionCode: Long): Boolean {
        return remote != null &&
            remote.versionCode.toLong() > currentVersionCode &&
            isValidHttpsUpdateUrl(remote.apkUrl)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun getInstalledVersion(context: Context): Pair<Long, String> {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return PackageInfoCompat.getLongVersionCode(packageInfo) to (packageInfo.versionName ?: "1.0")
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun createUnknownAppSourcesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    suspend fun fetchLatestUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val connection = openHttpsFollowingRedirects(
            startUrl = UPDATE_MANIFEST_URL,
            readTimeoutMs = JSON_READ_TIMEOUT_MS
        )
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseUpdateInfo(body) ?: throw IllegalStateException("Invalid update manifest")
        } finally {
            connection.disconnect()
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        require(isValidHttpsUpdateUrl(info.apkUrl)) { "Untrusted update URL" }

        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        // Clean previous cached updates so storage stays tidy
        updatesDir.listFiles()?.forEach { existing ->
            runCatching { existing.delete() }
        }

        val partFile = File(updatesDir, "niseha-update-v${info.versionCode}.apk.part")
        val targetFile = File(updatesDir, "niseha-update-v${info.versionCode}.apk")

        val connection = openHttpsFollowingRedirects(
            startUrl = info.apkUrl,
            readTimeoutMs = APK_READ_TIMEOUT_MS
        )
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download failed with HTTP $code")
            }
            val totalBytes = connection.contentLengthLong
            var downloadedBytes = 0L
            val buffer = ByteArray(16 * 1024)

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0) {
                            onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }

            if (downloadedBytes <= 0L || !partFile.exists()) {
                throw IllegalStateException("Empty APK downloaded")
            }

            val archiveInfo = readPackageArchiveInfo(context, partFile)
                ?: throw IllegalStateException("Corrupt APK archive")
            val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
            if (archiveInfo.packageName != context.packageName ||
                archiveVersionCode < info.versionCode.toLong()
            ) {
                throw IllegalStateException("Downloaded APK does not match expected package or version")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            onProgress(1f)
            targetFile
        } catch (t: Throwable) {
            runCatching { partFile.delete() }
            runCatching { targetFile.delete() }
            throw t
        } finally {
            connection.disconnect()
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun readPackageArchiveInfo(context: Context, apkFile: File): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }
    }

    private fun openHttpsFollowingRedirects(
        startUrl: String,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS) {
            if (!isValidHttpsUpdateUrl(currentUrl)) {
                throw IllegalArgumentException("Blocked non-trusted redirect URL")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                setRequestProperty("User-Agent", "NisehaPlanner-Android")
            }
            val status = conn.responseCode
            if (status in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect missing Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects")
    }
}
