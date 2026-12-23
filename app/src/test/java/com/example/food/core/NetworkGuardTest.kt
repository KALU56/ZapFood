package com.example.food.core

import com.example.food.core.connectivity.NetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkGuardTest {
    @Test fun offlineCallsNoBlock() = runBlocking {
        var executions = 0
        val guard = NetworkGuard(isOnline = { false })
        val result = guard.run("offline") {
            executions++
        }
        assertTrue(result is NetworkGuardResult.Offline)
        assertEquals(0, executions)
    }

    @Test fun onlineExecutesExactlyOnce() = runBlocking {
        var executions = 0
        val guard = NetworkGuard(isOnline = { true })
        val result = guard.run("online") {
            executions++
            42
        }
        assertEquals(42, (result as NetworkGuardResult.Success).value)
        assertEquals(1, executions)
    }

    @Test fun timeoutReturnsTimeoutPath() = runBlocking {
        val guard = NetworkGuard(isOnline = { true }, timeoutMillis = 20)
        val result = guard.run("timeout") {
            delay(100)
            1
        }
        assertTrue(result is NetworkGuardResult.Timeout)
    }

    @Test fun secondConcurrentCallIsIgnored() = runBlocking {
        val guard = NetworkGuard(isOnline = { true }, timeoutMillis = 1_000)
        var executions = 0
        val first = launch {
            guard.run("duplicate") {
                executions++
                delay(100)
            }
        }
        delay(10)
        val second = guard.run("duplicate") { executions++ }
        first.join()
        assertTrue(second is NetworkGuardResult.Duplicate)
        assertEquals(1, executions)
    }

    @Test fun failedActionsRestoreRetryAbility() = runBlocking {
        val guard = NetworkGuard(isOnline = { true }, timeoutMillis = 100)
        val failed = guard.run("retry") { throw IllegalStateException("failed") }
        assertTrue(failed is NetworkGuardResult.Failure)
        var retried = false
        val retriedResult = guard.run("retry") {
            retried = true
            Unit
        }
        assertTrue(retriedResult is NetworkGuardResult.Success)
        assertTrue(retried)
    }
}
