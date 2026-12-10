package com.example.food.domain.delivery

import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * EtaCalculator — pure Kotlin, no Android imports.
 *
 * All tuning constants live here so they can be changed in one place.
 *
 * Formula:
 *   travelMinutes = ceil( haversineKm(pickup, dropoff) * ROAD_FACTOR
 *                         / AVERAGE_SPEED_KMH * 60 )
 *   totalMinutes  = prepMinutes + PICKUP_BUFFER_MIN + travelMinutes
 *   roundedTotal  = ceil(totalMinutes / 5.0) * 5   (always rounded UP to next 5)
 *   display range = "$roundedTotal to ${roundedTotal + 10} min"
 *
 * When the order is ON_THE_WAY, call [estimateRemaining] with the driver's
 * live location; prep time and pickup buffer are excluded from that path.
 */
object EtaCalculator {

    // ── Tuning constants (change here only) ─────────────────────────────────
    const val ROAD_FACTOR: Double = 1.3          // straight-line → road distance
    const val AVERAGE_SPEED_KMH: Double = 20.0   // city motorbike; tune after real data
    const val PICKUP_BUFFER_MIN: Int = 5         // driver finds restaurant + handover
    const val DEFAULT_PREP_MIN: Int = 15         // used when vendor/meal has no prep time

    private const val EARTH_RADIUS_KM: Double = 6371.0

    // ── Result type ──────────────────────────────────────────────────────────

    /**
     * Estimated delivery window.
     * [minMinutes] is always a multiple of 5 and ≥ 5.
     * [maxMinutes] = minMinutes + 10.
     */
    data class EtaRange(val minMinutes: Int, val maxMinutes: Int)

    // ── Public API ───────────────────────────────────────────────────────────

    /**
     * Estimate the total delivery time before the order is picked up.
     *
     * @param prepMin      Vendor/meal prep time in minutes. Defaults to [DEFAULT_PREP_MIN].
     * @param pickupLat    Vendor (restaurant) latitude.
     * @param pickupLon    Vendor (restaurant) longitude.
     * @param dropoffLat   Customer drop-off latitude.
     * @param dropoffLon   Customer drop-off longitude.
     * @return [EtaRange] or null if any coordinate is missing.
     *         Never returns 0 minutes.
     */
    fun estimateBeforePickup(
        prepMin: Int? = null,
        pickupLat: Double?,
        pickupLon: Double?,
        dropoffLat: Double?,
        dropoffLon: Double?,
    ): EtaRange? {
        if (pickupLat == null || pickupLon == null ||
            dropoffLat == null || dropoffLon == null
        ) return null

        val km = haversineKm(pickupLat, pickupLon, dropoffLat, dropoffLon)
        val travel = travelMinutes(km)
        val prep = prepMin?.takeIf { it > 0 } ?: DEFAULT_PREP_MIN
        val total = prep + PICKUP_BUFFER_MIN + travel

        return toRange(total)
    }

    /**
     * Estimate remaining travel time once the driver is ON_THE_WAY.
     * Prep time and pickup buffer are excluded — only travel remains.
     *
     * @param driverLat  Driver's current latitude.
     * @param driverLon  Driver's current longitude.
     * @param dropoffLat Customer drop-off latitude.
     * @param dropoffLon Customer drop-off longitude.
     * @return [EtaRange] or null if any coordinate is missing.
     *         Never returns a negative number; minimum is one 5-minute bucket.
     */
    fun estimateRemaining(
        driverLat: Double?,
        driverLon: Double?,
        dropoffLat: Double?,
        dropoffLon: Double?,
    ): EtaRange? {
        if (driverLat == null || driverLon == null ||
            dropoffLat == null || dropoffLon == null
        ) return null

        val km = haversineKm(driverLat, driverLon, dropoffLat, dropoffLon)
        val travel = travelMinutes(km).coerceAtLeast(0)

        return toRange(travel)
    }

    // ── Geometry helpers ─────────────────────────────────────────────────────

