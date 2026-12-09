package com.example.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

class QuranEncTafsirRepository(
    private val dao: QuranTafsirDao
) {
    suspend fun getCachedSurah(surahId: Int): List<QuranTafsirCacheEntity> =
        withContext(Dispatchers.IO) {
            dao.getSurahTafsir(surahId)
        }

    fun isCacheFresh(
        cached: List<QuranTafsirCacheEntity>,
        expectedAyahCount: Int
    ): Boolean {
        if (cached.size != expectedAyahCount || expectedAyahCount <= 0) return false
        if (cached.any { it.sourceVersion != SOURCE_VERSION }) return false
        val ordered = cached.sortedBy { it.ayahNumber }
        if (ordered.map { it.ayahNumber } != (1..expectedAyahCount).toList()) return false
        val newestCacheTime = ordered.maxOfOrNull { it.cachedAtMillis } ?: return false
        return System.currentTimeMillis() - newestCacheTime < CACHE_MAX_AGE_MILLIS
    }

    suspend fun refreshSurah(
        surahId: Int,
        expectedAyahCount: Int
    ): List<QuranTafsirCacheEntity> = withContext(Dispatchers.IO) {
        require(surahId in 1..114) { "Surah number must be between 1 and 114" }
        require(expectedAyahCount > 0) { "Expected ayah count must be positive" }

        val url = URL("$API_BASE/$TRANSLATION_KEY/$surahId")
        if (!isTrustedQuranEncEndpoint(url, surahId)) {
            throw IOException("QuranEnc endpoint did not match the trusted source.")
        }
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            useCaches = false
            // Never follow redirects for religious text: a redirect could silently
            // replace the intended publisher with a different content source.
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NoorAlAbad-Android/1.0")
        }

        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("QuranEnc returned HTTP $responseCode")
            }
            val payload = connection.inputStream.use { input ->
                readBoundedUtf8(input)
            }

            val parsed = QuranEncTafsirResponseParser.parse(
                json = payload,
                requestedSurahId = surahId,
                expectedAyahCount = expectedAyahCount,
                cachedAtMillis = System.currentTimeMillis()
            )

            dao.cacheSurahTafsir(parsed)
            parsed
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val SOURCE_NAME = "التفسير الميسر — مجمع الملك فهد لطباعة المصحف الشريف"
        const val SOURCE_SITE = "QuranEnc.com"
        const val SOURCE_URL = "https://quranenc.com/ar/browse/arabic_moyassar"
        const val SOURCE_VERSION = "V1.0.1"
        const val SOURCE_VERSION_DATE = "09/11/2026"

        private const val API_BASE =
            "https://quranenc.com/api/v1/translation/sura"
        private const val TRANSLATION_KEY = "arabic_moyassar"
        private const val CONNECT_TIMEOUT_MILLIS = 15_000
        private const val READ_TIMEOUT_MILLIS = 30_000
        private const val CACHE_MAX_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
        internal const val MAX_RESPONSE_CHARS = 4 * 1024 * 1024

        internal fun readBoundedUtf8(
            input: InputStream,
            maxChars: Int = MAX_RESPONSE_CHARS
        ): String {
            require(maxChars > 0) { "maxChars must be positive" }
            val reader = input.bufferedReader(StandardCharsets.UTF_8)
            val buffer = CharArray(8192)
            val builder = StringBuilder()
            while (true) {
                val read = reader.read(buffer)
                if (read == -1) break
                if (builder.length + read > maxChars) {
                    throw IOException("QuranEnc response exceeded maximum allowed size ($maxChars chars)")
                }
                builder.append(buffer, 0, read)
            }
            return builder.toString()
        }
    }
}

internal fun isTrustedQuranEncEndpoint(url: URL, surahId: Int): Boolean {
    if (surahId !in 1..114) return false
    return url.protocol.equals("https", ignoreCase = true) &&
        url.host.equals("quranenc.com", ignoreCase = true) &&
        (url.port == -1 || url.port == 443) &&
        url.userInfo == null &&
        url.query == null &&
        url.ref == null &&
        url.path == "/api/v1/translation/sura/arabic_moyassar/$surahId"
}

internal object QuranEncTafsirResponseParser {
    fun parse(
        json: String,
        requestedSurahId: Int,
        expectedAyahCount: Int,
        cachedAtMillis: Long
    ): List<QuranTafsirCacheEntity> {
        require(requestedSurahId in 1..114)
        require(expectedAyahCount > 0)

        val response = JSONObject(json)
        val rows = response.optJSONArray("result")
            ?: throw IOException("QuranEnc response does not contain a result array")

        require(rows.length() == expectedAyahCount) {
            "QuranEnc returned ${rows.length()} ayahs; expected $expectedAyahCount"
        }

        return (0 until rows.length()).map { index ->
            val item = rows.optJSONObject(index)
                ?: throw IOException("QuranEnc returned an invalid ayah record at row ${index + 1}")
            val surahNumber = item.optString("sura").toIntOrNull()
                ?: throw IOException("QuranEnc returned an invalid surah number")
            val ayahNumber = item.optString("aya").toIntOrNull()
                ?: throw IOException("QuranEnc returned an invalid ayah number")
            require(surahNumber == requestedSurahId) {
                "QuranEnc returned surah $surahNumber while $requestedSurahId was requested"
            }
            require(ayahNumber == index + 1) {
                "QuranEnc ayah sequence mismatch: expected ${index + 1}, received $ayahNumber"
            }

            val translation = item.optString("translation", "")
                .takeUnless { it == "null" } ?: ""
            val footnotes = item.optString("footnotes", "")
                .takeUnless { it == "null" } ?: ""
            require(translation.isNotBlank()) {
                "QuranEnc returned an empty tafsir text for surah $requestedSurahId ayah $ayahNumber"
            }

            QuranTafsirCacheEntity(
                surahId = requestedSurahId,
                ayahNumber = ayahNumber,
                tafsirText = translation,
                footnotes = footnotes,
                sourceVersion = QuranEncTafsirRepository.SOURCE_VERSION,
                cachedAtMillis = cachedAtMillis
            )
        }
    }
}
