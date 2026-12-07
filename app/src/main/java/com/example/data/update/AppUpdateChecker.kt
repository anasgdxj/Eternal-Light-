package com.example.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheckResult {
    data class Available(
        val versionName: String,
        val versionCode: Int,
        val downloadUrl: String,
        val releaseNotes: String,
        val sha256: String,
        val sizeBytes: Long,
        val forceUpdate: Boolean
    ) : UpdateCheckResult

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : UpdateCheckResult

    data object Failed : UpdateCheckResult
}

object AppUpdateChecker {
    private const val MANIFEST_URL = "https://noor-alabad.pages.dev/update.json"
    private const val EXPECTED_PACKAGE = "com.aistudio.nooralabad.qmrkzt"
    private const val EXPECTED_DOWNLOAD_HOST = "noor-alabad.pages.dev"
    private const val EXPECTED_DOWNLOAD_PATH = "/downloads/app-release.apk"
    private const val MAX_MANIFEST_BYTES = 64 * 1024
    private const val MAX_APK_BYTES = 25L * 1024L * 1024L

    suspend fun check(currentVersionName: String, currentVersionCode: Int): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                }

                if (connection.responseCode !in 200..299) {
                    throw IOException("Update manifest request failed.")
                }

                val jsonText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val result = StringBuilder()
                    val buffer = CharArray(4_096)
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        result.append(buffer, 0, count)
                        if (result.length > MAX_MANIFEST_BYTES) {
                            throw IOException("Update manifest is too large.")
                        }
                    }
                    result.toString()
                }

                val manifest = JSONObject(jsonText)
                val packageName = manifest.getString("packageName")
                val versionName = manifest.getString("versionName")
                val versionCode = manifest.getInt("versionCode")
                val downloadUrl = manifest.getString("downloadUrl")
                val sha256 = manifest.getString("sha256")
                val sizeBytes = manifest.getLong("sizeBytes")
                val releaseNotes = manifest.optString("releaseNotes").take(1_500)
                val forceUpdate = manifest.optBoolean("forceUpdate", false)

                require(packageName == EXPECTED_PACKAGE)
                require(versionName.isNotBlank() && versionCode > 0)
                require(sha256.matches(Regex("^[a-fA-F0-9]{64}$")))
                require(sizeBytes in 1L..MAX_APK_BYTES)

                val downloadUri = URI(downloadUrl)
                require(downloadUri.scheme == "https")
                require(downloadUri.host == EXPECTED_DOWNLOAD_HOST)
                require(downloadUri.path == EXPECTED_DOWNLOAD_PATH)

                if (versionCode > currentVersionCode) {
                    UpdateCheckResult.Available(
                        versionName = versionName,
                        versionCode = versionCode,
                        downloadUrl = downloadUri.toASCIIString(),
                        releaseNotes = releaseNotes,
                        sha256 = sha256.lowercase(),
                        sizeBytes = sizeBytes,
                        forceUpdate = forceUpdate
                    )
                } else {
                    UpdateCheckResult.UpToDate(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode
                    )
                }
            } catch (_: Exception) {
                UpdateCheckResult.Failed
            } finally {
                connection?.disconnect()
            }
        }

    suspend fun downloadAndVerify(update: UpdateCheckResult.Available, cacheDir: File): File =
        withContext(Dispatchers.IO) {
            val uri = URI(update.downloadUrl)
            require(uri.scheme == "https")
            require(uri.host == EXPECTED_DOWNLOAD_HOST)
            require(uri.path == EXPECTED_DOWNLOAD_PATH)
            require(update.sizeBytes in 1L..MAX_APK_BYTES)
            require(update.sha256.matches(Regex("^[a-fA-F0-9]{64}$")))

            val updateDirectory = File(cacheDir, "updates")
            if (!updateDirectory.exists() && !updateDirectory.mkdirs()) {
                throw IOException("Unable to create update cache directory.")
            }

            val apkFile = File(updateDirectory, "noor-alabad-${update.versionCode}.apk")
            val temporaryFile = File(updateDirectory, apkFile.name + ".part")
            var connection: HttpURLConnection? = null

            try {
                connection = (URL(uri.toASCIIString()).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    useCaches = false
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/vnd.android.package-archive")
                }

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("APK download failed.")
                }

                val contentLength = connection.contentLengthLong
                if (contentLength > 0L && contentLength != update.sizeBytes) {
                    throw IOException("APK size does not match the update manifest.")
                }

                val digest = MessageDigest.getInstance("SHA-256")
                var downloadedBytes = 0L
                connection.inputStream.use { input ->
                    BufferedOutputStream(FileOutputStream(temporaryFile)).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            downloadedBytes += count
                            if (downloadedBytes > update.sizeBytes || downloadedBytes > MAX_APK_BYTES) {
                                throw IOException("APK exceeds the expected download size.")
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                    }
                }

                if (downloadedBytes != update.sizeBytes) {
                    throw IOException("APK download is incomplete.")
                }

                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                if (!actualSha256.equals(update.sha256, ignoreCase = true)) {
                    throw SecurityException("APK SHA-256 verification failed.")
                }

                if (apkFile.exists() && !apkFile.delete()) {
                    throw IOException("Unable to replace the cached APK.")
                }
                if (!temporaryFile.renameTo(apkFile)) {
                    throw IOException("Unable to finalize the verified APK.")
                }
                apkFile
            } catch (error: Exception) {
                temporaryFile.delete()
                throw error
            } finally {
                connection?.disconnect()
            }
        }
}
