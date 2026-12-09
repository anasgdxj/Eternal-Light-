package com.example.data.local

import android.content.Context
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class QuranAudioDownloadProgress(
    val downloadedAyahs: Int,
    val totalAyahs: Int,
    val downloadedBytes: Long
) {
    val isComplete: Boolean
        get() = totalAyahs > 0 && downloadedAyahs >= totalAyahs
}

/**
 * Stores verified EveryAyah MP3 files in the app-private files directory.
 *
 * Each ayah is downloaded to a temporary file and atomically renamed only after
 * its response and MP3 header have been validated. Interrupted downloads can be
 * resumed because completed ayah files are preserved.
 */
class QuranAudioDownloadRepository(context: Context) {

    private val appContext = context.applicationContext
    private val rootDirectory = File(appContext.filesDir, "quran_audio")

    fun findCachedAyahFile(reciter: Reciter, surahId: Int, ayahNumber: Int): File? {
        if (surahId !in 1..114 || ayahNumber !in 1..286) return null
        val file = ayahFile(reciter, surahId, ayahNumber)
        return file.takeIf(::isValidMp3File)
    }

    suspend fun getSurahProgress(
        reciter: Reciter,
        surah: Surah
    ): QuranAudioDownloadProgress = withContext(Dispatchers.IO) {
        validateSurah(surah)
        var count = 0
        var bytes = 0L
        for (ayahNumber in 1..surah.ayahCount) {
            currentCoroutineContext().ensureActive()
            val file = findCachedAyahFile(reciter, surah.id, ayahNumber)
            if (file != null) {
                count++
                bytes += file.length()
            }
        }
        QuranAudioDownloadProgress(count, surah.ayahCount, bytes)
    }

    suspend fun downloadSurah(
        reciter: Reciter,
        surah: Surah,
        onProgress: (QuranAudioDownloadProgress) -> Unit
    ): QuranAudioDownloadProgress = withContext(Dispatchers.IO) {
        validateSurah(surah)
        val destinationDirectory = surahDirectory(reciter, surah.id)
        if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
            throw IOException("تعذر إنشاء مجلد حفظ التلاوات على الجهاز.")
        }

        var count = 0
        var downloadedBytes = 0L
        for (ayahNumber in 1..surah.ayahCount) {
            currentCoroutineContext().ensureActive()

            val existing = findCachedAyahFile(reciter, surah.id, ayahNumber)
            if (existing != null) {
                count++
                downloadedBytes += existing.length()
                onProgress(QuranAudioDownloadProgress(count, surah.ayahCount, downloadedBytes))
                continue
            }

            if (appContext.filesDir.usableSpace < MINIMUM_FREE_SPACE_BYTES) {
                throw IOException("مساحة التخزين المتاحة منخفضة؛ حرّر مساحة ثم أعد التنزيل.")
            }
            if (downloadedBytes >= MAX_SURAH_BYTES) {
                throw IOException("وصل تنزيل هذه السورة إلى حد التخزين المسموح (512 ميغابايت).")
            }

            val savedFile = downloadAyah(reciter, surah.id, ayahNumber)
            if (downloadedBytes + savedFile.length() > MAX_SURAH_BYTES) {
                savedFile.delete()
                throw IOException("تجاوز حجم تلاوة السورة الحد المسموح (512 ميغابايت).")
            }
            count++
            downloadedBytes += savedFile.length()
            onProgress(QuranAudioDownloadProgress(count, surah.ayahCount, downloadedBytes))
        }