    /**
     * Great-circle distance between two coordinates using the Haversine formula.
     * Returns kilometres. Two identical points return exactly 0.0.
     */
    fun haversineKm(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double,
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val sinDLat = sin(dLat / 2)
        val sinDLon = sin(dLon / 2)
        val a = sinDLat * sinDLat +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sinDLon * sinDLon
        return 2.0 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    /**
     * Convert a straight-line distance (km) to a travel-time estimate (minutes).
     * Applies [ROAD_FACTOR] and [AVERAGE_SPEED_KMH]; result is always rounded up.
     */
    fun travelMinutes(km: Double): Int =
        ceil(km * ROAD_FACTOR / AVERAGE_SPEED_KMH * 60.0).toInt()

    // ── Formatting helper (shared by checkout and tracking) ──────────────────

    /**
     * Format an [EtaRange] for display.
     * Example: EtaRange(30, 40) → "Estimated delivery: 30 to 40 min"
     *
     * Always labelled as an *estimate* — never promises an exact time.
     */
    fun format(range: EtaRange): String =
        "Estimated delivery: ${range.minMinutes} to ${range.maxMinutes} min"

    /**
     * Format an [EtaRange] for the compact tracking screen header.
     * Example: EtaRange(30, 40) → "30 to 40 min"
     */
    fun formatShort(range: EtaRange): String =
        "${range.minMinutes} to ${range.maxMinutes} min"

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Round [rawMinutes] up to the next multiple of 5 (minimum 5),
     * then return a range whose maximum is min + 10.
     */
    private fun toRange(rawMinutes: Int): EtaRange {
        val rounded = (ceil(rawMinutes / 5.0) * 5).toInt().coerceAtLeast(5)
        return EtaRange(minMinutes = rounded, maxMinutes = rounded + 10)
    }
}

// ── Delivery 2 integration note ──────────────────────────────────────────────
//
// When a driver accepts an order (FirebaseDeliveryRepository.acceptRequest) or
// marks it as picked up (markPickedUp), call the helper below to persist the
// estimate into order.deliveryAssignment:
//
//   fun computeAndPersistEta(
//       tx: Transaction,
//       orderRef: DocumentReference,
//       pickupLocation: GeoPoint?,   // from DeliveryRequest.pickupLocation
//       dropoffLocation: GeoPoint?,  // from DeliveryRequest.dropoffLocation
//       prepMin: Int? = null,        // pass null → uses DEFAULT_PREP_MIN
//       isPickedUp: Boolean = false, // true when calling from markPickedUp
//   ) {
//       val range = if (isPickedUp) {
//           // driver is already at pickup; use driver's current location instead
//           EtaCalculator.estimateRemaining(
//               driverLat  = pickupLocation?.latitude,
//               driverLon  = pickupLocation?.longitude,
//               dropoffLat = dropoffLocation?.latitude,
//               dropoffLon = dropoffLocation?.longitude,
//           )
//       } else {
//           EtaCalculator.estimateBeforePickup(
//               prepMin    = prepMin,
//               pickupLat  = pickupLocation?.latitude,
//               pickupLon  = pickupLocation?.longitude,
//               dropoffLat = dropoffLocation?.latitude,
//               dropoffLon = dropoffLocation?.longitude,
//           )
//       } ?: return   // missing coordinates → skip; UI hides the estimate
//
//       val estimatedArrivalEpoch =
//           System.currentTimeMillis() + range.minMinutes * 60_000L
//       tx.update(orderRef, mapOf(
//           "deliveryAssignment.estimatedMinutes"  to range.minMinutes,
//           "deliveryAssignment.estimatedArrivalAt" to
//               com.google.firebase.Timestamp(
//                   estimatedArrivalEpoch / 1000, 0
//               )
//       ))
//   }
//
// Call computeAndPersistEta(tx, orderRef, req.pickupLocation, req.dropoffLocation)
// inside acceptRequest's runTransaction lambda (after the existing tx.update calls).
//
// Call it again inside markPickedUp's runTransaction lambda with isPickedUp = true
// to refresh the remaining-travel estimate from the pickup point.
