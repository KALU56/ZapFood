package com.example.food.core.util

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import java.util.Locale

object TransferPayment {
    val banks = listOf(
        "Telebirr",
        "CBE",
        "CBE Birr",
        "Bank of Abyssinia",
        "Awash",
        "Dashen",
        "M-Pesa"
    )

    fun normalizeReference(reference: String): String =
        reference.trim().filterNot(Char::isWhitespace).uppercase(Locale.ROOT)

    fun validate(bank: String, reference: String): String? {
        if (bank !in banks) return "Choose a bank or wallet."
        val trimmedReference = reference.trim()
        if (trimmedReference.isEmpty()) return "Enter the transaction reference."
        if (trimmedReference.any(Char::isWhitespace)) {
            return "The transaction reference cannot contain spaces."
        }
        if ('/' in trimmedReference) return "The transaction reference cannot contain '/'."
        return null
    }

    fun canVendorAccept(order: Order): Boolean =
        order.status == OrderStatus.PLACED

    fun canHandOver(order: Order): Boolean =
        order.paymentType != PaymentType.TRANSFER || order.paymentStatus == PaymentStatus.PAID
}
