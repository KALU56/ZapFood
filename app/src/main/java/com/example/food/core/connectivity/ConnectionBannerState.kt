package com.example.food.core.connectivity

sealed class ConnectionBannerState {
    data object Hidden : ConnectionBannerState()
    data object Offline : ConnectionBannerState()
    data object BackOnline : ConnectionBannerState()
}

class ConnectionBannerController {
    private var wasOffline = false

    fun onConnectivityChanged(isOnline: Boolean): ConnectionBannerState =
        if (!isOnline) {
            wasOffline = true
            ConnectionBannerState.Offline
        } else if (wasOffline) {
            wasOffline = false
            ConnectionBannerState.BackOnline
        } else {
            ConnectionBannerState.Hidden
        }

    fun hideBackOnline(): ConnectionBannerState = ConnectionBannerState.Hidden
}
