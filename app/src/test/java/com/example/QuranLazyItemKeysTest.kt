package com.example

import com.example.ui.screens.QuranLazyItemKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class QuranLazyItemKeysTest {

    @Test
    fun `index fixed rows and all surah rows have unique keys`() {
        val keys = listOf(
            QuranLazyItemKeys.indexHeader,
            QuranLazyItemKeys.indexSource,
            QuranLazyItemKeys.indexPlayer,
            QuranLazyItemKeys.indexResume,
            QuranLazyItemKeys.indexFavorites,
            QuranLazyItemKeys.indexSearch,
            QuranLazyItemKeys.indexFilters,
            QuranLazyItemKeys.indexSearchResultsHeader,
            QuranLazyItemKeys.indexEmptyState,
            QuranLazyItemKeys.indexBottomSpacer
        ) + (1..114).map(QuranLazyItemKeys::surah)

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `reader fixed rows and all Quran ayahs have unique keys`() {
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
            QuranLazyItemKeys.readerBismillah,
            QuranLazyItemKeys.readerEmptyAyahMessage,
            QuranLazyItemKeys.readerFooterNavigation
        ) + ayahCounts.flatMapIndexed { index, count ->
            (1..count).map { ayahNumber ->
                QuranLazyItemKeys.ayah(index + 1, ayahNumber)
            }
        }

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `reciter and mushaf rows use stable distinct namespaces`() {
        val reciterIds = listOf("alafasy", "husary", "abdulbasit", "muaiqly")
        val keys = reciterIds.flatMap {
            listOf(
                QuranLazyItemKeys.favoriteReciter(it),
                QuranLazyItemKeys.reciter(it)
            )
        } + (0..520).map { QuranLazyItemKeys.mushafChunk(2, it) }

        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `search and juz keys cannot collide with surah keys`() {
        val keys = (1..114).map(QuranLazyItemKeys::surah) +
            (1..30).map(QuranLazyItemKeys::juz) +
            (1..114).map { QuranLazyItemKeys.matchingAyah(it, 1) }

        assertEquals(keys.size, keys.toSet().size)
    }
}
