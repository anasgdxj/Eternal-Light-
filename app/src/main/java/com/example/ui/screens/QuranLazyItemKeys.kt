package com.example.ui.screens

/**
 * Stable, namespaced keys for lazy items in Quran screens.
 *
 * Compose requires keys to be unique across the entire LazyColumn, including
 * fixed rows and data rows. Prefixing every key prevents collisions between
 * implicit positional keys, numeric surah/ayah IDs, and fixed content.
 */
internal object QuranLazyItemKeys {
    const val indexHeader = "quran_index_header"
    const val indexSource = "quran_index_source"
    const val indexPlayer = "quran_index_player"
    const val indexResume = "quran_index_resume"
    const val indexFavorites = "quran_index_favorites"
    const val indexSearch = "quran_index_search"
    const val indexFilters = "quran_index_filters"
    const val indexSearchResultsHeader = "quran_index_search_results_header"
    const val indexEmptyState = "quran_index_empty_state"
    const val indexBottomSpacer = "quran_index_bottom_spacer"

    const val readerBismillah = "quran_reader_bismillah"
    const val readerEmptyAyahMessage = "quran_reader_empty_ayah_message"
    const val readerFooterNavigation = "quran_reader_footer_navigation"

    fun surah(surahId: Int): String = "quran_index_surah_$surahId"
    fun matchingAyah(surahId: Int, ayahNumber: Int): String =
        "quran_index_matching_ayah_${surahId}_${ayahNumber}"
    fun juz(juzNumber: Int): String = "quran_index_juz_$juzNumber"
    fun ayah(surahId: Int, ayahNumber: Int): String =
        "quran_reader_ayah_${surahId}_${ayahNumber}"
    fun mushafChunk(surahId: Int, chunkIndex: Int): String =
        "quran_reader_mushaf_chunk_${surahId}_${chunkIndex}"
    fun favoriteReciter(reciterId: String): String =
        "quran_reader_favorite_reciter_$reciterId"
    fun reciter(reciterId: String): String = "quran_index_reciter_$reciterId"
}
