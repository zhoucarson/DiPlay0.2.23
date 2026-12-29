package com.shilapi.xcertplay.network

import android.content.Context
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Only radio settings are stored: never network credentials, phone identifiers or addresses. */
internal class P2pConfigurationMemory(context: Context) {
    private val prefs = context.getSharedPreferences("carplay_wifi_p2p_success", Context.MODE_PRIVATE)
    data class Record(val encoded: String, val request: P2pCreationRequest, val stationMHz: Int?)

    // One result per supported 5 GHz request. Keep legacy requests separate from reported frequencies.
    data class Quality(val frequency: Int, val p95: Double, val jitter: Double, val key: String, val encoded: String) {
        // One 30 fps frame is the tail-latency budget for preferential treatment.
        val lowLatency: Boolean get() = p95 <= 1000.0 / 30
    }

    private fun key(frequency: Int, legacy: Boolean) =
        "latency_${if (legacy) "requested" else "actual"}_$frequency"

    fun recordLatency(frequency: Int, station: Int?, legacy: Boolean, p95: Double, jitter: Double) {
        if (!p95.isFinite() || p95 <= 0 || !jitter.isFinite() || jitter < 0) return
        val encoded = "${station ?: 0}|$p95|$jitter|${System.currentTimeMillis()}"
        synchronized(prefs) { prefs.edit().putString(key(frequency, legacy), encoded).apply() }
    }

    fun recentLatency(station: Int?, legacy: Boolean): List<Quality> {
        val now = System.currentTimeMillis()
        val entries = prefs.all
        return WifiP2pChannels.channels.mapNotNull { channel ->
            val frequency = WifiP2pChannels.frequencyMhz(channel) ?: return@mapNotNull null
            if (!WifiP2pBand.FIVE_GHZ.contains(frequency)) return@mapNotNull null
            val key = key(frequency, legacy)
            val encoded = entries[key] as? String ?: return@mapNotNull null
            val fields = encoded.split('|')
            if (fields.size != 4 || fields[0].toIntOrNull() != (station ?: 0)) return@mapNotNull null
            val p95 = fields[1].toDoubleOrNull() ?: return@mapNotNull null
            val jitter = fields[2].toDoubleOrNull() ?: return@mapNotNull null
            val time = fields[3].toLongOrNull() ?: return@mapNotNull null
            if (time !in (now - TimeUnit.DAYS.toMillis(7))..now ||
                !p95.isFinite() || p95 <= 0 ||
                !jitter.isFinite() || jitter < 0) return@mapNotNull null
            Quality(frequency, p95, jitter, key, encoded)
        }.sortedWith(compareBy<Quality> { it.p95 }.thenBy { it.jitter })
    }

    fun forget(quality: Quality) = synchronized(prefs) {
        if (prefs.all[quality.key] == quality.encoded) prefs.edit().remove(quality.key).apply()
    }

    fun read(): Record? = runCatching {
        val encoded = prefs.getString("confirmed", null) ?: return null
        val fields = encoded.split('|')
        if (fields.size != 5) return null
        val requested = fields[1].toInt()
        val request = when (fields[0]) {
            "system" -> if (requested == 0) P2pCreationRequest(P2pCreationMode.SYSTEM_DEFAULT) else return null
            "frequency" -> P2pStartupRecovery.rememberedFrequency(requested) ?: return null
            else -> return null
        }
        if (wifiFrequencyMhzToChannel(fields[2].toInt()) == null) return null
        UUID.fromString(fields[4])
        Record(encoded, request, fields[3].toInt().takeIf { it > 0 })
    }.getOrNull()

    fun remember(request: P2pCreationRequest, actualMHz: Int, stationMHz: Int?): Boolean {
        val kind = if (request.mode == P2pCreationMode.SYSTEM_DEFAULT) "system" else "frequency"
        val encoded = "$kind|${request.frequencyMHz ?: 0}|$actualMHz|${stationMHz ?: 0}|${UUID.randomUUID()}"
        return synchronized(prefs) { prefs.edit().putString("confirmed", encoded).commit() }
    }

    /** A late close from an older manager must not erase a newer successful session. */
    fun forget(record: Record): Boolean = runCatching { synchronized(prefs) {
        if (prefs.getString("confirmed", null) != record.encoded) false
        else prefs.edit().remove("confirmed").commit()
    } }.getOrDefault(false)
}
