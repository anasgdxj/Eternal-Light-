package com.example

import com.example.data.local.CuratedIslamicRepository
import com.example.domain.model.DhikrCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedAdhkarRepositoryTest {

    @Test
    fun `adhkar collection contains dedicated morning and evening entries`() {
        val presets = CuratedIslamicRepository.dhikrPresets

        assertTrue("The collection should contain more than twenty curated adhkar", presets.size > 20)
        assertTrue("Morning and evening sections should each contain a useful reading list", CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.MORNING).size >= 12)
        assertTrue(CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.EVENING).size >= 12)
        assertTrue(presets.any { it.id == "three_quls_morning_evening" && it.defaultTarget == 3 })
        assertTrue(presets.any { it.id == "allahumma_afini_fi_badani" && it.sourceArabic.contains("٥٠٩٠") })
        assertTrue(presets.any { it.category == DhikrCategory.MORNING })
        assertTrue(presets.any { it.category == DhikrCategory.EVENING })
        assertTrue(presets.any { it.id == "sayyid_al_istighfar" && it.sourceArabic.contains("٦٣٠٦") })
        assertTrue(presets.any { it.id == "bismillah_ladhi_la_yadurru" && it.defaultTarget == 3 })
        assertEquals(presets.size, presets.map { it.id }.distinct().size)
    }

    @Test
    fun `category filters keep morning evening shared adhkar out of tasbih and istighfar`() {
        val morning = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.MORNING)
        val evening = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.EVENING)
        val tasbih = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.TASBIH)
        val istighfar = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.ISTIGHFAR)

        assertTrue(morning.isNotEmpty())
        assertTrue(morning.all { it.category == DhikrCategory.MORNING || it.category == DhikrCategory.MORNING_EVENING })
        assertTrue(evening.isNotEmpty())
        assertTrue(evening.all { it.category == DhikrCategory.EVENING || it.category == DhikrCategory.MORNING_EVENING })
        assertTrue(tasbih.isNotEmpty())
        assertTrue(tasbih.all { it.category == DhikrCategory.TASBIH })
        assertTrue(istighfar.isNotEmpty())
        assertTrue(istighfar.all { it.category == DhikrCategory.ISTIGHFAR })
        assertFalse(tasbih.any { it.category == DhikrCategory.MORNING_EVENING })
        assertFalse(istighfar.any { it.category == DhikrCategory.MORNING_EVENING })
    }

    @Test
    fun `floating overlay source list has a broad variety of remembrance categories`() {
        val categories = CuratedIslamicRepository.dhikrPresets.map { it.category }.toSet()

        assertTrue(categories.contains(DhikrCategory.TASBIH))
        assertTrue(categories.contains(DhikrCategory.MORNING))
        assertTrue(categories.contains(DhikrCategory.EVENING))
        assertTrue(categories.contains(DhikrCategory.ISTIGHFAR))
    }
}
