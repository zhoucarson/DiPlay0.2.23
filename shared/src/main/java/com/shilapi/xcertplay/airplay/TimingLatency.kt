package com.shilapi.xcertplay.airplay

import java.util.Locale
import kotlin.math.abs

/** Last two minutes at 1 Hz. Jitter is the mean absolute change between successive RTTs. */
internal class TimingLatency {
    data class Summary(val log: String, val p95Ms: Double, val jitterMs: Double, val learn: Boolean)

    private val samples = ArrayDeque<Double>()
    private var pending = 0
    private var sinceWindow = 0
    private var closed = false

    @Synchronized fun record(ms: Double): Summary? {
        if (closed || !ms.isFinite() || ms < 0) return null
        if (samples.size == 120) samples.removeFirst()
        samples.addLast(ms)
        sinceWindow++
        return if (++pending == 10) summary() else null
    }

    @Synchronized fun finish(): Summary? {
        closed = true
        return if (pending > 0) summary() else null
    }

    private fun summary(): Summary {
        pending = 0
        val sorted = samples.sorted()
        fun percentile(p: Int) = sorted[(p * sorted.size - 1) / 100]
        val changes = (1 until samples.size).sumOf { abs(samples[it] - samples[it - 1]) }
        val jitterMs = if (samples.size > 1) changes / (samples.size - 1) else 0.0
        val jitter = if (samples.size < 2) "unknown" else "%.2f".format(Locale.ROOT, jitterMs)
        val learn = sinceWindow == 60
        if (learn) sinceWindow = 0
        val log = "airplay timing samples=${samples.size} rttP50Ms=%.2f rttP95Ms=%.2f rttP99Ms=%.2f jitterMs=$jitter"
            .format(Locale.ROOT, percentile(50), percentile(95), percentile(99))
        return Summary(log, percentile(95), jitterMs, learn)
    }
}
