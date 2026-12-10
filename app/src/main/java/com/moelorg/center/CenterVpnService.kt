package com.moelorg.center

import android.net.VpnService
import android.content.Intent

/**
 * Lifecycle placeholder only. A real WireGuard/sing-box/OpenVPN tunnel engine
 * must be integrated before this service can route traffic.
 */
class CenterVpnService : VpnService() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf()
        return START_NOT_STICKY
    }
}
