package com.example

import com.example.data.local.isTrustedEveryAyahEndpoint
import com.example.data.local.isValidMp3File
import com.example.domain.model.Reciter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URL

class QuranAudioDownloadRepositoryTest {

    @Test
    fun acceptsOnlyTheExpectedHttpsEveryAyahAudioPath() {
        val reciter = Reciter(
            id = "test-reciter",
            nameArabic = "قارئ تجريبي",
            styleArabic = "مرتل",
            sourceAttributionArabic = "EveryAyah",
            everyAyahFolder = "Abdul_Basit_Murattal_64kbps"
        )

        assertTrue(
            isTrustedEveryAyahEndpoint(
                URL("https://everyayah.com/data/Abdul_Basit_Murattal_64kbps/001001.mp3"),
                reciter
            )
        )
        assertFalse(
            isTrustedEveryAyahEndpoint(
                URL("http://everyayah.com/data/Abdul_Basit_Murattal_64kbps/001001.mp3"),
                reciter
            )
        )
        assertFalse(
            isTrustedEveryAyahEndpoint(
                URL("https://everyayah.example/data/Abdul_Basit_Murattal_64kbps/001001.mp3"),
                reciter
            )
        )
        assertFalse(
            isTrustedEveryAyahEndpoint(
                URL("https://everyayah.com:8443/data/Abdul_Basit_Murattal_64kbps/001001.mp3"),
                reciter
            )
        )
        assertFalse(
            isTrustedEveryAyahEndpoint(
                URL("https://everyayah.com/data/Other_Reciter/001001.mp3"),
                reciter
            )
        )
        assertFalse(
            isTrustedEveryAyahEndpoint(
                URL("https://everyayah.com/data/Abdul_Basit_Murattal_64kbps/001001.mp3?redirect=1"),
                reciter
            )
        )
        assertFalse(
            isTrustedEveryAyahEndpoint(
                URL("https://user@everyayah.com/data/Abdul_Basit_Murattal_64kbps/001001.mp3"),
                reciter
            )
        )
    }

    @Test
    fun rejectsReciterFolderPathTraversal() {
        val reciter = Reciter(
            id = "unsafe",
            nameArabic = "غير صالح",
            styleArabic = "—",
            sourceAttributionArabic = "—",
            everyAyahFolder = "../other-host"
        )
        try {
            reciter.ayahAudioUrl(1, 1)
            throw AssertionError("Expected an invalid folder to be rejected.")
        } catch (_: IllegalArgumentException) {
            // Expected: source folder must be a single safe path segment.
        }
    }

    @Test
    fun acceptsMp3FilesWithAnId3Header() {
        val file = temporaryAudioFile()
        val bytes = ByteArray(2_048)
        bytes[0] = 0x49
        bytes[1] = 0x44
        bytes[2] = 0x33
        file.writeBytes(bytes)

        assertTrue(isValidMp3File(file))
        file.delete()
    }

    @Test
    fun acceptsMp3FilesWithAnMpegFrameHeader() {
        val file = temporaryAudioFile()
        val bytes = ByteArray(2_048)
        bytes[0] = 0xFF.toByte()
        bytes[1] = 0xFB.toByte()
        file.writeBytes(bytes)

        assertTrue(isValidMp3File(file))
        file.delete()
    }

    @Test
    fun rejectsHtmlErrorPagesMasqueradingAsAudio() {
        val file = temporaryAudioFile()
        file.writeBytes(ByteArray(2_048) { 0x41 })

        assertFalse(isValidMp3File(file))
        file.delete()
    }

    @Test
    fun rejectsTruncatedAudioFiles() {
        val file = temporaryAudioFile()
        file.writeBytes(byteArrayOf(0x49, 0x44, 0x33))

        assertFalse(isValidMp3File(file))
        file.delete()
    }

    private fun temporaryAudioFile(): File =
        File.createTempFile("noor-audio-test-", ".mp3")
}
