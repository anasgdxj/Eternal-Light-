package com.example

import com.example.data.local.UserPreferencesState
import androidx.compose.ui.geometry.Offset
import com.example.analytics.NoorTelemetry
import com.example.data.local.AthkarOverlayStylesCatalog
import com.example.data.local.CuratedAsmaAllahCatalog
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.CuratedKhatmahCatalog
import com.example.data.local.CuratedQuranData
import com.example.data.local.QuranEncTafsirRepository
import com.example.ui.theme.NoorUiFont
import com.example.domain.engine.HijriLunarEngine
import com.example.domain.engine.LocationFixPolicy
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.engine.QuranSearchHelper
import com.example.data.local.CustomPushReminderCodec
import com.example.domain.model.CustomPushReminder
import com.example.domain.model.OverlayCategory
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.model.ReminderTargetDestination
import com.example.domain.model.ScheduledReminderConfig
import com.example.domain.notifications.ReminderScheduler
import com.example.data.update.AppUpdateChecker
import com.example.data.update.UpdateCheckResult
import com.example.ui.components.SacredParticlePhysics
import com.example.ui.components.TouchSparkParticle
import com.example.widget.NoorWidgetHelpers
import com.example.widget.SmartAdhkarPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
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

  @Test
  fun `app update parser detects newer release, enforces minimumVersionCode, and rejects untrusted manifests`() {
    val validSha = "a".repeat(64)
    val newerManifest = """
      {
        "appName": "أَنْسَقُور",
        "packageName": "com.aistudio.nooralabad.qmrkzt",
        "versionName": "1.2.0",
        "versionCode": 14,
        "releaseTag": "v1.2.0-14",
        "publishedAt": "2026-12-07T00:00:00Z",
        "releaseNotes": "تحسينات الإعدادات\nونظام التحديث",
        "downloadUrl": "https://noor-alabad.pages.dev/downloads/app-release.apk",
        "sha256": "$validSha",
        "sizeBytes": 12345678,
        "minimumVersionCode": 13,
        "forceUpdate": false
      }
    """.trimIndent()

    val available = AppUpdateChecker.parseManifestJson(
      jsonText = newerManifest,
      currentVersionName = "1.1.8",
      currentVersionCode = 12
    ) as UpdateCheckResult.Available
    assertEquals("1.2.0", available.versionName)
    assertEquals(14, available.versionCode)
    assertEquals(13, available.minimumVersionCode)
    assertTrue(available.forceUpdate)
    assertEquals("v1.2.0-14", available.releaseTag)
    assertTrue(available.releaseNotes.contains("تحسينات الإعدادات"))

    val upToDate = AppUpdateChecker.parseManifestJson(
      jsonText = newerManifest,
      currentVersionName = "1.2.0",
      currentVersionCode = 14
    )
    assertTrue(upToDate is UpdateCheckResult.UpToDate)

    val optionalManifest = newerManifest.replace("\"minimumVersionCode\": 13", "\"minimumVersionCode\": 10")
    val optionalAvailable = AppUpdateChecker.parseManifestJson(
      jsonText = optionalManifest,
      currentVersionName = "1.1.8",
      currentVersionCode = 12
    ) as UpdateCheckResult.Available
    assertFalse(optionalAvailable.forceUpdate)

    val wrongHostManifest = newerManifest.replace("noor-alabad.pages.dev", "evil.example.com")
    assertThrows(IllegalArgumentException::class.java) {
      AppUpdateChecker.parseManifestJson(wrongHostManifest, "1.1.8", 12)
    }

    val wrongPackageManifest = newerManifest.replace("com.aistudio.nooralabad.qmrkzt", "com.other.app")
    assertThrows(IllegalArgumentException::class.java) {
      AppUpdateChecker.parseManifestJson(wrongPackageManifest, "1.1.8", 12)
    }

    val unsafePortManifest = newerManifest.replace(
      "https://noor-alabad.pages.dev/downloads/app-release.apk",
      "https://noor-alabad.pages.dev:8443/downloads/app-release.apk"
    )
    assertThrows(IllegalArgumentException::class.java) {
      AppUpdateChecker.parseManifestJson(unsafePortManifest, "1.1.8", 12)
    }

    val userInfoManifest = newerManifest.replace(
      "https://noor-alabad.pages.dev/",
      "https://attacker@noor-alabad.pages.dev/"
    )
    assertThrows(IllegalArgumentException::class.java) {
      AppUpdateChecker.parseManifestJson(userInfoManifest, "1.1.8", 12)
    }

    val overflowVersionManifest = newerManifest.replace(
      "\"versionCode\": 14",
      "\"versionCode\": 2147483648"
    )
    assertThrows(IllegalArgumentException::class.java) {
      AppUpdateChecker.parseManifestJson(overflowVersionManifest, "1.1.8", 12)
    }
  }

  @Test
  fun `app update cache reuses sha256 verified apk and cleans stale update artifacts`() {
    val cacheRoot = Files.createTempDirectory("noor_update_test").toFile()
    try {
      val updatesDir = File(cacheRoot, "updates").apply { mkdirs() }
      val payload = "signed-apk-bytes-v14".toByteArray()
      val sha256 = MessageDigest.getInstance("SHA-256")
        .digest(payload)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }

      val validApk = File(updatesDir, "noor-alabad-14.apk").apply { writeBytes(payload) }
      val oldApk = File(updatesDir, "noor-alabad-13.apk").apply { writeText("stale") }
      val stalePart = File(updatesDir, "noor-alabad-14.apk.part").apply { writeText("partial") }

      val update = UpdateCheckResult.Available(
        versionName = "1.2.0",
        versionCode = 14,
        downloadUrl = "https://noor-alabad.pages.dev/downloads/app-release.apk",
        releaseNotes = "تحديث",
        sha256 = sha256,
        sizeBytes = payload.size.toLong(),
        forceUpdate = false
      )

      val found = AppUpdateChecker.findCachedVerifiedApk(update, cacheRoot)
      assertEquals(validApk.absolutePath, found?.absolutePath)
      assertFalse(oldApk.exists())
      assertFalse(stalePart.exists())

      // Corrupt the cached APK and confirm verification rejects and deletes it
      validApk.writeText("tampered-apk-bytes!!")
      assertNull(AppUpdateChecker.findCachedVerifiedApk(update, cacheRoot))
      assertFalse(validApk.exists())
    } finally {
      cacheRoot.deleteRecursively()
    }
  }

  @Test
  fun `prayer offset trigger and custom push notifications encode cleanly`() {
    val tz = TimeZone.getTimeZone("UTC")
    val beforeFajr = Calendar.getInstance(tz).apply {
      clear()
      set(2026, Calendar.DECEMBER, 7, 4, 30, 0)
    }
    // Today Fajr 05:00 with 15-min before offset -> 04:45 today
    val todayTrigger = ReminderScheduler.computeNextPrayerTriggerMillis(
      todayHour24 = 5,
      todayMinute = 0,
      tomorrowHour24 = 5,
      tomorrowMinute = 1,
      offsetMinutesBefore = 15,
      nowMillis = beforeFajr.timeInMillis,
      timeZone = tz
    )
    val todayCal = Calendar.getInstance(tz).apply { timeInMillis = todayTrigger }
    assertEquals(7, todayCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(4, todayCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(45, todayCal.get(Calendar.MINUTE))

    // At 04:50, 04:45 already passed -> rolls over to tomorrow's Fajr 05:01 - 15m = 04:46
    val afterOffset = Calendar.getInstance(tz).apply {
      clear()
      set(2026, Calendar.DECEMBER, 7, 4, 50, 0)
    }
    val tomorrowTrigger = ReminderScheduler.computeNextPrayerTriggerMillis(
      todayHour24 = 5,
      todayMinute = 0,
      tomorrowHour24 = 5,
      tomorrowMinute = 1,
      offsetMinutesBefore = 15,
      nowMillis = afterOffset.timeInMillis,
      timeZone = tz
    )
    val tomorrowCal = Calendar.getInstance(tz).apply { timeInMillis = tomorrowTrigger }
    assertEquals(8, tomorrowCal.get(Calendar.DAY_OF_MONTH))
    assertEquals(4, tomorrowCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(46, tomorrowCal.get(Calendar.MINUTE))

    val customConfig = ScheduledReminderConfig(
      kind = ReminderKind.MORNING_ADHKAR,
      enabled = true,
      hour24 = 5,
      minute = 30,
      customMessage = "قراءة آية الكرسي والمعوذات"
    )
    val (_, resolvedBody) = ReminderScheduler.resolveCustomReminderCopy(customConfig)
    assertEquals("قراءة آية الكرسي والمعوذات", resolvedBody)

    val blankConfig = customConfig.copy(customMessage = "   ")
    val (_, defaultBody) = ReminderScheduler.resolveCustomReminderCopy(blankConfig)
    assertTrue(defaultBody.isNotBlank())

    val items = listOf(
      CustomPushReminder(
        id = "duha-1",
        titleArabic = "صلاة الضحى",
        bodyArabic = "ركعتان | ألا لا تغفل عنهما\nفي وقت الإشراق",
        hour24 = 8,
        minute = 15,
        enabled = true,
        targetRoute = ReminderTargetDestination.PRAYER.route
      ),
      CustomPushReminder(
        id = "mulk-2",
        titleArabic = "سورة الملك",
        bodyArabic = "الورد المسائي قبل النوم",
        hour24 = 22,
        minute = 0,
        enabled = false,
        targetRoute = ReminderTargetDestination.QURAN.route
      )
    )
    val encoded = CustomPushReminderCodec.encode(items)
    val decoded = CustomPushReminderCodec.decode(encoded)
    assertEquals(items, decoded)

    val state = ReminderSettingsState(
      morningAdhkarEnabled = true,
      enabledAutoPrayers = setOf(PrayerKey.FAJR),
      customPushReminders = items
    )
    assertEquals(3, state.activeCount)
  }

  @Test
  fun `tafsir bounded reader rejects oversized payloads and preserves utf8`() {
    val arabicSample = "التفسير الميسر للآية الكريمة"
    val loaded = QuranEncTafsirRepository.readBoundedUtf8(
      input = arabicSample.byteInputStream(Charsets.UTF_8),
      maxChars = 128
    )
    assertEquals(arabicSample, loaded)

    val oversized = "أ".repeat(64)
    assertThrows(java.io.IOException::class.java) {
      QuranEncTafsirRepository.readBoundedUtf8(
        input = oversized.byteInputStream(Charsets.UTF_8),
        maxChars = 32
      )
    }
  }

  @Test
  fun `telemetry is opt-in by default and route mapping handles all destinations`() {
    assertFalse(UserPreferencesState().telemetryEnabled)
    assertEquals("home", NoorTelemetry.routeToFeature("portal"))
    assertEquals("adhkar", NoorTelemetry.routeToFeature("adhkar_morning"))
    assertEquals("adhkar", NoorTelemetry.routeToFeature("adhkar_evening"))
    assertEquals("smart_tv", NoorTelemetry.routeToFeature("tv"))
    assertEquals("settings", NoorTelemetry.routeToFeature("settings"))
    assertEquals("quran", NoorTelemetry.routeToFeature("quran_juz"))
    assertEquals("quran", NoorTelemetry.routeToFeature("quran_recitations"))
    assertEquals("quran", NoorTelemetry.routeToFeature("quran_favorites"))
    assertEquals("quran", NoorTelemetry.routeToFeature("quran_resume"))
    assertEquals("adhkar", NoorTelemetry.routeToFeature("adhkar_prayer"))
    assertEquals("adhkar", NoorTelemetry.routeToFeature("adhkar_sleep"))
    assertEquals("adhkar", NoorTelemetry.routeToFeature("adhkar_dua"))
    assertEquals("other", NoorTelemetry.routeToFeature("unknown_route"))

    assertEquals(1 to 1, QuranSearchHelper.juzStartLocation(1))
    assertEquals(18 to 75, QuranSearchHelper.juzStartLocation(16))
    assertEquals(78 to 1, QuranSearchHelper.juzStartLocation(30))

    assertEquals(NoorUiFont.CAIRO, NoorUiFont.fromId(null))
    assertEquals(NoorUiFont.TAJAWAL, NoorUiFont.fromId("tajawal"))
    assertEquals(NoorUiFont.ALMARAI, NoorUiFont.fromId("almarai"))
    assertEquals(NoorUiFont.IBM_PLEX, NoorUiFont.fromId("ibm_plex"))
  }

  @Test
  fun `widget helpers resolve countdown, qibla cardinal, smart adhkar periods, and khatmah stats`() {
    assertEquals(5_130_000L, NoorWidgetHelpers.parseCountdownMillis("01:25:30"))
    assertEquals(0L, NoorWidgetHelpers.parseCountdownMillis("invalid"))

    assertEquals("0° شمال", NoorWidgetHelpers.formatQiblaCardinalArabic(0.0))
    assertEquals("245° جنوب غرب", NoorWidgetHelpers.formatQiblaCardinalArabic(245.2))

    assertEquals(SmartAdhkarPeriod.MORNING, NoorWidgetHelpers.resolveSmartAdhkarPeriod(6))
    assertEquals(SmartAdhkarPeriod.PRAYER, NoorWidgetHelpers.resolveSmartAdhkarPeriod(13))
    assertEquals(SmartAdhkarPeriod.EVENING, NoorWidgetHelpers.resolveSmartAdhkarPeriod(18))
    assertEquals(SmartAdhkarPeriod.SLEEP, NoorWidgetHelpers.resolveSmartAdhkarPeriod(23))
    assertEquals(SmartAdhkarPeriod.SLEEP, NoorWidgetHelpers.resolveSmartAdhkarPeriod(2))

    val khatmahStats = NoorWidgetHelpers.calculateKhatmahStats(setOf(1, 2, 3, 15, 30, 99))
    assertEquals(5, khatmahStats.completedJuz)
    assertEquals(30, khatmahStats.totalJuz)
    assertEquals(17, khatmahStats.percent)
    assertTrue(NoorWidgetHelpers.resolveTasbihPresets().isNotEmpty())
  }

  @Test
  fun `app icon styles have unique aliases and custom NoorIcons vectors build cleanly`() {
    val styles = com.example.domain.icons.NoorAppIconStyle.entries
    assertEquals(3, styles.size)
    assertEquals(3, styles.map { it.id }.toSet().size)
    assertEquals(3, styles.map { it.aliasClassName }.toSet().size)
    assertEquals(
      com.example.domain.icons.NoorAppIconStyle.MISHKAT_EMERALD,
      styles.first()
    )

    val vectors = listOf(
      com.example.ui.icons.NoorIcons.PortalMihrab,
      com.example.ui.icons.NoorIcons.MushafOpen,
      com.example.ui.icons.NoorIcons.QiblaCompass,
      com.example.ui.icons.NoorIcons.TasbihRosary,
      com.example.ui.icons.NoorIcons.AdhkarSunrise,
      com.example.ui.icons.NoorIcons.FloatingIsle,
      com.example.ui.icons.NoorIcons.LunarCrescent,
      com.example.ui.icons.NoorIcons.AsmaStar,
      com.example.ui.icons.NoorIcons.KhatmahOrbit,
      com.example.ui.icons.NoorIcons.MihrabSanctuary,
      com.example.ui.icons.NoorIcons.KnowledgeLantern,
      com.example.ui.icons.NoorIcons.JournalQuill,
      com.example.ui.icons.NoorIcons.IslamicRosetteSettings
    )
    assertEquals(13, vectors.map { it.name }.toSet().size)
  }

}

