package com.shilapi.xcertplay

import android.content.Context
import android.view.View
import android.widget.TextView
import com.shilapi.xcertplay.airplay.VideoCodec
import com.shilapi.xcertplay.host.R

internal fun hevcOptions(context: Context) = listOf(
    HevcMode.AUTO to context.getString(R.string.auto),
    HevcMode.ON to context.getString(R.string.settings_hevc_on),
    HevcMode.OFF to context.getString(R.string.settings_hevc_off),
)

internal fun bindHevcStatus(view: TextView, decoders: List<HevcSupport.Decoder>) {
    val connection = CarPlayBackgroundSession.hevc
    val context = view.context
    val capability = if (decoders.any { it.hardware }) R.string.settings_hevc_supported
        else R.string.settings_hevc_unavailable
    val refresh = {
        val frame = connection.output
        view.text = buildString {
            appendLine(context.getString(capability))
            if (frame == null) {
                append(context.getString(if (connection.fallback) R.string.settings_hevc_retry else R.string.settings_hevc_wait))
            } else {
                val codec = if (frame.codec == VideoCodec.H265) "HEVC" else "H.264"
                append("$codec · ${frame.decoder}")
                if (connection.fallback && frame.codec == VideoCodec.H264) {
                    append("\n").append(context.getString(R.string.settings_hevc_fallback))
                }
            }
            append("\n").append(context.getString(R.string.settings_hevc_next))
        }
    }
    refresh()
    view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {
            connection.listeners.add(refresh)
            refresh()
        }

        override fun onViewDetachedFromWindow(v: View) {
            connection.listeners.remove(refresh)
        }
    })
}
