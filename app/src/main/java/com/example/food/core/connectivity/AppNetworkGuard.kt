package com.example.food.core.connectivity

object AppNetworkGuard {
    val guard = NetworkGuard(
        isOnline = AppConnectivity::onlineNow,
        timeoutMillis = 15_000L
    )
}
