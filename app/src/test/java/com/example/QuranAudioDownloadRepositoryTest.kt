package com.example

import com.example.data.local.isValidMp3File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuranAudioDownloadRepositoryTest {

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
