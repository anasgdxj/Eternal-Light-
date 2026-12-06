package com.example.ui.screens

/**
 * Stable, namespaced keys for every lazy item in the Quran screens.
 *
 * LazyColumn keys share one namespace across the entire list. Using raw
 * surah/ayah numbers can collide with the positional keys Compose assigns
 * to fixed header items, which can prevent the reader from composing.
 */
internal object QuranLazyItemKeys {
    const val indexHeader = "quran_index_header"
    const val indexSource = "quran_index_source"
    const val indexPlayer = "quran_index_player"
    const val indexResume = "quran_index_resume"
    const val indexSearch = "quran_index_search"
    const val indexBottomSpacer = "quran_index_bottom_spacer"

    const val readerAudioControls = "quran_reader_audio_controls"
    const val readerEmptyAyahMessage = "quran_reader_empty_ayah_message"
    const val readerBismillah = "quran_reader_bismillah"
    const val readerBottomSpacer = "quran_reader_bottom_spacer"

    fun surah(surahId: Int): String = "quran_index_surah_$surahId"
    fun ayah(surahId: Int, ayahNumber: Int): String =
        "quran_reader_ayah_${surahId}_${ayahNumber}"

    fun favoriteReciter(reciterId: String): String =
        "quran_reader_favorite_reciter_$reciterId"

    fun reciter(reciterId: String): String = "quran_reciter_picker_$reciterId"
}
