package com.example

import com.example.data.local.CuratedIslamicRepository
import com.example.domain.model.DhikrCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedAdhkarRepositoryTest {

    @Test
    fun `adhkar collection contains dedicated morning and evening entries`() {
        val presets = CuratedIslamicRepository.dhikrPresets

        assertTrue("The collection should contain more than twenty curated adhkar", presets.size > 20)
        assertTrue(presets.any { it.category == DhikrCategory.MORNING })
        assertTrue(presets.any { it.category == DhikrCategory.EVENING })
        assertTrue(presets.any { it.id == "sayyid_al_istighfar" && it.sourceArabic.contains("٦٣٠٦") })
        assertTrue(presets.any { it.id == "bismillah_ladhi_la_yadurru" && it.defaultTarget == 3 })
        assertEquals(presets.size, presets.map { it.id }.distinct().size)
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