        QuranAudioDownloadProgress(count, surah.ayahCount, downloadedBytes)
    }

    suspend fun deleteSurah(reciter: Reciter, surahId: Int) = withContext(Dispatchers.IO) {
        require(surahId in 1..114) { "Invalid surah number" }
        val directory = surahDirectory(reciter, surahId)
        if (directory.exists() && !directory.deleteRecursively()) {
            throw IOException("تعذر حذف ملفات التلاوة من الجهاز.")
        }
    }

    private suspend fun downloadAyah(
        reciter: Reciter,
        surahId: Int,
        ayahNumber: Int
    ): File {
        val destination = ayahFile(reciter, surahId, ayahNumber)
        val temporary = File(destination.parentFile, destination.name + ".part")
        val audioUrl = URL(reciter.ayahAudioUrl(surahId, ayahNumber))
        if (!isTrustedEveryAyahEndpoint(audioUrl, reciter)) {
            throw IOException("مصدر التلاوة لا يطابق النطاق الصوتي المعتمد.")
        }
        val connection = (audioUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            // A recitation redirect must never silently change the audio publisher.
            instanceFollowRedirects = false
            useCaches = false
            setRequestProperty("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
            setRequestProperty("User-Agent", "NoorAlAbad-Android")
        }

        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("تعذر تنزيل الآية $ayahNumber (HTTP $responseCode).")
            }

            val contentType = connection.contentType?.lowercase()
            if (contentType != null &&
                (contentType.contains("text/html") || contentType.contains("application/json"))
            ) {
                throw IOException("مصدر التلاوة أعاد استجابة غير صوتية للآية $ayahNumber.")
            }

            val announcedLength = connection.contentLengthLong
            if (announcedLength > MAX_AYAH_BYTES) {
                throw IOException("حجم ملف الآية $ayahNumber أكبر من الحد المسموح.")
            }

            temporary.parentFile?.let { parent ->
                if (!parent.exists() && !parent.mkdirs()) {
                    throw IOException("تعذر إنشاء مجلد التلاوة.")
                }
            }

            connection.inputStream.use { input ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var totalBytes = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        totalBytes += read
                        if (totalBytes > MAX_AYAH_BYTES) {
                            throw IOException("تجاوز ملف الآية $ayahNumber الحد المسموح للحجم.")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.fd.sync()
                }
            }

            if (!isValidMp3File(temporary)) {
                throw IOException("ملف الآية $ayahNumber غير صالح أو ليس بصيغة MP3.")
            }

            if (destination.exists() && !destination.delete()) {
                throw IOException("تعذر استبدال ملف الآية الموجود.")
            }
            if (!temporary.renameTo(destination)) {
                throw IOException("تعذر حفظ ملف الآية بعد اكتمال التنزيل.")
            }
            return destination
        } finally {
            connection.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun validateSurah(surah: Surah) {
        require(surah.id in 1..114)
        require(surah.ayahCount > 0 && surah.ayahCount <= 286)
        require(surah.ayahs.size == surah.ayahCount)
        require(surah.ayahs.map { it.numberInSurah } == (1..surah.ayahCount).toList())
    }

    private fun ayahFile(reciter: Reciter, surahId: Int, ayahNumber: Int): File {
        val reciterId = reciter.id.takeIf { it.matches(Regex("[A-Za-z0-9_-]{1,48}")) }
            ?: throw IllegalArgumentException("Invalid reciter identifier")
        val directory = File(rootDirectory, reciterId).resolve(surahId.toString().padStart(3, '0'))
        return File(directory, ayahNumber.toString().padStart(3, '0') + ".mp3")
    }

    private fun surahDirectory(reciter: Reciter, surahId: Int): File {
        val firstFile = ayahFile(reciter, surahId, 1)
        return firstFile.parentFile ?: throw IOException("Invalid audio directory")
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val BUFFER_SIZE = 64 * 1024
        const val MINIMUM_MP3_BYTES = 1_024L
        const val MAX_AYAH_BYTES = 32L * 1024L * 1024L
        const val MINIMUM_FREE_SPACE_BYTES = 128L * 1024L * 1024L
        const val MAX_SURAH_BYTES = 512L * 1024L * 1024L
    }
}

internal fun isTrustedEveryAyahEndpoint(url: URL, reciter: Reciter): Boolean {
    val folder = reciter.everyAyahFolder
    if (!folder.matches(Regex("^[A-Za-z0-9_-]{1,80}$"))) return false
    return url.protocol.equals("https", ignoreCase = true) &&
        url.host.equals("everyayah.com", ignoreCase = true) &&
        (url.port == -1 || url.port == 443) &&
        url.userInfo == null &&
        url.query == null &&
        url.ref == null &&
        url.path.matches(Regex("^/data/" + Regex.escape(folder) + "/[0-9]{6}\\.mp3$"))
}
/** Lightweight MP3 signature validation used by downloader tests. */
internal fun isValidMp3File(file: File): Boolean {
    if (!file.isFile || file.length() < 1_024L) return false
    return try {
        file.inputStream().buffered().use { input ->
            val header = ByteArray(3)
            if (input.read(header) != header.size) {
                false
            } else {
                val hasId3Tag = header[0] == 0x49.toByte() &&
                    header[1] == 0x44.toByte() &&
                    header[2] == 0x33.toByte()
                val hasMpegFrame = header[0] == 0xFF.toByte() &&
                    (header[1].toInt() and 0xE0) == 0xE0
                hasId3Tag || hasMpegFrame
            }
        }
    } catch (_: IOException) {
        false
    }
}
