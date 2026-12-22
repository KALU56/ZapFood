package com.example.food.domain.payment

data class VerifyEtEvidence(
    val verified: Boolean?,
    val amount: Double?,
    val receiverAccount: String?,
    val settlementAccountMatched: Boolean?,
    val serviceError: String? = null
)

enum class VerifyEtFailure(val message: String) {
    NOT_VERIFIED("Transaction was not verified."),
    AMOUNT_TOO_LOW("Verified amount is below the order total."),
    WRONG_RECEIVER("Payment was sent to a different receiving account."),
    REFERENCE_ALREADY_USED("This reference was already used for another order.")
}

sealed interface VerifyEtDecision {
    data class Accepted(val amount: Double) : VerifyEtDecision
    data class Rejected(val failure: VerifyEtFailure) : VerifyEtDecision
    data class ServiceError(val message: String) : VerifyEtDecision
}

object VerifyEtPaymentDecision {
    fun decide(
        evidence: VerifyEtEvidence,
        orderTotal: Double,
        vendorAccount: String,
        referenceAlreadyUsed: Boolean
    ): VerifyEtDecision {
        evidence.serviceError?.let { return VerifyEtDecision.ServiceError(it) }
        when (evidence.verified) {
            false -> return VerifyEtDecision.Rejected(VerifyEtFailure.NOT_VERIFIED)
            null -> return VerifyEtDecision.ServiceError(
                "verify.et did not return a definitive verification result."
            )
            true -> Unit
        }

        val amount = evidence.amount
            ?: return VerifyEtDecision.ServiceError(
                "verify.et completed without returning the verified amount."
            )
        if (amount < orderTotal) {
            return VerifyEtDecision.Rejected(VerifyEtFailure.AMOUNT_TOO_LOW)
        }
        when (
            receiverMatch(
                evidence.settlementAccountMatched,
                evidence.receiverAccount,
                vendorAccount
            )
        ) {
            true -> Unit
            false -> return VerifyEtDecision.Rejected(VerifyEtFailure.WRONG_RECEIVER)
            null -> return VerifyEtDecision.ServiceError(
                "verify.et did not return enough receiver account information."
            )
        }
        if (referenceAlreadyUsed) {
            return VerifyEtDecision.Rejected(VerifyEtFailure.REFERENCE_ALREADY_USED)
        }
        return VerifyEtDecision.Accepted(amount)
    }

    private fun receiverMatch(
        settlementAccountMatched: Boolean?,
        receiverAccount: String?,
        vendorAccount: String
    ): Boolean? {
        if (settlementAccountMatched == true) return true
        if (settlementAccountMatched == false && receiverAccount.isNullOrBlank()) return false

        val vendorDigits = vendorAccount.filter(Char::isDigit)
        val receiver = receiverAccount.orEmpty()
        val receiverDigits = receiver.filter(Char::isDigit)
        if (vendorDigits.isEmpty() || receiverDigits.length < 4) return null

        return if ('*' in receiver) {
            val visibleSuffix = receiver.substringAfterLast('*').filter(Char::isDigit)
            when {
                visibleSuffix.length < 4 -> null
                vendorDigits.endsWith(visibleSuffix) -> true
                else -> false
            }
        } else {
            vendorDigits == receiverDigits || vendorDigits.endsWith(receiverDigits)
        }
    }
}
