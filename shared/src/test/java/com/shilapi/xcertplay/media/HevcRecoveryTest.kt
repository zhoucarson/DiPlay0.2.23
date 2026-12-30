package com.shilapi.xcertplay.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HevcRecoveryTest {
    @Test fun hardwareOnlyAttemptsRespectComponentOrderAndNeverUseSoftware() {
        val attempts = videoDecoderAttempts(0, "software", "lowLatency")
        assertEquals(listOf("first", "second", "first", "second"),
            hardwareDecoderAttempts(attempts, listOf("first", "second")).map { it.codecName })
        assertTrue(hardwareDecoderAttempts(attempts, emptyList()).isEmpty())
    }

    @Test fun onlyConsecutiveFailuresOfDistinctDecodersTriggerFallback() {
        val recovery = HevcRecovery()
        val first = Any()
        assertFalse(recovery.failed(first))
        assertFalse(recovery.failed(first))
        recovery.rendered()
        assertFalse(recovery.failed(Any()))
        assertTrue(recovery.failed(Any()))
    }
}
