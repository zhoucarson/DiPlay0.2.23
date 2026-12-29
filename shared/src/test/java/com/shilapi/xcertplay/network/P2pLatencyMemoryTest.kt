package com.shilapi.xcertplay.network

import android.content.Context
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], manifest = Config.NONE)
class P2pLatencyMemoryTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val memory get() = P2pConfigurationMemory(context)

    @Test fun ranksByTailThenJitterAndSeparatesStationAndLegacyContexts() {
        val store = memory
        store.recordLatency(5805, 2412, false, 7.0, 0.5)
        store.recordLatency(5745, 2412, false, 6.0, 1.0)
        store.recordLatency(5785, 2412, false, 6.0, 2.0)
        store.recordLatency(5180, 2412, true, 4.0, 0.5)
        assertEquals(listOf(5745, 5785, 5805), memory.recentLatency(2412, false).map { it.frequency })
        assertEquals(5180, memory.recentLatency(2412, true).single().frequency)
        assertTrue(memory.recentLatency(null, false).isEmpty())
        assertTrue(memory.recentLatency(2437, false).isEmpty())
        val old = store.recentLatency(2412, true).single()
        store.recordLatency(5180, 2412, true, 60.0, 15.0)
        store.forget(old)
        assertFalse(store.recentLatency(2412, true).single().lowLatency)
    }

    @Test fun staleCorruptAndFutureRecordsCannotPromoteAChannel() {
        val prefs = context.getSharedPreferences("carplay_wifi_p2p_success", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.edit()
            .putString("latency_actual_5745", "0|6.2|0.85|${now - 8 * 86_400_000L}")
            .putString("latency_actual_5180", "0|6.2|0.85|${now + 86_400_000L}")
            .putString("latency_actual_5805", "0|NaN|0.85|$now")
            .putInt("latency_actual_5200", 42)
            .apply()
        assertTrue(memory.recentLatency(null, false).isEmpty())
    }
}
