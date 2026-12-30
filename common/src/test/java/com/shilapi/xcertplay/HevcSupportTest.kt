package com.shilapi.xcertplay

import com.shilapi.xcertplay.HevcSupport.Decoder
import com.shilapi.xcertplay.airplay.MainVideoEvent
import com.shilapi.xcertplay.airplay.VideoCodec
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HevcSupportTest {
    private val software = Decoder("OMX.google.hevc.decoder", hardware = false)
    private val hardware = Decoder("OMX.qcom.video.decoder.hevc", hardware = true)

    @Test fun automaticIgnoresSavedSoftwarePreference() {
        assertTrue(HevcSupport.usable(HevcMode.AUTO, true, listOf(hardware)))
        assertFalse(HevcSupport.usable(HevcMode.AUTO, true, listOf(software)))
        assertFalse(HevcSupport.usable(HevcMode.AUTO, false, emptyList()))
    }

    @Test fun oneFallbackAcrossReconnectsUntilTheConnectionEnds() {
        val connection = HevcConnection()
        assertTrue(connection.beginFallback())
        connection.rendered(MainVideoEvent.Rendered(
            VideoCodec.H265, "retired"))
        assertTrue(connection.output == null)
        connection.disconnected()
        assertTrue(connection.fallback)
        assertFalse(connection.beginFallback())
        connection.ended()
        assertFalse(connection.fallback)
    }

    @Test fun onlyASoftwareDecoderFallsBackToH264() {
        // #727: a Spreadtrum SC7731E head unit has only Android's software HEVC decoder.
        assertFalse(HevcSupport.usable(mode = HevcMode.ON, softwareChosen = false, decoders = listOf(software)))
    }

    @Test fun aHardwareDecoderKeepsHevc() {
        assertTrue(HevcSupport.usable(mode = HevcMode.ON, softwareChosen = false, decoders = listOf(hardware, software)))
    }

    @Test fun theDriversSoftwareChoiceKeepsHevc() {
        assertTrue(HevcSupport.usable(mode = HevcMode.ON, softwareChosen = true, decoders = listOf(software)))
        assertFalse(HevcSupport.usable(mode = HevcMode.ON, softwareChosen = true, decoders = emptyList()))
    }

    @Test fun theSettingOffNeverAsksForHevc() {
        assertFalse(HevcSupport.usable(mode = HevcMode.OFF, softwareChosen = true, decoders = listOf(hardware)))
    }
}
