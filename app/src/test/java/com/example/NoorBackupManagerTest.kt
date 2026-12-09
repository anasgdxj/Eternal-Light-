package com.example

import com.example.data.backup.NoorBackupManager
import com.example.data.local.JournalEntryEntity
import com.example.data.local.UserPreferencesState
import com.example.domain.model.ReflectionMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoorBackupManagerTest {

    @Test
    fun `encode and decode backup json round trips preferences and journal entries`() {
        val prefs = UserPreferencesState(
            lastReadSurahId = 18,
            lastReadAyahNumber = 10,
            quranFontSizeSp = 28f,
            quranContinuousMushafMode = true,
            quranSepiaMode = true,
            bookmarkedAyahKeys = setOf("18:10", "2:255"),
            favoriteSurahIds = setOf(1, 18, 36),
            favoriteAsmaIds = setOf(1, 2, 99),
            selectedDhikrId = "istighfar",
            dhikrLifetimeCount = 420,
            khatmahTargetDays = 15,
            completedKhatmahJuz = setOf(1, 2, 16)
        )
        val journal = listOf(
            JournalEntryEntity(
                id = 5L,
                title = "تدبر سورة الكهف",
                body = "ربنا آتنا من لدنك رحمة وهيئ لنا من أمرنا رشدا",
                moodKey = ReflectionMood.SERENITY.name,
                hijriDate = "14 رمضان 1447",
                createdAtMillis = 1_760_000_000_000L
            )
        )

        val json = NoorBackupManager.encodeToJson(
            prefs = prefs,
            journalEntries = journal,
            exportedAtMillis = 1_760_001_000_000L
        )
        val decoded = NoorBackupManager.decodeFromJson(json).getOrThrow()

        assertEquals(NoorBackupManager.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(1_760_001_000_000L, decoded.exportedAtMillis)
        assertEquals(18, decoded.lastReadSurahId)
        assertEquals(10, decoded.lastReadAyahNumber)
        assertEquals(28f, decoded.quranFontSizeSp)
        assertTrue(decoded.quranContinuousMushafMode)
        assertTrue(decoded.quranSepiaMode)
        assertEquals(setOf("18:10", "2:255"), decoded.bookmarkedAyahKeys)
        assertEquals(setOf(1, 18, 36), decoded.favoriteSurahIds)
        assertEquals(setOf(1, 2, 99), decoded.favoriteAsmaIds)
        assertEquals("istighfar", decoded.selectedDhikrId)
        assertEquals(420, decoded.dhikrLifetimeCount)
        assertEquals(15, decoded.khatmahTargetDays)
        assertEquals(setOf(1, 2, 16), decoded.completedKhatmahJuz)
        assertEquals(1, decoded.journalEntries.size)
        assertEquals("تدبر سورة الكهف", decoded.journalEntries.first().title)
        assertEquals(ReflectionMood.SERENITY.name, decoded.journalEntries.first().moodKey)
    }

    @Test
    fun `decode backup json rejects invalid app signature and sanitizes out of range fields`() {
        val foreignResult = NoorBackupManager.decodeFromJson("""{"app":"OtherApp","schemaVersion":1}""")
        assertTrue(foreignResult.isFailure)

        val noisyJson = """
            {
              "app": "NoorAlAbad",
              "lastReadSurahId": 999,
              "lastReadAyahNumber": 0,
              "quranFontSizeSp": 90,
              "khatmahTargetDays": 2,
              "dhikrLifetimeCount": -12,
              "bookmarkedAyahKeys": ["18:10", "999:1", "bad"],
              "favoriteSurahIds": [0, 2, 115],
              "favoriteAsmaIds": [0, 7, 120],
              "completedKhatmahJuz": [0, 15, 31],
              "journalEntries": [
                {"title": "", "body": "   ", "moodKey": "PEACE"},
                {"title": "", "body": "الحمد لله دائما", "moodKey": "UNKNOWN_MOOD", "hijriDate": "1 شوال"}
              ]
            }
        """.trimIndent()

        val decoded = NoorBackupManager.decodeFromJson(noisyJson).getOrThrow()
        assertEquals(114, decoded.lastReadSurahId)
        assertEquals(1, decoded.lastReadAyahNumber)
        assertEquals(36f, decoded.quranFontSizeSp)
        assertEquals(7, decoded.khatmahTargetDays)
        assertEquals(0, decoded.dhikrLifetimeCount)
        assertEquals(setOf("18:10"), decoded.bookmarkedAyahKeys)
        assertEquals(setOf(2), decoded.favoriteSurahIds)
        assertEquals(setOf(7), decoded.favoriteAsmaIds)
        assertEquals(setOf(15), decoded.completedKhatmahJuz)
        assertEquals(1, decoded.journalEntries.size)
        assertEquals("خاطرة مستعادة", decoded.journalEntries.first().title)
        assertEquals(ReflectionMood.CONTEMPLATION.name, decoded.journalEntries.first().moodKey)
    }

    @Test
    fun `decode rejects duplicate keys unsupported versions and nested payloads`() {
        val duplicateKeys = NoorBackupManager.decodeFromJson(
            """{"app":"NoorAlAbad","app":"Other","schemaVersion":1}"""
        )
        assertTrue(duplicateKeys.isFailure)

        val unsupportedVersion = NoorBackupManager.decodeFromJson(
            """{"app":"NoorAlAbad","schemaVersion":2}"""
        )
        assertTrue(unsupportedVersion.isFailure)

        val deeplyNested = """{"app":"NoorAlAbad","schemaVersion":1,"journalEntries":[${"[".repeat(70)}0${"]".repeat(70)}]}"""
        assertTrue(NoorBackupManager.decodeFromJson(deeplyNested).isFailure)
    }

    @Test
    fun `decode rejects oversized journal content`() {
        val oversizedBody = "ذ".repeat(20_001)
        val json = """{"app":"NoorAlAbad","schemaVersion":1,"journalEntries":[{"body":"$oversizedBody"}]}"""
        assertTrue(NoorBackupManager.decodeFromJson(json).isFailure)
    }
}
