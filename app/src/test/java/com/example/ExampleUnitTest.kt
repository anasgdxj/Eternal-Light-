package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.local.AthkarOverlayStylesCatalog
import com.example.data.local.CuratedAsmaAllahCatalog
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.CuratedKhatmahCatalog
import com.example.data.local.CuratedQuranData
import com.example.domain.engine.HijriLunarEngine
import com.example.domain.engine.LocationFixPolicy
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.OverlayCategory
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.ReminderSettingsState
import com.example.domain.notifications.ReminderScheduler
import com.example.ui.components.SacredParticlePhysics
import com.example.ui.components.TouchSparkParticle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {

  @Test
  fun `prayer schedule computes ordered times and valid qibla bearing`() {
    val riyadh = CuratedIslamicRepository.cities.first { it.id == "riyadh" }
    val schedule = PrayerTimeCalculator.computeSchedule(
      city = riyadh,
      method = PrayerCalculationMethod.UMM_AL_QURA,
      isFromGps = false
    )
    assertEquals(6, schedule.entries.size)
    assertTrue(schedule.qiblaBearingDegrees in 230.0..260.0)
    val minutes = schedule.entries.map { it.hour24 * 60 + it.minute }
    assertTrue(minutes.zipWithNext().all { (a, b) -> a < b })
  }

  @Test
  fun `curated knowledge entries and reciters retain explicit source attribution`() {
    assertTrue(CuratedIslamicRepository.knowledgeEntries.isNotEmpty())
    assertTrue(CuratedIslamicRepository.knowledgeEntries.all { it.sourceArabic.isNotBlank() })
    assertTrue(CuratedQuranData.reciters.size >= 7)
    assertTrue(CuratedQuranData.reciters.all { it.sourceAttributionArabic.contains("EveryAyah") })
  }

  @Test
  fun `reminder trigger rolls over to next day when target time already passed`() {
    val tz = TimeZone.getTimeZone("UTC")
    val nowCal = Calendar.getInstance(tz).apply {
      set(2026, Calendar.DECEMBER, 5, 14, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val nextTrigger = ReminderScheduler.computeNextTriggerMillis(
      hour24 = 6,
      minute = 30,
      nowMillis = nowCal.timeInMillis,
      timeZone = tz
    )
    val resultCal = Calendar.getInstance(tz).apply { timeInMillis = nextTrigger }
    assertEquals(6, resultCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(6, resultCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(30, resultCal.get(Calendar.MINUTE))

    val state = ReminderSettingsState(
      morningAdhkarEnabled = true,
      enabledAutoPrayers = setOf(PrayerKey.FAJR, PrayerKey.MAGHRIB)
    )
    assertEquals(3, state.activeCount)
  }

  @Test
  fun `athkar overlay styles catalog contains 30 unique styles across 5 categories`() {
    val styles = AthkarOverlayStylesCatalog.allStyles
    assertEquals(30, styles.size)
    assertEquals((1..30).toList(), styles.map { it.id })
    assertEquals(OverlayCategory.entries.toSet(), styles.map { it.category }.toSet())
    assertTrue(styles.all { it.nameAr.isNotBlank() && it.descriptionAr.isNotBlank() })
    assertEquals(15, AthkarOverlayStylesCatalog.byId(15).id)
    assertEquals(1, AthkarOverlayStylesCatalog.byId(999).id)
  }

  @Test
  fun `sacred particle physics steps smoothly within bounds and expires touch sparks`() {
    val particles = SacredParticlePhysics.createInitialField(count = 40, seed = 99)
    assertEquals(40, particles.size)
    assertEquals(setOf(0, 1, 2), particles.map { it.depthLayer }.toSet())

    val sparks = mutableListOf<TouchSparkParticle>()
    SacredParticlePhysics.spawnTouchSparks(sparks, Offset(0.5f, 0.5f), count = 8, seed = 123L)
    assertEquals(8, sparks.size)

    repeat(60) { idx ->
      SacredParticlePhysics.stepField(
        particles = particles,
        sparks = sparks,
        dtSeconds = 0.03f,
        elapsedSeconds = idx * 0.03f,
        pointerNormalized = Offset(0.5f, 0.5f),
        isPointerActive = true
      )
    }

    assertTrue(particles.all { it.x in -0.05f..1.05f && it.y in -0.06f..1.06f })
    assertTrue(sparks.isEmpty())
  }

  @Test
  fun `curated reciters generate valid external mp3 urls and cover extended speed presets`() {
    val reciters = CuratedQuranData.reciters
    assertTrue(reciters.size >= 7)
    reciters.forEach { reciter ->
      val url = reciter.ayahAudioUrl(surahId = 1, ayahNumber = 5)
      assertTrue(url.startsWith("https://everyayah.com/data/"))
      assertTrue(url.endsWith("/001005.mp3"))
    }
    assertEquals(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f), com.example.ui.components.QuranPlaybackSpeedOptions)
    assertEquals("٠.٥×", com.example.ui.components.formatQuranSpeedLabel(0.5f))
    assertEquals("٢.٠×", com.example.ui.components.formatQuranSpeedLabel(2.0f))
  }

  @Test
  fun `khatmah catalog covers 30 ajza and computes daily pages accurately`() {
    val ajza = CuratedKhatmahCatalog.ajza
    assertEquals(30, ajza.size)
    assertEquals((1..30).toList(), ajza.map { it.number })
    assertTrue(ajza.all { it.titleArabic.isNotBlank() && it.startSurahArabic.isNotBlank() })
    assertEquals(604, ajza.sumOf { it.pageCount })
    assertEquals(21, CuratedKhatmahCatalog.calculateDailyPagesRequired(completedJuzNumbers = emptySet(), targetDays = 30))
    assertEquals(19, CuratedKhatmahCatalog.calculateDailyPagesRequired(completedJuzNumbers = setOf(1, 30), targetDays = 30))
    assertEquals(0, CuratedKhatmahCatalog.calculateDailyPagesRequired(completedJuzNumbers = (1..30).toSet(), targetDays = 30))
    assertEquals(21, CuratedKhatmahCatalog.calculateDailyPagesRequired(completedJuzNumbers = setOf(0, 31), targetDays = 30))
  }

  @Test
  fun `hijri lunar engine computes valid phase illumination and highlights white days`() {
    val snapshot = HijriLunarEngine.computeSnapshot()
    assertTrue(snapshot.phaseFraction in 0f..1f)
    assertTrue(snapshot.illuminationPercent in 0..100)
    assertEquals(30, snapshot.monthGrid.size)
    val whiteDays = snapshot.monthGrid.filter { it.isWhiteDay }.map { it.hijriDay }
    assertEquals(listOf(13, 14, 15), whiteDays)
  }

  @Test
  fun `asma allah catalog contains 99 distinct authentic arabic names`() {
    val names = CuratedAsmaAllahCatalog.allNames
    assertEquals(99, names.size)
    assertEquals((1..99).toList(), names.map { it.id })
    assertTrue(names.all { it.nameArabic.isNotBlank() && it.meaningArabic.isNotBlank() && it.evidenceArabic.isNotBlank() && it.duaArabic.isNotBlank() })
  }

  @Test
  fun `quran search helper normalizes uthmani tashkeel, resolves juz, and formats arabic digits`() {
    val uthmaniFatiha = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ"
    val normalizedQuery = QuranSearchHelper.normalizeArabicForSearch("الحمد لله رب العالمين")
    assertTrue(QuranSearchHelper.matchesArabicQuery(uthmaniFatiha, normalizedQuery))
    assertTrue(QuranSearchHelper.matchesArabicQuery("ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", QuranSearchHelper.normalizeArabicForSearch("الرحمن")))
    assertTrue(QuranSearchHelper.matchesArabicQuery("ذَٰلِكَ ٱلْكِتَـٰبُ", QuranSearchHelper.normalizeArabicForSearch("ذلك الكتاب")))
    assertTrue(QuranSearchHelper.matchesArabicQuery("وَيُقِيمُونَ ٱلصَّلَوٰةَ", QuranSearchHelper.normalizeArabicForSearch("الصلاة")))
    assertTrue(QuranSearchHelper.matchesArabicQuery("عَلَىٰ هُدًى", QuranSearchHelper.normalizeArabicForSearch("على هدى")))
    assertTrue(QuranSearchHelper.normalizeArabicForSearch("إِنَّا أَعْطَيْنَاكَ").contains("انا اعطيناك"))

    assertEquals("٢٨٦", QuranSearchHelper.toArabicIndicDigits(286))
    assertEquals(1, QuranSearchHelper.lookupJuzForAyah(surahId = 2, ayahNumber = 141))
    assertEquals(2, QuranSearchHelper.lookupJuzForAyah(surahId = 2, ayahNumber = 142))
    assertEquals(30, QuranSearchHelper.lookupJuzForAyah(surahId = 78, ayahNumber = 1))
    assertEquals(78..114, QuranSearchHelper.surahRangeForJuz(30))
  }
  @Test
  fun `location fix policy accepts only valid recent coordinates`() {
    val now = 1_800_000_000_000L

    assertTrue(
      LocationFixPolicy.isAcceptable(
        latitude = 41.0082,
        longitude = 28.9784,
        fixTimeMillis = now - 30_000L,
        nowMillis = now
      )
    )
    assertTrue(
      !LocationFixPolicy.isAcceptable(
        latitude = 41.0082,
        longitude = 28.9784,
        fixTimeMillis = now - LocationFixPolicy.MAX_CACHED_LOCATION_AGE_MILLIS - 1L,
        nowMillis = now
      )
    )
    assertTrue(
      !LocationFixPolicy.isAcceptable(
        latitude = 41.0082,
        longitude = 28.9784,
        fixTimeMillis = now + 1L,
        nowMillis = now
      )
    )
    assertTrue(
      !LocationFixPolicy.isAcceptable(
        latitude = 91.0,
        longitude = 28.9784,
        fixTimeMillis = now,
        nowMillis = now
      )
    )
    assertTrue(
      !LocationFixPolicy.isAcceptable(
        latitude = Double.NaN,
        longitude = 28.9784,
        fixTimeMillis = now,
        nowMillis = now
      )
    )
    assertTrue(
      !LocationFixPolicy.isAcceptable(
        latitude = 41.0082,
        longitude = null,
        fixTimeMillis = now,
        nowMillis = now
      )
    )
  }

}
