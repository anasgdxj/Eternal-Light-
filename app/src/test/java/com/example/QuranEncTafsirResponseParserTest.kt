package com.example

import com.example.data.local.QuranEncTafsirRepository
import com.example.data.local.QuranEncTafsirResponseParser
import com.example.data.local.isTrustedQuranEncEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.URL

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranEncTafsirResponseParserTest {

    @Test
    fun `parser preserves source Arabic text and footnotes in verse order`() {
        val payload = """
            {
              "result": [
                {
                  "sura": "1",
                  "aya": "1",
                  "translation": "أبتدئ قراءة القرآن باسم الله مستعيناً به.",
                  "footnotes": "حاشية المصدر الأولى"
                },
                {
                  "sura": "1",
                  "aya": "2",
                  "translation": "الثناء على الله بصفاته التي كلها أوصاف كمال.",
                  "footnotes": ""
                }
              ]
            }
        """.trimIndent()

        val parsed = QuranEncTafsirResponseParser.parse(
            json = payload,
            requestedSurahId = 1,
            expectedAyahCount = 2,
            cachedAtMillis = 1000L
        )

        assertEquals(2, parsed.size)
        assertEquals(1, parsed[0].ayahNumber)
        assertEquals("أبتدئ قراءة القرآن باسم الله مستعيناً به.", parsed[0].tafsirText)
        assertEquals("حاشية المصدر الأولى", parsed[0].footnotes)
        assertEquals(2, parsed[1].ayahNumber)
        assertEquals("الثناء على الله بصفاته التي كلها أوصاف كمال.", parsed[1].tafsirText)
        assertEquals(QuranEncTafsirRepository.SOURCE_VERSION, parsed[0].sourceVersion)
    }

    @Test
    fun `tafsir requests accept only the exact HTTPS QuranEnc endpoint`() {
        assertTrue(
            isTrustedQuranEncEndpoint(
                URL("https://quranenc.com/api/v1/translation/sura/arabic_moyassar/1"),
                1
            )
        )
        assertTrue(
            !isTrustedQuranEncEndpoint(
                URL("http://quranenc.com/api/v1/translation/sura/arabic_moyassar/1"),
                1
            )
        )
        assertTrue(
            !isTrustedQuranEncEndpoint(
                URL("https://quranenc.example/api/v1/translation/sura/arabic_moyassar/1"),
                1
            )
        )
        assertTrue(
            !isTrustedQuranEncEndpoint(
                URL("https://quranenc.com.evil.example/api/v1/translation/sura/arabic_moyassar/1"),
                1
            )
        )
        assertTrue(
            !isTrustedQuranEncEndpoint(
                URL("https://quranenc.com:8443/api/v1/translation/sura/arabic_moyassar/1"),
                1
            )
        )
        assertTrue(
            !isTrustedQuranEncEndpoint(
                URL("https://quranenc.com/api/v1/translation/sura/arabic_moyassar/2"),
                1
            )
        )
        assertTrue(
            !isTrustedQuranEncEndpoint(
                URL("https://user@quranenc.com/api/v1/translation/sura/arabic_moyassar/1"),
                1
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects incomplete surah responses`() {
        val payload = """{"result":[{"sura":"1","aya":"1","translation":"تفسير"}]}"""
        QuranEncTafsirResponseParser.parse(
            json = payload,
            requestedSurahId = 1,
            expectedAyahCount = 2,
            cachedAtMillis = 1000L
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects non sequential ayah records`() {
        val payload = """
            {
              "result": [
                {"sura":"1","aya":"2","translation":"الثانية","footnotes":""},
                {"sura":"1","aya":"1","translation":"الأولى","footnotes":""}
              ]
            }
        """.trimIndent()
        QuranEncTafsirResponseParser.parse(
            json = payload,
            requestedSurahId = 1,
            expectedAyahCount = 2,
            cachedAtMillis = 1000L
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parser rejects rows for another surah`() {
        val payload = """{"result":[{"sura":"2","aya":"1","translation":"نص","footnotes":""}]}"""
        QuranEncTafsirResponseParser.parse(
            json = payload,
            requestedSurahId = 1,
            expectedAyahCount = 1,
            cachedAtMillis = 1000L
        )
    }
}

