package com.example.food.domain.manager

import kotlin.math.ceil

data class DeliveryRatingResult(
    val stars: Int,
    val minutes: Long,
    val isLate: Boolean
)

object DeliveryRating {
    fun calculate(pickedUpAt: Long, arrivedAt: Long): DeliveryRatingResult? {
        if (pickedUpAt <= 0L || arrivedAt <= 0L || arrivedAt <= pickedUpAt) {
            return null
        }
        val diffMillis = arrivedAt - pickedUpAt
        val minutes = ceil(diffMillis / 60000.0).toLong()
        val stars = when {
            minutes <= 15 -> 5
            minutes <= 20 -> 4
            minutes <= 25 -> 3
            minutes <= 30 -> 2
            else -> 1
        }
        val isLate = minutes > 30
        return DeliveryRatingResult(stars, minutes, isLate)
    }
}
