package com.example.domain.model

data class QuranAudioDownloadState(
    val reciterId: String? = null,
    val surahId: Int? = null,
    val downloadedAyahs: Int = 0,
    val totalAyahs: Int = 0,
    val downloadedBytes: Long = 0L,
    val isDownloading: Boolean = false,
    val errorMessage: String? = null
) {
    val isComplete: Boolean
        get() = totalAyahs > 0 && downloadedAyahs >= totalAyahs

    val progressFraction: Float
        get() = if (totalAyahs <= 0) 0f else {
            (downloadedAyahs.toFloat() / totalAyahs.toFloat()).coerceIn(0f, 1f)
        }
}
