package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhikrAtomicCounterTest {

    @Test
    fun `overlapping taps are all persisted exactly once`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = PreferencesManager(context)

        val initialLifetime = manager.preferencesFlow.first().dhikrLifetimeCount
        manager.updateDhikrState(currentCount = 0, targetCount = 10000)

        coroutineScope {
            (1..40).map {
                async(Dispatchers.Default) {
                    manager.incrementDhikrAtomically()
                }
            }.awaitAll()
        }

        val actual = manager.preferencesFlow.first()
        assertEquals(40, actual.dhikrCurrentCount)
        assertEquals(initialLifetime + 40, actual.dhikrLifetimeCount)
    }

    @Test
    fun `target is reported once and counter wraps to one on the next tap`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = PreferencesManager(context)
        manager.updateDhikrState(currentCount = 32, targetCount = 33)

        assertTrue(manager.incrementDhikrAtomically())
        assertEquals(33, manager.preferencesFlow.first().dhikrCurrentCount)

        assertFalse(manager.incrementDhikrAtomically())
        assertEquals(1, manager.preferencesFlow.first().dhikrCurrentCount)
    }
}
