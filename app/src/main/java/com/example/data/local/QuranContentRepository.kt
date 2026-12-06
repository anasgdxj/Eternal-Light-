package com.example.data.local

import android.content.Context
import android.util.AtomicFile
import com.example.domain.model.Ayah
import com.example.domain.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal object QuranAyahStructure {
    val expectedAyahCountsBySurah: List<Int> = listOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
        123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
        28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
        11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
        5, 4, 5, 6
    )

    fun validateSurahCount(surahNumber: Int, actualCount: Int) {
        val expectedCount = expectedAyahCountsBySurah.getOrNull(surahNumber - 1)
            ?: throw IllegalArgumentException("Invalid Surah number: $surahNumber")
        require(actualCount == expectedCount) {
            "Invalid Ayah count for Surah $surahNumber: expected $expectedCount, received $actualCount"
        }
    }
}

data class QuranLoadResult(
    val surahs: List<Surah>,
    val messageArabic: String
)

/**
 * Downloads the Uthmani Quran edition once, validates its complete structure,
 * and stores the response privately in app storage for offline reading.
 *
 * Source: https://api.alquran.cloud/v1/quran/quran-uthmani
 * This endpoint does not require an API key.
 */
class QuranContentRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cacheFile = AtomicFile(File(appContext.filesDir, "quran-uthmani-v1.json"))
    private val loadMutex = Mutex()

    suspend fun load(forceRefresh: Boolean = false): QuranLoadResult {
        loadMutex.lock()
        try {
            return withContext(Dispatchers.IO) {
                val cached = readCache()

                if (!forceRefresh && cached != null) {
                    return@withContext QuranLoadResult(
                        surahs = cached,
                        messageArabic = "المصحف الكامل محفوظ على الجهاز: ١١٤ سورة و٦٢٣٦ آية، ومتاح دون اتصال. التفسير الميسّر مرتبط ببعض المواضع فقط."
                    )
                }

                try {
                    val payload = downloadQuran()
                    val surahs = parseAndValidate(payload)
                    writeCache(payload)
                    QuranLoadResult(
                        surahs = surahs,
                        messageArabic = "اكتمل تحميل المصحف: ١١٤ سورة و٦٢٣٦ آية بالرسم العثماني، وحُفظ محلياً. التفسير الميسّر مرتبط ببعض المواضع فقط."
                    )
                } catch (_: Exception) {
                    if (cached != null) {
                        QuranLoadResult(
                            surahs = cached,
                            messageArabic = "تعذّر تحديث المصحف؛ نستخدم النسخة الكاملة المحفوظة على الجهاز دون اتصال."
                        )
                    } else {
                        QuranLoadResult(
                            surahs = CuratedQuranData.surahs,
                            messageArabic = "تعذّر تحميل المصحف الكامل. المتاح محلياً حالياً ١٢ سورة فقط؛ اتصل بالإنترنت ثم أعد المحاولة."
                        )
                    }
                }
            }
        } finally {
            loadMutex.unlock()
        }
    }

    private fun downloadQuran(): String {
        val connection = (URL(QURAN_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NoorAlAbad-Android")
        }

        return try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("Quran service returned HTTP $responseCode")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun readCache(): List<Surah>? {
        return try {
            val payload = cacheFile.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseAndValidate(payload)
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCache(payload: String) {
        val output = cacheFile.startWrite()
        try {
            output.write(payload.toByteArray(Charsets.UTF_8))
            cacheFile.finishWrite(output)
        } catch (exception: Exception) {
            runCatching { cacheFile.failWrite(output) }
            throw exception
        }
    }

    private fun parseAndValidate(payload: String): List<Surah> {
        val root = JSONObject(payload)
        require(root.optInt("code") == 200 && root.optString("status") == "OK") {
            "Quran service returned an unsuccessful response"
        }

        val data = root.getJSONObject("data")
        val sourceSurahs = data.getJSONArray("surahs")
        require(sourceSurahs.length() == EXPECTED_SURAH_COUNT) {
            "Incomplete Quran response: expected 114 surahs"
        }

        val curatedTafsir = CuratedQuranData.surahs
            .flatMap { it.ayahs }
            .associateBy { it.globalNumber }

        var expectedGlobalNumber = 1
        val surahs = ArrayList<Surah>(EXPECTED_SURAH_COUNT)

        for (surahIndex in 0 until sourceSurahs.length()) {
            val sourceSurah = sourceSurahs.getJSONObject(surahIndex)
            val surahNumber = sourceSurah.getInt("number")
            require(surahNumber == surahIndex + 1) { "Unexpected Surah order" }

            val expectedAyahCount = sourceSurah.getInt("numberOfAyahs")
            QuranAyahStructure.validateSurahCount(surahNumber, expectedAyahCount)
            val sourceAyahs = sourceSurah.getJSONArray("ayahs")
            require(sourceAyahs.length() == expectedAyahCount) {
                "Incomplete Ayah list for Surah $surahNumber"
            }

            val ayahs = ArrayList<Ayah>(expectedAyahCount)
            for (ayahIndex in 0 until sourceAyahs.length()) {
                val sourceAyah = sourceAyahs.getJSONObject(ayahIndex)
                val globalNumber = sourceAyah.getInt("number")
                require(globalNumber == expectedGlobalNumber) {
                    "Quran Ayah sequence is incomplete or out of order"
                }
                val numberInSurah = sourceAyah.getInt("numberInSurah")
                require(numberInSurah == ayahIndex + 1) {
                    "Ayah numbering is incomplete or out of order in Surah $surahNumber"
                }
                val arabicText = sourceAyah.getString("text")
                require(arabicText.isNotBlank()) {
                    "Missing Arabic text for Ayah $globalNumber"
                }
                expectedGlobalNumber++

                val curated = curatedTafsir[globalNumber]
                ayahs += Ayah(
                    numberInSurah = numberInSurah,
                    globalNumber = globalNumber,
                    arabicText = arabicText,
                    tafsirText = curated?.tafsirText
                        ?: "لم يُربط تفسير موثّق لهذه الآية في التطبيق بعد.",
                    tafsirSource = curated?.tafsirSource ?: "التفسير غير متاح حالياً"
                )
            }

            val revelationType = when (sourceSurah.optString("revelationType")) {
                "Meccan" -> "مكية"
                "Medinan" -> "مدنية"
                else -> "غير محدد"
            }

            surahs += Surah(
                id = surahNumber,
                nameArabic = sourceSurah.getString("name"),
                revelationTypeArabic = revelationType,
                ayahCount = expectedAyahCount,
                subtitleArabic = "$revelationType • $expectedAyahCount آية",
                ayahs = ayahs,
                // Al-Fatihah begins with the Basmala as its first Ayah; At-Tawbah has no Basmala.
                hasBismillah = surahNumber != 1 && surahNumber != 9
            )
        }

        require(expectedGlobalNumber == EXPECTED_AYAH_COUNT + 1) {
            "Incomplete Quran response: expected 6236 Ayahs"
        }
        return surahs
    }

    private companion object {
        const val QURAN_URL = "https://api.alquran.cloud/v1/quran/quran-uthmani"
        const val EXPECTED_SURAH_COUNT = 114
        const val EXPECTED_AYAH_COUNT = 6236
    }
}
