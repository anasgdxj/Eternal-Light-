package com.example.data.local

import android.content.Context
import android.util.Xml
import com.example.domain.model.Ayah
import com.example.domain.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Loads the bundled Tanzil Uthmani text without rewriting or normalizing any verse text.
 *
 * The source text is stored verbatim in assets/quran-uthmani.txt. This reader only parses
 * the surah/ayah delimiters so the original Arabic verse substring is kept unchanged.
 */
data class SurahSummary(
    val id: Int,
    val nameArabic: String,
    val revelationTypeArabic: String,
    val ayahCount: Int
)

class QuranTextRepository(private val context: Context) {

    suspend fun loadSurahSummaries(): Map<Int, SurahSummary> = withContext(Dispatchers.IO) {
        readMetadata().mapValues { (index, meta) ->
            SurahSummary(
                id = index,
                nameArabic = "سورة ${meta.nameArabic}",
                revelationTypeArabic = meta.revelationTypeArabic,
                ayahCount = meta.ayahCount
            )
        }
    }

    suspend fun loadAyahExcerpt(surahId: Int, ayahNumber: Int): String? = withContext(Dispatchers.IO) {
        val targetPrefix = "$surahId|$ayahNumber|"
        context.assets.open(QURAN_TEXT_ASSET).use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.startsWith(targetPrefix)) {
                        return@withContext line.substring(targetPrefix.length).trim()
                    }
                }
            }
        }
        null
    }

    suspend fun loadSurahs(): List<Surah> = withContext(Dispatchers.IO) {
        val metadata = readMetadata()
        require(metadata.size == EXPECTED_SURAH_COUNT) {
            "Expected $EXPECTED_SURAH_COUNT surah metadata records, found ${metadata.size}"
        }

        val ayahsBySurah = Array(EXPECTED_SURAH_COUNT + 1) { mutableListOf<Ayah>() }
        var expectedGlobalNumber = 1

        context.assets.open(QURAN_TEXT_ASSET).use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                var lineNumber = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    lineNumber += 1

                    val firstSeparator = line.indexOf('|')
                    if (firstSeparator <= 0) continue

                    val surahPart = line.substring(0, firstSeparator)
                    if (!surahPart.all { it in '0'..'9' }) continue

                    val secondSeparator = line.indexOf('|', firstSeparator + 1)
                    require(secondSeparator > firstSeparator + 1) {
                        "Invalid Quran record at source line $lineNumber"
                    }

                    val ayahPart = line.substring(firstSeparator + 1, secondSeparator)
                    require(ayahPart.all { it in '0'..'9' }) {
                        "Invalid ayah number at source line $lineNumber"
                    }

                    val surahNumber = surahPart.toInt()
                    val ayahNumber = ayahPart.toInt()
                    require(surahNumber in 1..EXPECTED_SURAH_COUNT) {
                        "Invalid surah number $surahNumber at source line $lineNumber"
                    }

                    val surahMetadata = metadata[surahNumber]
                        ?: error("Missing metadata for surah $surahNumber")
                    val surahAyahs = ayahsBySurah[surahNumber]
                    val expectedAyahNumber = surahAyahs.size + 1
                    require(ayahNumber == expectedAyahNumber) {
                        "Unexpected ayah order in surah $surahNumber: expected $expectedAyahNumber, found $ayahNumber"
                    }

                    val arabicText = line.substring(secondSeparator + 1)
                    require(arabicText.isNotEmpty()) {
                        "Empty Quran text at source line $lineNumber"
                    }

                    val globalNumber = surahMetadata.startAyahIndex + ayahNumber
                    require(globalNumber == expectedGlobalNumber) {
                        "Unexpected global ayah index at $surahNumber:$ayahNumber"
                    }

                    surahAyahs += Ayah(
                        numberInSurah = ayahNumber,
                        globalNumber = globalNumber,
                        arabicText = arabicText,
                        tafsirText = null,
                        tafsirSource = null
                    )
                    expectedGlobalNumber += 1
                }
            }
        }

        require(expectedGlobalNumber == EXPECTED_AYAH_COUNT + 1) {
            "Expected $EXPECTED_AYAH_COUNT ayahs, found ${expectedGlobalNumber - 1}"
        }

        val result = (1..EXPECTED_SURAH_COUNT).map { surahNumber ->
            val meta = metadata[surahNumber]
                ?: error("Missing metadata for surah $surahNumber")
            val ayahs = ayahsBySurah[surahNumber]

            require(ayahs.size == meta.ayahCount) {
                "Surah $surahNumber has ${ayahs.size} ayahs; metadata declares ${meta.ayahCount}"
            }
            require(meta.startAyahIndex + 1 == (ayahs.firstOrNull()?.globalNumber ?: -1)) {
                "Global ayah index does not match metadata for surah $surahNumber"
            }

            Surah(
                id = surahNumber,
                nameArabic = "سورة ${meta.nameArabic}",
                revelationTypeArabic = meta.revelationTypeArabic,
                ayahCount = meta.ayahCount,
                subtitleArabic = "ترتيب النزول: ${meta.revelationOrder}",
                ayahs = ayahs.toList(),
                // Al-Fatiha contains the Basmala as its first ayah. Other surahs show
                // the separate opening Basmala except At-Tawbah (surah 9).
                hasBismillah = surahNumber != 1 && surahNumber != 9
            )
        }

        require(result.size == EXPECTED_SURAH_COUNT)
        require(result.sumOf { it.ayahs.size } == EXPECTED_AYAH_COUNT)
        result
    }

    private fun readMetadata(): Map<Int, SurahMetadata> {
        val parser = Xml.newPullParser()
        context.assets.open(QURAN_METADATA_ASSET).use { input ->
            parser.setInput(input, Charsets.UTF_8.name())
            val result = linkedMapOf<Int, SurahMetadata>()
            var eventType = parser.eventType

            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "sura") {
                    val index = parser.getAttributeValue(null, "index")?.toIntOrNull()
                        ?: error("Invalid surah metadata index")
                    val ayahCount = parser.getAttributeValue(null, "ayas")?.toIntOrNull()
                        ?: error("Invalid ayah count for surah $index")
                    val startAyahIndex = parser.getAttributeValue(null, "start")?.toIntOrNull()
                        ?: error("Invalid starting ayah index for surah $index")
                    val arabicName = parser.getAttributeValue(null, "name")
                        ?.takeIf { it.isNotBlank() }
                        ?: error("Missing Arabic name for surah $index")
                    val revelationType = parser.getAttributeValue(null, "type")
                        ?: error("Missing revelation type for surah $index")
                    val revelationOrder = parser.getAttributeValue(null, "order")?.toIntOrNull()
                        ?: error("Invalid revelation order for surah $index")

                    require(index in 1..EXPECTED_SURAH_COUNT)
                    require(ayahCount > 0)
                    require(startAyahIndex >= 0)

                    val metadata = SurahMetadata(
                        index = index,
                        nameArabic = arabicName,
                        ayahCount = ayahCount,
                        startAyahIndex = startAyahIndex,
                        revelationTypeArabic = when (revelationType) {
                            "Meccan" -> "مكية"
                            "Medinan" -> "مدنية"
                            else -> error("Unknown revelation type for surah $index")
                        },
                        revelationOrder = revelationOrder
                    )
                    require(result.put(index, metadata) == null) {
                        "Duplicate metadata for surah $index"
                    }
                }
                eventType = parser.next()
            }

            return result
        }
    }

    private data class SurahMetadata(
        val index: Int,
        val nameArabic: String,
        val ayahCount: Int,
        val startAyahIndex: Int,
        val revelationTypeArabic: String,
        val revelationOrder: Int
    )

    private companion object {
        const val QURAN_TEXT_ASSET = "quran-uthmani.txt"
        const val QURAN_METADATA_ASSET = "quran-metadata.xml"
        const val EXPECTED_SURAH_COUNT = 114
        const val EXPECTED_AYAH_COUNT = 6236
    }
}
