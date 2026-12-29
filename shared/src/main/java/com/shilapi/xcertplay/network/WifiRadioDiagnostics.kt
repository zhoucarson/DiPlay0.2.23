package com.shilapi.xcertplay.network

import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.SystemClock

internal fun concurrencyLabel(stationMHz: Int?, groupMHz: Int?): String = when {
    stationMHz == null -> "no_confirmed_station"
    groupMHz == null -> "unknown"
    stationMHz == groupMHz -> "same_channel"
    WifiP2pBand.values().any { it.contains(stationMHz) && it.contains(groupMHz) } -> "same_band_different_channel"
    else -> "different_band"
}

// Advertised width only. Never use the station's width as a proxy for a P2P group.
internal fun WifiManager?.cachedWidth(bssid: String?, frequency: Int?): String {
    if (this == null || bssid.isNullOrBlank() || bssid == "02:00:00:00:00:00" || frequency == null) return "unknown"
    val scans = try {
        scanResults
    } catch (_: SecurityException) {
        return "permission_denied"
    } catch (_: RuntimeException) {
        return "unavailable"
    }
    val nowUs = SystemClock.elapsedRealtimeNanos() / 1000
    val match = scans.filter {
        it.frequency == frequency && bssid.equals(it.BSSID, ignoreCase = true) &&
            it.timestamp > 0 && nowUs - it.timestamp in 0..60_000_000L
    }.maxByOrNull { it.timestamp }
    return when (match?.channelWidth) {
        ScanResult.CHANNEL_WIDTH_20MHZ -> "20"
        ScanResult.CHANNEL_WIDTH_40MHZ -> "40"
        ScanResult.CHANNEL_WIDTH_80MHZ -> "80"
        ScanResult.CHANNEL_WIDTH_160MHZ -> "160"
        ScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> "80+80"
        ScanResult.CHANNEL_WIDTH_320MHZ -> "320"
        else -> "unknown"
    }
}
