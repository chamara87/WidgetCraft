package com.widgetcraft.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url")
    val browserDownloadUrl: String = ""
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name")
    val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url")
    val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

data class UpdateReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(
        val currentVersion: String,
        val release: UpdateReleaseInfo,
        val isDownloading: Boolean = false,
        val downloadProgress: Float = 0f,
        val downloadedApk: File? = null
    ) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FAILED
}

object AppUpdateChecker {

    const val REPO_OWNER = "chamara87"
    const val REPO_NAME = "WidgetCraft"
    const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    private val json = Json { ignoreUnknownKeys = true }
    private val apkUrlRegex = Regex("""https://github\.com/[^\s)"']+\.apk""")

    fun currentVersionName(context: Context): String {
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.2.0"
        }.getOrDefault("1.2.0")
    }

    /**
     * Compares semantic versions like "v1.2.0" and "1.1.0".
     * Returns > 0 if [remote] is newer than [current], 0 if equal, < 0 if older.
     */
    fun compareSemVer(remote: String, current: String): Int {
        val rParts = parseVersionParts(remote)
        val cParts = parseVersionParts(current)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return clean.split(".").map { segment ->
            segment.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun extractApkDownloadUrl(release: GitHubReleaseDto): String {
        val assetApk = release.assets.firstOrNull { asset ->
            asset.browserDownloadUrl.endsWith(".apk", ignoreCase = true)
        }?.browserDownloadUrl
        if (!assetApk.isNullOrBlank()) return assetApk

        val bodyApk = apkUrlRegex.find(release.body)?.value
        if (!bodyApk.isNullOrBlank()) return bodyApk

        val tag = release.tagName.trim()
        return if (tag.isNotBlank()) {
            "https://github.com/$REPO_OWNER/$REPO_NAME/raw/main/releases/WidgetCraft-$tag.apk"
        } else {
            release.htmlUrl.ifBlank { RELEASES_PAGE_URL }
        }
    }

    suspend fun checkForUpdate(currentVersion: String): UpdateCheckState = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "WidgetCraft-Android/$currentVersion")
            }

            try {
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckState.UpToDate(currentVersion)
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckState.Error("GitHub returned HTTP $code. Try again shortly.")
                }

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val dto = json.decodeFromString<GitHubReleaseDto>(body)
                val remoteVersion = dto.tagName.trim().removePrefix("v").removePrefix("V")

                if (remoteVersion.isBlank() || compareSemVer(remoteVersion, currentVersion) <= 0) {
                    UpdateCheckState.UpToDate(currentVersion)
                } else {
                    val info = UpdateReleaseInfo(
                        tagName = dto.tagName.trim(),
                        versionName = remoteVersion,
                        title = dto.name.ifBlank { "WidgetCraft ${dto.tagName}" },
                        releaseNotes = summarizeNotes(dto.body),
                        releasePageUrl = dto.htmlUrl.ifBlank { RELEASES_PAGE_URL },
                        apkDownloadUrl = extractApkDownloadUrl(dto)
                    )
                    UpdateCheckState.UpdateAvailable(
                        currentVersion = currentVersion,
                        release = info
                    )
                }
            } finally {
                connection.disconnect()
            }
        }.getOrElse {
            UpdateCheckState.Error("Unable to reach GitHub. Check your internet connection.")
        }
    }

    private fun summarizeNotes(body: String): String {
        val cleanedLines = body.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("### Direct APK", ignoreCase = true) &&
                    !line.contains(".apk)") &&
                    !line.startsWith("### Install", ignoreCase = true)
            }
            .take(5)
        return cleanedLines.joinToString("\n").ifBlank {
            "A newer version of WidgetCraft is available on GitHub."
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "WidgetCraft-update.apk")
            if (outFile.exists()) outFile.delete()

            var currentUrl = downloadUrl
            var redirects = 0
            var connection: HttpURLConnection

            while (true) {
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "WidgetCraft-Android")
                }
                val status = connection.responseCode
                if (status in 300..399 && redirects < 5) {
                    val nextLocation = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (nextLocation.isNullOrBlank()) error("Redirect without location")
                    currentUrl = nextLocation
                    redirects++
                } else {
                    break
                }
            }

            try {
                if (connection.responseCode !in 200..299) {
                    error("Download failed (HTTP ${connection.responseCode})")
                }
                val totalBytes = connection.contentLengthLong.coerceAtLeast(1L)
                var downloadedBytes = 0L
                val buffer = ByteArray(16 * 1024)

                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                        output.flush()
                    }
                }
                onProgress(1f)
                outFile
            } finally {
                connection.disconnect()
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchResult {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return if (runCatching { context.startActivity(settingsIntent) }.isSuccess) {
                InstallLaunchResult.NEEDS_PERMISSION
            } else {
                InstallLaunchResult.FAILED
            }
        }

        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.LAUNCHED
        }.getOrDefault(InstallLaunchResult.FAILED)
    }

    fun openUrlInBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
