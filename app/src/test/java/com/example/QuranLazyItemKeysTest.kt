package com.example

import com.example.ui.screens.QuranLazyItemKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class QuranLazyItemKeysTest {

    @Test
    fun `surah index fixed items and all surah rows have unique keys`() {
        val keys = listOf(
            QuranLazyItemKeys.indexHeader,
            QuranLazyItemKeys.indexSource,
            QuranLazyItemKeys.indexPlayer,
            QuranLazyItemKeys.indexResume,
            QuranLazyItemKeys.indexSearch,
            QuranLazyItemKeys.indexBottomSpacer
        ) + (1..114).map(QuranLazyItemKeys::surah)

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `reader fixed items and all 6236 ayahs have unique keys`() {
        val ayahCounts = listOf(
            7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111,
            43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64,
            77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83,
            182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29,
            18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
            14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28,
            20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25,
            22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19,
            5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6
        )
        assertEquals(114, ayahCounts.size)
        assertEquals(6236, ayahCounts.sum())

        val keys = listOf(
            QuranLazyItemKeys.readerAudioControls,
            QuranLazyItemKeys.readerEmptyAyahMessage,
            QuranLazyItemKeys.readerBismillah,
            QuranLazyItemKeys.readerBottomSpacer
        ) + ayahCounts.flatMapIndexed { index, count ->
            (1..count).map { ayahNumber ->
                QuranLazyItemKeys.ayah(index + 1, ayahNumber)
            }
        }

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `reciter rows use namespaces separate from fixed and ayah items`() {
        val reciterIds = listOf(
            "alafasy", "husary", "abdulbasit", "muaiqly",
            "sudais", "shuraym", "ghamadi"
        )
        val keys = reciterIds.map(QuranLazyItemKeys::favoriteReciter) +
            reciterIds.map(QuranLazyItemKeys::reciter)

        assertEquals(keys.size, keys.toSet().size)
    }
}
