package com.example.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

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
                require(sizeBytes > 0L)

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
}
