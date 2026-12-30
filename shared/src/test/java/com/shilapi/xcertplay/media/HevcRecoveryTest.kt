package com.shilapi.xcertplay.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HevcRecoveryTest {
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
