package com.shilapi.xcertplay

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import com.shilapi.xcertplay.airplay.MainVideoEvent
import com.shilapi.xcertplay.airplay.VideoCodec

/** Owned by the background connection, including automatic retries and UI handovers. */
internal class HevcConnection {
    @Volatile var fallback = false
        private set
    @Volatile var output: MainVideoEvent.Rendered? = null
        private set

    val listeners = mutableSetOf<() -> Unit>()

    fun requestsHevc(mode: HevcMode, softwareChosen: Boolean, decoders: List<HevcSupport.Decoder>) =
        !fallback && HevcSupport.usable(mode, softwareChosen, decoders)

    fun beginFallback(): Boolean {
        if (fallback) return false
        fallback = true
        disconnected()
        return true
    }

    fun rendered(frame: MainVideoEvent.Rendered) {
        if (fallback && frame.codec == VideoCodec.H265) return
        output = frame
        listeners.toList().forEach { it() }
    }

    fun disconnected() {
        output = null
        listeners.toList().forEach { it() }
    }

    fun ended() {
        fallback = false
        disconnected()
    }
}

internal enum class HevcMode {
    AUTO, ON, OFF;

    fun useSoftware(chosen: Boolean) = this == ON && chosen
}

/**
 * HEVC is worth asking for only when a hardware decoder plays it. Without one, Android picks its own
 * software decoder, which a low-end head unit cannot keep up with while music plays (#727).
 */
internal object HevcSupport {
    data class Decoder(val name: String, val hardware: Boolean)

    /** The driver's software-HEVC choice keeps HEVC whenever any decoder exists. */
    fun usable(mode: HevcMode, softwareChosen: Boolean, decoders: List<Decoder>): Boolean =
        mode != HevcMode.OFF && (decoders.any { it.hardware } ||
            mode.useSoftware(softwareChosen) && decoders.isNotEmpty())

    fun isHardware(info: MediaCodecInfo): Boolean =
        if (Build.VERSION.SDK_INT >= 29) info.isHardwareAccelerated
        else !info.name.startsWith("OMX.google.") && !info.name.startsWith("c2.android.")

    fun decoders(): List<Decoder> = runCatching {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { info ->
            !info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true) }
        }.map { info ->
            Decoder(info.name, isHardware(info))
        }
    }.getOrDefault(emptyList())
}
