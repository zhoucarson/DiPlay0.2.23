package com.shilapi.xcertplay.network

import kotlin.math.abs

/** Estimates overlap with a candidate 20 MHz primary. A scan cannot measure airtime or RTT. */
object WifiChannelRanker {
    val CHANNELS = listOf(1, 6, 11)
    private val fiveGHz = WifiP2pChannels.channels.filter { it >= 36 }

    data class Observation(
        val channel: Int,
        val rssiDbm: Int,
        val widthMHz: Int = 20,
        val centerMHz: Int = 0,
        val secondCenterMHz: Int = 0,
    ) {
        // Missing or inconsistent bonding metadata only establishes the primary.
        private val primary = wifiChannelToFrequencyMhz(channel, if (channel <= 14) 1 else 2)
        private val bonded = primary != null && widthMHz in listOf(40, 80, 160) &&
            abs(centerMHz - primary) <= widthMHz / 2 - 10

        fun overlapMHz(candidateMHz: Int): Int {
            val frequency = primary ?: return 0
            if (!bonded) return (20 - abs(frequency - candidateMHz)).coerceAtLeast(0)
            fun overlap(center: Int) = (widthMHz / 2 + 10 - abs(center - candidateMHz)).coerceIn(0, 20)
            return maxOf(overlap(centerMHz), if (secondCenterMHz > 0) overlap(secondCenterMHz) else 0)
        }
    }

    data class ChannelScore(
        val channel: Int,
        val accessPointCount: Int,
        val strongestRssiDbm: Int?,
        val overlapMHz: Int = 0,
    )

    /** Compare within a band. Avoid treating an entirely unobserved band as clear. */
    fun rank(observations: List<Observation>, prefer5GHz: Boolean = true): List<ChannelScore> {
        val hasFive = prefer5GHz && observations.any { ap ->
            ap.channel >= 32 && fiveGHz.any { ap.overlapMHz(requireNotNull(WifiP2pChannels.frequencyMhz(it))) > 0 }
        }
        val hasTwo = observations.any { it.channel in 1..14 }
        val candidates = when {
            hasFive && hasTwo -> fiveGHz + CHANNELS
            hasFive -> fiveGHz
            hasTwo || observations.isEmpty() -> CHANNELS
            else -> emptyList()
        }
        return candidates.map { channel ->
            val frequency = requireNotNull(WifiP2pChannels.frequencyMhz(channel))
            var count = 0
            var total = 0
            var strongest: Int? = null
            for (ap in observations) {
                val overlap = ap.overlapMHz(frequency)
                if (overlap == 0) continue
                count++
                total += overlap
                strongest = maxOf(strongest ?: Int.MIN_VALUE, ap.rssiDbm)
            }
            ChannelScore(channel, count, strongest, total)
        }.sortedWith(
            compareBy<ChannelScore> { it.channel < 36 }
                .thenBy { it.overlapMHz }
                .thenBy { it.strongestRssiDbm ?: Int.MIN_VALUE },
        )
    }

    fun recommend(observations: List<Observation>): Int? = recommendation(rank(observations))

    fun recommendation(ranking: List<ChannelScore>): Int? =
        if (ranking.any { it.accessPointCount > 0 }) ranking.first().channel else null

    fun channelForFrequencyMhz(frequencyMhz: Int): Int? =
        if (frequencyMhz <= 5895) wifiFrequencyMhzToChannel(frequencyMhz) else null
}
