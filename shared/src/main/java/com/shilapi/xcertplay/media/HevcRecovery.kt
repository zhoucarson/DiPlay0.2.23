package com.shilapi.xcertplay.media

/** One main screen worker, across codec rebuilds. A token identifies one decoder configuration. */
internal class HevcRecovery {
    private var failedToken: Any? = null

    @Synchronized fun failed(token: Any): Boolean {
        if (failedToken === token) return false
        val consecutive = failedToken != null
        failedToken = token
        return consecutive
    }

    @Synchronized fun rendered() {
        failedToken = null
    }
}
