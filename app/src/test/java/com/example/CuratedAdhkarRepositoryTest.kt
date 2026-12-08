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

    @Test
    fun `floating island rotates only short single line adhkar`() {
        val presets = CuratedIslamicRepository.floatingOverlayDhikrPresets

        assertTrue("Floating island should have a useful variety of short adhkar", presets.size >= 18)
        assertTrue(
            presets.all { preset ->
                val visibleText = preset.textArabic
                    .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
                    .filterNot { it.isWhitespace() }
                visibleText.codePointCount(0, visibleText.length) <=
                    CuratedIslamicRepository.FLOATING_OVERLAY_MAX_VISIBLE_CHARACTERS &&
                    '\n' !in preset.textArabic &&
                    '\r' !in preset.textArabic
            }
        )
        assertFalse(presets.any { it.id == "sayyid_al_istighfar" })
        assertFalse(presets.any { it.id == "asbahna_wa_asbahal_mulku" })
        assertFalse(presets.any { it.id == "amsayna_wa_amsal_mulku" })
        assertFalse(presets.any { it.id == "three_quls_morning_evening" })
        assertFalse(presets.any { it.id == "hasbunallah" })
        assertFalse(presets.any { it.id == "hasbi_allah_7" })
        assertTrue(presets.any { it.category == DhikrCategory.TASBIH })
        assertTrue(presets.any { it.category == DhikrCategory.MORNING_EVENING })
        assertTrue(presets.any { it.category == DhikrCategory.EVENING })
        assertTrue(presets.any { it.category == DhikrCategory.ISTIGHFAR })
        assertTrue(presets.any { it.category == DhikrCategory.DUA })
        assertEquals(presets.size, presets.map { it.id }.distinct().size)
    }

    @Test
    fun `new short supplications retain their hadith references and occasions`() {
        val presets = CuratedIslamicRepository.dhikrPresets.associateBy { it.id }

        assertEquals("سنن أبي داود (١٥٢٢)؛ صحيح الألباني", presets["allahumma_ainni_ala_dhikrika"]?.sourceArabic)
        assertTrue(presets["allahumma_ainni_ala_dhikrika"]?.virtueArabic?.contains("دبر كل صلاة") == true)
        assertEquals("صحيح مسلم (٢٧٢١)", presets["allahumma_inni_asaluka_alhuda"]?.sourceArabic)
        assertEquals("جامع الترمذي (٣٥٠٥)؛ صحيح", presets["dua_dhun_nun"]?.sourceArabic)
        assertEquals("سنن أبي داود (١٥١٦)؛ صحيح الألباني", presets["rabbi_ighfir_li_wa_tub_alayya"]?.sourceArabic)
        assertTrue(presets["allahumma_ainni_ala_dhikrika"]?.category == DhikrCategory.DUA)
        assertTrue(presets["allahumma_inni_asaluka_alhuda"]?.category == DhikrCategory.DUA)
        assertTrue(presets["dua_dhun_nun"]?.category == DhikrCategory.DUA)
    }

    @Test
    fun `expanded prayer, sleep, and dua categories contain authentic entries`() {
        val prayer = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.PRAYER)
        val sleep = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.SLEEP)
        val dua = CuratedIslamicRepository.dhikrPresetsForCategory(DhikrCategory.DUA)

        assertTrue(prayer.size >= 4)
        assertTrue(prayer.all { it.category == DhikrCategory.PRAYER && it.sourceArabic.isNotBlank() })
        assertTrue(sleep.size >= 5)
        assertTrue(sleep.all { it.category == DhikrCategory.SLEEP && it.sourceArabic.isNotBlank() })
        assertTrue(dua.size >= 6)
        assertTrue(dua.any { it.id == "dua_rabbana_atina" })
    }

}
