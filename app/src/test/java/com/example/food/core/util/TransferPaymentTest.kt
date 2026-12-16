package com.example.food.core.util

import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferPaymentTest {
    @Test
    fun normalizesReferenceByTrimmingRemovingWhitespaceAndUppercasing() {
        assertEquals("AB123", TransferPayment.normalizeReference("  ab 12\t3 "))
    }

    @Test
    fun validatesRequiredBankAndReferenceAndRejectsInternalSpaces() {
        assertNull(TransferPayment.validate("Telebirr", "REF123"))
        assertEquals("Choose a bank or wallet.", TransferPayment.validate("", "REF123"))
        assertEquals(
            "The transaction reference cannot contain spaces.",
            TransferPayment.validate("CBE", "REF 123")
        )
        assertEquals(
            "Enter the transaction reference.",
            TransferPayment.validate("CBE", "  ")
        )
    }

    @Test
    fun vendorCanAcceptBeforePaymentButCannotHandOverUntilPaid() {
        val transferOrder = Order(
            status = OrderStatus.PLACED,
            paymentType = PaymentType.TRANSFER,
            paymentStatus = PaymentStatus.PENDING_CHECK
        )
        assertTrue(TransferPayment.canVendorAccept(transferOrder))
        assertFalse(TransferPayment.canHandOver(transferOrder))
        assertTrue(
            TransferPayment.canVendorAccept(
                transferOrder.copy(paymentStatus = PaymentStatus.PAID)
            )
        )
        assertTrue(
            TransferPayment.canHandOver(
                transferOrder.copy(paymentStatus = PaymentStatus.PAID)
            )
        )
        assertTrue(
            TransferPayment.canVendorAccept(
                transferOrder.copy(paymentType = PaymentType.CASH)
            )
        )
        assertFalse(
            TransferPayment.canVendorAccept(
                transferOrder.copy(
                    status = OrderStatus.ACCEPTED,
                    paymentStatus = PaymentStatus.PAID
                )
            )
        )
    }
}
