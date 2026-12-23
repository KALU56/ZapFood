package com.example.food.core

import com.example.food.core.connectivity.ConnectionBannerController
import com.example.food.core.connectivity.ConnectionBannerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionBannerStateTest {
    @Test fun offlineDisplaysOfflineBanner() {
        val controller = ConnectionBannerController()
        assertTrue(controller.onConnectivityChanged(false) is ConnectionBannerState.Offline)
    }

    @Test fun returningOnlineDisplaysBackOnlineOnce() {
        val controller = ConnectionBannerController()
        controller.onConnectivityChanged(false)
        assertTrue(controller.onConnectivityChanged(true) is ConnectionBannerState.BackOnline)
        assertTrue(controller.onConnectivityChanged(true) is ConnectionBannerState.Hidden)
    }

    @Test fun backOnlineHideStateIsHidden() {
        val controller = ConnectionBannerController()
        assertEquals(ConnectionBannerState.Hidden, controller.hideBackOnline())
    }

    @Test fun normalOnlineStateHidesBanner() {
        val controller = ConnectionBannerController()
        assertEquals(ConnectionBannerState.Hidden, controller.onConnectivityChanged(true))
    }
}
