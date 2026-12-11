package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.PrayerCalculationMethod
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Noor Al Abad`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val arabicConfiguration = Configuration(context.resources.configuration).apply {
      setLocale(Locale.forLanguageTag("ar"))
    }
    val arabicContext = context.createConfigurationContext(arabicConfiguration)
    val appName = arabicContext.getString(R.string.app_name)
    assertEquals("نُور الأَبَد", appName)
  }

  @Test
  fun `prayer schedule computes ordered times and valid qibla bearing`() {
    val riyadh = CuratedIslamicRepository.cities.first { it.id == "riyadh" }
    val schedule = PrayerTimeCalculator.computeSchedule(
      city = riyadh,
      method = PrayerCalculationMethod.UMM_AL_QURA,
      isFromGps = false
    )
    assertEquals(6, schedule.entries.size)
    // Riyadh is east-northeast of Makkah, so Qibla bearing is roughly 244 deg (SW)
    assertTrue(schedule.qiblaBearingDegrees in 230.0..260.0)
    // Verify chronological ordering of prayer minutes
    val minutes = schedule.entries.map { it.hour24 * 60 + it.minute }
    assertTrue(minutes.zipWithNext().all { (a, b) -> a < b })
  }
}
