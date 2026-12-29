package com.shilapi.xcertplay.airplay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimingLatencyTest {
    @Test fun onlyCompleteWindowsReachChannelLearning() {
        val latency = TimingLatency()
        val windows = (1..185).mapNotNull { i ->
            latency.record(i.toDouble())?.takeIf { it.learn }?.let { i to it.p95Ms }
        }
        assertEquals(listOf(60 to 57.0, 120 to 114.0, 180 to 174.0), windows)
        assertEquals(false, latency.finish()?.learn)
    }

    @Test fun tracksTailBeforeFilteringAndEvictsOldSamples() {
        val latency = TimingLatency()
        repeat(20) { latency.record(999.0) }
        repeat(119) { latency.record(it + 1.0) }
        assertEquals("airplay timing samples=120 rttP50Ms=60.00 rttP95Ms=114.00 rttP99Ms=119.00 jitterMs=1.00",
            latency.record(120.0)?.log)
        assertNull(latency.finish())
    }

    @Test fun flushesShortSessionsOnceAndUsesArrivalOrder() {
        val latency = TimingLatency()
        assertNull(latency.record(-1.0))
        assertNull(latency.record(Double.NaN))
        listOf(1.0, 9.0, 3.0).forEach { assertNull(latency.record(it)) }
        assertEquals("airplay timing samples=3 rttP50Ms=3.00 rttP95Ms=9.00 rttP99Ms=9.00 jitterMs=7.00",
            latency.finish()?.log)
        assertNull(latency.finish())
        assertNull(latency.record(1.0))
    }
}
