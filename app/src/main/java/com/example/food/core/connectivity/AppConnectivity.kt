package com.example.food.core.connectivity

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

object AppConnectivity {
    private var observer: ConnectivityObserver? = null
    val isOnline: StateFlow<Boolean>?
        get() = observer?.isOnline

    fun start(context: Context) {
        if (observer != null) return
        observer = ConnectivityObserver(context).also { it.start() }
    }

    fun stop() {
        observer?.stop()
        observer = null
    }

    fun onlineNow(): Boolean = observer?.isOnline?.value == true
}
