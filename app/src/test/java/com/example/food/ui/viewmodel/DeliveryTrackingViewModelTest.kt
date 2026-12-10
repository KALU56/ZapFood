package com.example.food.ui.viewmodel

import com.example.food.data.model.DeliveryAssignment
import com.example.food.data.model.DriverLocation
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

class DeliveryTrackingViewModelTest {

    @Test
    fun testStaleLocationLogic() {
        val now = System.currentTimeMillis()
        val recentTimestamp = Timestamp(Date(now - 30_000L)) // 30 seconds ago
        val staleTimestamp = Timestamp(Date(now - 150_000L)) // 150 seconds ago (> 120s)

        val recentLoc = DriverLocation(updatedAt = recentTimestamp)
        val staleLoc = DriverLocation(updatedAt = staleTimestamp)

        assertTrue((System.currentTimeMillis() - (staleLoc.updatedAt?.toDate()?.time ?: 0L)) > 120_000L)
        assertFalse((System.currentTimeMillis() - (recentLoc.updatedAt?.toDate()?.time ?: 0L)) > 120_000L)
    }

    @Test
    fun testEstimateHidingWhenEmpty() {
        val assignmentEmpty = DeliveryAssignment(estimatedMinutes = null, estimatedArrivalAt = null)
        assertNull(assignmentEmpty.estimatedMinutes)
        assertNull(assignmentEmpty.estimatedArrivalAt)

        val assignmentWithMinutes = DeliveryAssignment(estimatedMinutes = 20)
        assertNotNull(assignmentWithMinutes.estimatedMinutes)
    }
}
