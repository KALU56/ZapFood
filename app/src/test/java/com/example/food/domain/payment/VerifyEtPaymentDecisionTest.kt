package com.example.food.domain.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifyEtPaymentDecisionTest {
    private val vendorAccount = "10000012345"

    @Test
    fun `accepts verified payment with enough amount and matching receiver`() {
        val result = decide(
            evidence = VerifyEtEvidence(
                verified = true,
                amount = 120.0,
                receiverAccount = null,
                settlementAccountMatched = true
            )
        )

        assertEquals(VerifyEtDecision.Accepted(120.0), result)
    }

    @Test
    fun `accepts matching visible receiver suffix`() {
        val result = decide(
            evidence = VerifyEtEvidence(
                verified = true,
                amount = 100.0,
                receiverAccount = "****12345",
                settlementAccountMatched = false
            )
        )

        assertEquals(VerifyEtDecision.Accepted(100.0), result)
    }

    @Test
    fun `rejects payment below order total`() {
        val result = decide(
            evidence = VerifyEtEvidence(
                verified = true,
                amount = 99.0,
                receiverAccount = null,
                settlementAccountMatched = true
            )
        )

        assertEquals(
            VerifyEtDecision.Rejected(VerifyEtFailure.AMOUNT_TOO_LOW),
            result
        )
    }

    @Test
    fun `rejects payment sent to another receiver`() {
        val result = decide(
            evidence = VerifyEtEvidence(
                verified = true,
                amount = 100.0,
                receiverAccount = "999999",
                settlementAccountMatched = false
            )
        )

        assertEquals(
            VerifyEtDecision.Rejected(VerifyEtFailure.WRONG_RECEIVER),
            result
        )
    }

    @Test
    fun `rejects a reference already used`() {
        val result = decide(
            evidence = verifiedEvidence(),
            referenceAlreadyUsed = true
        )

        assertEquals(
            VerifyEtDecision.Rejected(VerifyEtFailure.REFERENCE_ALREADY_USED),
            result
        )
    }

    @Test
    fun `rejects unverified transaction`() {
        val result = decide(
            evidence = VerifyEtEvidence(
                verified = false,
                amount = 100.0,
                receiverAccount = null,
                settlementAccountMatched = true
            )
        )

        assertEquals(
            VerifyEtDecision.Rejected(VerifyEtFailure.NOT_VERIFIED),
            result
        )
    }

    @Test
    fun `missing amount is a service error and cannot accept`() {
        val result = decide(
            evidence = VerifyEtEvidence(
                verified = true,
                amount = null,
                receiverAccount = null,
                settlementAccountMatched = true
            )
        )

        assertTrue(result is VerifyEtDecision.ServiceError)
    }

    @Test
    fun `missing verification and receiver evidence are service errors`() {
        val missingVerification = decide(
            evidence = VerifyEtEvidence(
                verified = null,
                amount = 100.0,
                receiverAccount = "10000012345",
                settlementAccountMatched = null
            )
        )
        val missingReceiver = decide(
            evidence = VerifyEtEvidence(
                verified = true,
                amount = 100.0,
                receiverAccount = null,
                settlementAccountMatched = null
            )
        )

        assertTrue(missingVerification is VerifyEtDecision.ServiceError)
        assertTrue(missingReceiver is VerifyEtDecision.ServiceError)
    }

    private fun decide(
        evidence: VerifyEtEvidence,
        referenceAlreadyUsed: Boolean = false
    ): VerifyEtDecision = VerifyEtPaymentDecision.decide(
        evidence = evidence,
        orderTotal = 100.0,
        vendorAccount = vendorAccount,
        referenceAlreadyUsed = referenceAlreadyUsed
    )

    private fun verifiedEvidence() = VerifyEtEvidence(
        verified = true,
        amount = 100.0,
        receiverAccount = null,
        settlementAccountMatched = true
    )
}
