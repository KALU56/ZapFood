package com.example.food.core.connectivity

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

sealed class NetworkGuardResult<out T> {
    data class Success<T>(val value: T) : NetworkGuardResult<T>()
    data object Offline : NetworkGuardResult<Nothing>()
    data object Timeout : NetworkGuardResult<Nothing>()
    data class Failure(val throwable: Throwable) : NetworkGuardResult<Nothing>()
    data object Duplicate : NetworkGuardResult<Nothing>()
}

data class NetworkGuardEvent(
    val offline: Boolean,
    val retryLabel: String? = null
)

class NetworkGuard(
    private val isOnline: () -> Boolean,
    private val timeoutMillis: Long = 15_000L
) {
    private val mutex = Mutex()
    private val running = mutableSetOf<String>()
    private val _events = MutableSharedFlow<NetworkGuardEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<NetworkGuardEvent> = _events.asSharedFlow()

    suspend fun <T> run(
        key: String,
        block: suspend () -> T
    ): NetworkGuardResult<T> {
        if (!isOnline()) {
            _events.emit(NetworkGuardEvent(offline = true))
            return NetworkGuardResult.Offline
        }

        val canRun = mutex.withLock {
            if (key in running) false else {
                running += key
                true
            }
        }
        if (!canRun) return NetworkGuardResult.Duplicate

        return try {
            val value = withTimeout(timeoutMillis) { block() }
            NetworkGuardResult.Success(value)
        } catch (_: TimeoutCancellationException) {
            _events.emit(NetworkGuardEvent(offline = false, retryLabel = "Retry"))
            NetworkGuardResult.Timeout
        } catch (t: Throwable) {
            _events.emit(NetworkGuardEvent(offline = false, retryLabel = "Retry"))
            NetworkGuardResult.Failure(t)
        } finally {
            mutex.withLock { running.remove(key) }
        }
    }

    fun isRunning(key: String): Boolean = key in running
}
