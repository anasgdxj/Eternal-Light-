package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuranTextRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranTextRepositoryTest {

    @Test
    fun `bundled Tanzil text loads all surahs and all 6236 ayahs without modification`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val surahs = QuranTextRepository(context).loadSurahs()

        assertEquals(114, surahs.size)
        assertEquals(6236, surahs.sumOf { it.ayahs.size })
        assertEquals("سورة الفاتحة", surahs.first().nameArabic)
        assertEquals(7, surahs.first().ayahCount)
        assertEquals(286, surahs[1].ayahCount)
        assertEquals(11, surahs[92].ayahCount)
        assertEquals(6, surahs.last().ayahCount)

        assertEquals(1, surahs.first().ayahs.first().globalNumber)
        assertEquals(6080, surahs[92].ayahs.first().globalNumber)
        assertEquals(6236, surahs.last().ayahs.last().globalNumber)
        assertTrue(surahs.first().ayahs.first().arabicText.startsWith("بِسْمِ"))
        assertFalse(surahs.first().hasBismillah)
        assertTrue(surahs[1].hasBismillah)
        assertFalse(surahs[8].hasBismillah)
        assertNull(surahs[1].ayahs.first().tafsirText)
        assertNull(surahs[1].ayahs.first().tafsirSource)
    }

    @Test
    fun `every surah has sequential ayah numbering matching its metadata`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val surahs = QuranTextRepository(context).loadSurahs()

        surahs.forEach { surah ->
            assertEquals((1..surah.ayahCount).toList(), surah.ayahs.map { it.numberInSurah })
            assertTrue(surah.ayahs.all { it.arabicText.isNotEmpty() })
            assertTrue(surah.ayahs.all { it.globalNumber > 0 })
        }
    }
}
