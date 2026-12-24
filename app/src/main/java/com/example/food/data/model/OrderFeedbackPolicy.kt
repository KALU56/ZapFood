package com.example.food.data.model

enum class OrderFeedbackState {
    SHOW_RATE,
    SHOW_RATED
}

object OrderFeedbackPolicy {
    fun state(hasReview: Boolean): OrderFeedbackState =
        if (hasReview) OrderFeedbackState.SHOW_RATED else OrderFeedbackState.SHOW_RATE
}
