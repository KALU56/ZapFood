package com.example.food.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import com.example.food.domain.payment.VerifyEtDecision
import com.example.food.domain.payment.VerifyEtPaymentDecision
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VerifyEtClientTest {
    @Test
    fun `parses completed verified response and sends bank request`() = runBlocking {
        val transport = FakeTransport(response(200, VERIFIED_RESPONSE))
        val client = client(transport)

        val result = client.verify(
            apiKey = "unit-test-key",
            bankName = "CBE",
            reference = "fHCxyExampleRcpt1",
            paymentExtra = null,
            settlementAccount = "1000303997441"
        )

        val evidence = (result as VerifyEtClientResult.Completed).evidence
        assertEquals(true, evidence.verified)
        assertEquals(1500.0, evidence.amount)
        assertEquals("1****7441", evidence.receiverAccount)
        assertEquals(true, evidence.settlementAccountMatched)
        val request = transport.requests.single()
        assertEquals("POST", request.method)
        assertEquals("https://verify.et/api/verify?waitMs=5000", request.url)
        assertEquals("unit-test-key", request.headers["x-api-key"])
        val requestBody = JSONObject(request.body.orEmpty())
        assertEquals("cbe", requestBody.getString("bank"))
        assertEquals("fHCxyExampleRcpt1", requestBody.getString("reference"))
        assertEquals("1000303997441", requestBody.getString("settlementAccount"))
    }

    @Test
    fun `polls a queued request until completed evidence is returned`() = runBlocking {
        val transport = FakeTransport(
            response(
                202,
                """{"requestId":"req_123","statusUrl":"https://verify.et/api/verify/req_123"}"""
            ),
            response(200, POLL_COMPLETED_RESPONSE)
        )
        val waits = mutableListOf<Long>()

        val result = client(transport, waits).verify(
            apiKey = "unit-test-key",
            bankName = "CBE",
            reference = "FT123",
            paymentExtra = null,
            settlementAccount = "100012345678"
        )

        assertTrue(result is VerifyEtClientResult.Completed)
        val evidence = (result as VerifyEtClientResult.Completed).evidence
        assertEquals(true, evidence.verified)
        assertEquals(null, evidence.amount)
        assertTrue(
            VerifyEtPaymentDecision.decide(
                evidence = evidence,
                orderTotal = 100.0,
                vendorAccount = "1000123456",
                referenceAlreadyUsed = false
            ) is VerifyEtDecision.ServiceError
        )
        assertEquals(listOf(2_000L), waits)
        assertEquals("POST", transport.requests[0].method)
        assertEquals("GET", transport.requests[1].method)
        assertEquals("https://verify.et/api/verify/req_123", transport.requests[1].url)
    }

    @Test
    fun `maps bank-specific required fields`() = runBlocking {
        val transport = FakeTransport(response(200, VERIFIED_RESPONSE))

        client(transport).verify(
            apiKey = "unit-test-key",
            bankName = "Bank of Abyssinia",
            reference = "BOA123",
            paymentExtra = "12345",
            settlementAccount = "1000123456"
        )

        val body = JSONObject(transport.requests.single().body.orEmpty())
        assertEquals("boa", body.getString("bank"))
        assertEquals("BOA123", body.getString("referenceNumber"))
        assertEquals("12345", body.getString("accountSuffix"))
    }

    @Test
    fun `reports no credits without accepting or rejecting payment`() = runBlocking {
        val result = client(FakeTransport(response(402, """{"code":"INSUFFICIENT_CREDITS"}""")))
            .verify("unit-test-key", "Telebirr", "AB123", null, "1000123456")

        assertTrue(result is VerifyEtClientResult.ServiceError)
        assertTrue((result as VerifyEtClientResult.ServiceError).message.contains("checks are used up"))
    }

    @Test
    fun `reports temporary service unavailable without rejecting payment`() = runBlocking {
        val result = client(
            FakeTransport(response(503, """{"message":"Service unavailable"}"""))
        ).verify("unit-test-key", "Telebirr", "AB123", null, "1000123456")

        assertTrue(result is VerifyEtClientResult.ServiceError)
        assertTrue((result as VerifyEtClientResult.ServiceError).message.contains("temporarily busy"))
    }

    @Test
    fun `waits for retry after before retrying rate-limited submission`() = runBlocking {
        val transport = FakeTransport(
            VerifyEtHttpResponse(
                statusCode = 429,
                headers = mapOf("Retry-After" to "3"),
                body = """{"code":"RATE_LIMITED"}"""
            ),
            response(200, VERIFIED_RESPONSE)
        )
        val waits = mutableListOf<Long>()

        val result = client(transport, waits).verify(
            "unit-test-key",
            "Telebirr",
            "AB123",
            null,
            "1000123456"
        )

        assertTrue(result is VerifyEtClientResult.Completed)
        assertEquals(listOf(3_000L), waits)
        assertEquals(2, transport.requests.size)
    }

    @Test
    fun `malformed response is a service error`() = runBlocking {
        val result = client(FakeTransport(response(200, "{not-json")))
            .verify("unit-test-key", "Telebirr", "AB123", null, "1000123456")

        assertTrue(result is VerifyEtClientResult.ServiceError)
        assertTrue((result as VerifyEtClientResult.ServiceError).message.contains("malformed JSON"))
    }

    @Test
    fun `does not send a request when required bank receipt detail is missing`() = runBlocking {
        val transport = FakeTransport(response(200, VERIFIED_RESPONSE))

        val result = client(transport).verify(
            "unit-test-key",
            "CBE Birr",
            "AB123",
            null,
            "1000123456"
        )

        assertTrue(result is VerifyEtClientResult.ServiceError)
        assertFalse(transport.requests.isNotEmpty())
    }

    private fun client(
        transport: FakeTransport,
        waits: MutableList<Long> = mutableListOf()
    ) = VerifyEtClient(
        transport = transport,
        ioDispatcher = Dispatchers.Unconfined,
        wait = { waits += it },
        newIdempotencyKey = { "unit-test-id" }
    )

    private fun response(status: Int, body: String) =
        VerifyEtHttpResponse(statusCode = status, headers = emptyMap(), body = body)

    private class FakeTransport(vararg responses: VerifyEtHttpResponse) : VerifyEtHttpTransport {
        val requests = mutableListOf<VerifyEtHttpRequest>()
        private val queuedResponses = ArrayDeque(responses.toList())

        override suspend fun execute(request: VerifyEtHttpRequest): VerifyEtHttpResponse {
            requests += request
            return queuedResponses.removeFirst()
        }
    }

    private companion object {
        const val VERIFIED_RESPONSE = """
            {
              "success": true,
              "message": "Transaction verified successfully.",
              "data": [{
                "bank": "cbe",
                "status": "success",
                "verified": true,
                "amount": 1500,
                "currency": "ETB",
                "receiverAccount": "1****7441",
                "referenceNumber": "FT26EXAMPLE1",
                "receiptNumber": "fHCxyExampleRcpt1",
                "settlementAccountMatch": {
                  "matched": true,
                  "receiverAccount": "1****7441",
                  "matchedSettlementAccount": "1000303997441"
                }
              }],
              "verification": {
                "processingStatus": "completed",
                "status": "success",
                "verified": true
              }
            }
        """

        const val POLL_COMPLETED_RESPONSE = """
            {
              "success": true,
              "message": "Verification status.",
              "data": {
                "requestId": "req_123",
                "bank": "cbe",
                "processingStatus": "completed",
                "status": "success",
                "verified": true,
                "completedAt": "2026-02-20T12:00:02.340Z"
              }
            }
        """
    }
}
