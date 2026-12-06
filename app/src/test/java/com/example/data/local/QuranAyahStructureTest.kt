package com.example.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class QuranAyahStructureTest {

    @Test
    fun canonicalSurahAyahCountsCoverTheCompleteQuran() {
        val counts = QuranAyahStructure.expectedAyahCountsBySurah

        assertEquals(114, counts.size)
        assertEquals(6236, counts.sum())
        assertEquals(7, counts.first())
        assertEquals(286, counts[1])
        assertEquals(6, counts.last())
    }

    @Test
    fun acceptsCanonicalAyahCountForSurah() {
        QuranAyahStructure.validateSurahCount(surahNumber = 2, actualCount = 286)
    }

    @Test
    fun rejectsUnexpectedAyahCountForSurah() {
        assertThrows(IllegalArgumentException::class.java) {
            QuranAyahStructure.validateSurahCount(surahNumber = 2, actualCount = 285)
        }
    }

    @Test
    fun rejectsSurahNumberOutsideCanonicalRange() {
        assertThrows(IllegalArgumentException::class.java) {
            QuranAyahStructure.validateSurahCount(surahNumber = 115, actualCount = 6)
        }
    }
}
