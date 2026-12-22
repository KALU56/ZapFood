package com.example.food.data.remote

import com.example.food.domain.payment.VerifyEtEvidence
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.UUID

data class VerifyEtHttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String>,
    val body: String? = null
)

data class VerifyEtHttpResponse(
    val statusCode: Int,
    val headers: Map<String, String>,
    val body: String
) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
}

fun interface VerifyEtHttpTransport {
    suspend fun execute(request: VerifyEtHttpRequest): VerifyEtHttpResponse
}

class UrlConnectionVerifyEtTransport : VerifyEtHttpTransport {
    override suspend fun execute(request: VerifyEtHttpRequest): VerifyEtHttpResponse =
        withContext(Dispatchers.IO) {
            val connection = URL(request.url).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = request.method
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                request.headers.forEach { (name, value) ->
                    connection.setRequestProperty(name, value)
                }
                request.body?.let { body ->
                    connection.doOutput = true
                    connection.outputStream.use {
                        it.write(body.toByteArray(StandardCharsets.UTF_8))
                    }
                }

                val status = connection.responseCode
                val stream = if (status in 200..399) connection.inputStream else connection.errorStream
                val responseBody = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }
                    .orEmpty()
                val headers = connection.headerFields.entries.mapNotNull { (name, values) ->
                    if (name == null || values == null) null else name to values.joinToString(",")
                }.toMap()
                VerifyEtHttpResponse(status, headers, responseBody)
            } finally {
                connection.disconnect()
            }
        }
}

sealed interface VerifyEtClientResult {
    data class Completed(val evidence: VerifyEtEvidence) : VerifyEtClientResult
    data class ServiceError(val message: String) : VerifyEtClientResult
}

class VerifyEtClient(
    private val transport: VerifyEtHttpTransport = UrlConnectionVerifyEtTransport(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val wait: suspend (Long) -> Unit = { delay(it) },
    private val newIdempotencyKey: () -> String = { UUID.randomUUID().toString() }
) {
    suspend fun verify(
        apiKey: String,
        bankName: String,
        reference: String,
        paymentExtra: String?,
        settlementAccount: String
    ): VerifyEtClientResult = withContext(ioDispatcher) {
        if (apiKey.isBlank()) {
            return@withContext VerifyEtClientResult.ServiceError(
                "Add your verify.et key in store settings, or use the manual check."
            )
        }
        val bankRequest = createBankRequest(
            bankName = bankName,
            reference = reference,
            paymentExtra = paymentExtra,
            settlementAccount = settlementAccount
        ) ?: return@withContext VerifyEtClientResult.ServiceError(
            "The selected bank is not supported by verify.et."
        )
        bankRequest.validationError?.let {
            return@withContext VerifyEtClientResult.ServiceError(it)
        }

        val waitMs = if (bankRequest.bank == "telebirr") 8_000 else 5_000
        val body = try {
            val json = JSONObject()
                .put("bank", bankRequest.bank)
                .put(bankRequest.referenceField, reference)
                .put("settlementAccount", settlementAccount)
            bankRequest.extraField?.let { json.put(it, bankRequest.extraValue) }
            json.toString()
        } catch (_: JSONException) {
            return@withContext VerifyEtClientResult.ServiceError(
                "Could not prepare the verification request."
            )
        }
        val postRequest = VerifyEtHttpRequest(
            method = "POST",
            url = "$BASE_URL/api/verify?waitMs=$waitMs",
            headers = mapOf(
                "x-api-key" to apiKey,
                "Content-Type" to "application/json",
                "Accept" to "application/json",
                "Idempotency-Key" to newIdempotencyKey()
            ),
            body = body
        )

        val response = try {
            executeWithRateLimitRetry(postRequest)
        } catch (_: Exception) {
            return@withContext VerifyEtClientResult.ServiceError(
                "Could not reach verify.et. Check your connection and try again."
            )
        }
        handleSubmissionResponse(response, apiKey)
    }

    private suspend fun handleSubmissionResponse(
        response: VerifyEtHttpResponse,
        apiKey: String
    ): VerifyEtClientResult {
        return when (response.statusCode) {
            200 -> {
                when (val parsed = parsePayload(response.body)) {
                    is ParsedPayload.Complete -> VerifyEtClientResult.Completed(parsed.evidence)
                    is ParsedPayload.Pending -> poll(parsed.requestId, apiKey)
                    is ParsedPayload.Invalid -> VerifyEtClientResult.ServiceError(parsed.message)
                }
            }
            202 -> {
                val requestId = parseQueuedRequestId(response.body)
                    ?: return VerifyEtClientResult.ServiceError(
                        "verify.et queued the check without a usable status URL."
                    )
                poll(requestId, apiKey)
            }
            402 -> VerifyEtClientResult.ServiceError(
                "Free verify.et checks are used up. Use the manual check or add credits."
            )
            429 -> rateLimitMessage(response)
            503 -> {
                val requestId = parseQueuedRequestId(response.body)
                if (requestId == null) {
                    VerifyEtClientResult.ServiceError(
                        "verify.et is temporarily busy. Try again after 5 seconds."
                    )
                } else {
                    poll(requestId, apiKey)
                }
            }
            else -> VerifyEtClientResult.ServiceError(
                errorMessage(response, "verify.et returned HTTP ${response.statusCode}.")
            )
        }
    }

    private suspend fun poll(requestId: String, apiKey: String): VerifyEtClientResult {
        val request = VerifyEtHttpRequest(
            method = "GET",
            url = "$BASE_URL/api/verify/$requestId",
            headers = mapOf(
                "x-api-key" to apiKey,
                "Accept" to "application/json"
            )
        )
        repeat(MAX_POLL_ATTEMPTS) {
            wait(POLL_INTERVAL_MS)
            val response = try {
                transport.execute(request)
            } catch (_: Exception) {
                return VerifyEtClientResult.ServiceError(
                    "Network error while checking verify.et status. Try again."
                )
            }
            val retryResponse = if (response.statusCode == 429) {
                val retryAfterSeconds = response.header("Retry-After")?.toLongOrNull()
                if (retryAfterSeconds != null && retryAfterSeconds in 0..30) {
                    wait(retryAfterSeconds * 1_000)
                    try {
                        transport.execute(request)
                    } catch (_: Exception) {
                        return VerifyEtClientResult.ServiceError(
                            "Network error while retrying the verify.et status check."
                        )
                    }
                } else {
                    return rateLimitMessage(response)
                }
            } else {
                response
            }
            when (retryResponse.statusCode) {
                200 -> when (val parsed = parsePayload(retryResponse.body)) {
                    is ParsedPayload.Complete -> return VerifyEtClientResult.Completed(parsed.evidence)
                    is ParsedPayload.Pending -> Unit
                    is ParsedPayload.Invalid -> return VerifyEtClientResult.ServiceError(parsed.message)
                }
                202 -> Unit
                402 -> return VerifyEtClientResult.ServiceError(
                    "Free verify.et checks are used up. Use the manual check or add credits."
                )
                429 -> return rateLimitMessage(retryResponse)
                503 -> return VerifyEtClientResult.ServiceError(
                    "verify.et is temporarily unavailable. Try again after 5 seconds."
                )
                else -> return VerifyEtClientResult.ServiceError(
                    errorMessage(
                        retryResponse,
                        "Could not read verify.et status (HTTP ${retryResponse.statusCode})."
                    )
                )
            }
        }
        return VerifyEtClientResult.ServiceError(
            "verify.et is still processing after 30 seconds. Use Check now to try again."
        )
    }

    private suspend fun executeWithRateLimitRetry(
        request: VerifyEtHttpRequest
    ): VerifyEtHttpResponse {
        val response = transport.execute(request)
        if (response.statusCode != 429) return response
        val retryAfterSeconds = response.header("Retry-After")?.toLongOrNull()
            ?: return response
        if (retryAfterSeconds !in 0..30) return response
        wait(retryAfterSeconds * 1_000)
        return transport.execute(request)
    }

    private fun rateLimitMessage(response: VerifyEtHttpResponse): VerifyEtClientResult.ServiceError {
        val retryAfter = response.header("Retry-After")?.let { "$it seconds" } ?: "the indicated delay"
        return VerifyEtClientResult.ServiceError(
            "verify.et rate limit reached. Try again after $retryAfter."
        )
    }

    private fun errorMessage(response: VerifyEtHttpResponse, fallback: String): String =
        try {
            val root = JSONObject(response.body)
            root.optString("message").takeIf(String::isNotBlank)
                ?: root.optJSONObject("error")?.optString("message")
                    ?.takeIf(String::isNotBlank)
                ?: fallback
        } catch (_: JSONException) {
            fallback
        }

    private fun parseQueuedRequestId(body: String): String? {
        val root = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return null
        }
        val statusUrl = root.optString("statusUrl").ifBlank {
            root.optJSONObject("links")?.optString("statusUrl").orEmpty()
        }
        if (!statusUrl.contains("/api/verify/")) return null
        val idFromUrl = statusUrl.substringAfterLast('/').substringBefore('?')
        val requestId = root.optString("requestId").takeIf(String::isNotBlank) ?: idFromUrl
        return requestId.takeIf { REQUEST_ID_REGEX.matches(it) }
    }

    private fun parsePayload(body: String): ParsedPayload {
        val root = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return ParsedPayload.Invalid("verify.et returned malformed JSON.")
        }

        val verification = root.optJSONObject("verification")
        val item = firstResultItem(root.opt("data"))
        val processingStatus = item?.optString("processingStatus")
            ?.takeIf(String::isNotBlank)
            ?: verification?.optString("processingStatus").orEmpty()
        val status = item?.optString("status")
            ?.takeIf(String::isNotBlank)
            ?: verification?.optString("status").orEmpty()
        val requestId = root.optString("requestId").takeIf(String::isNotBlank)
            ?: verification?.optString("requestId")?.takeIf(String::isNotBlank)

        val terminal = processingStatus.equals("completed", ignoreCase = true) ||
            status.lowercase() in TERMINAL_STATUSES
        val verified = readBoolean(item, "verified") ?: readBoolean(verification, "verified")
        if (!terminal && verified != true && status.lowercase() in PENDING_STATUSES) {
            return ParsedPayload.Pending(requestId.orEmpty())
        }
        if (!terminal && verified == null) {
            if (requestId != null) return ParsedPayload.Pending(requestId)
            return ParsedPayload.Invalid("verify.et returned no verification result.")
        }

        val settlementMatchValue = item?.opt("settlementAccountMatch")
            ?: root.opt("settlementAccountMatch")
        val settlementMatchObject = settlementMatchValue as? JSONObject
        val settlementMatched = when (settlementMatchValue) {
            is Boolean -> settlementMatchValue
            is JSONObject -> readBoolean(settlementMatchValue, "matched")
                ?: readBoolean(settlementMatchValue, "isMatch")
            else -> null
        }
        val evidence = VerifyEtEvidence(
            verified = verified,
            amount = readAmount(item, "amount"),
            receiverAccount = item?.optString("receiverAccount")
                ?.takeIf(String::isNotBlank)
                ?: settlementMatchObject?.optString("receiverAccount")
                    ?.takeIf(String::isNotBlank)
                ?: root.optString("receiverAccount").takeIf(String::isNotBlank),
            settlementAccountMatched = settlementMatched
        )
        return ParsedPayload.Complete(evidence)
    }

    private fun firstResultItem(data: Any?): JSONObject? = when (data) {
        is JSONArray -> data.optJSONObject(0)
        is JSONObject -> data
        else -> null
    }

    private fun readBoolean(json: JSONObject?, key: String): Boolean? =
        if (json == null || !json.has(key) || json.isNull(key)) {
            null
        } else {
            try {
                json.getBoolean(key)
            } catch (_: JSONException) {
                null
            }
        }

    private fun readAmount(json: JSONObject?, key: String): Double? {
        if (json == null || !json.has(key) || json.isNull(key)) return null
        return when (val amount = json.opt(key)) {
            is Number -> amount.toDouble()
            is String -> amount.toDoubleOrNull()
            else -> null
        }
    }

    private fun createBankRequest(
        bankName: String,
        reference: String,
        paymentExtra: String?,
        settlementAccount: String
    ): BankRequest? {
        val bank = bankName.lowercase().replace(" ", "")
        return when (bank) {
            "cbe" -> {
                val legacyCbe = reference.startsWith("FT", ignoreCase = true)
                val accountSuffix = settlementAccount.filter(Char::isDigit).takeLast(8)
                BankRequest(
                    bank = "cbe",
                    referenceField = "reference",
                    extraField = if (legacyCbe && accountSuffix.isNotEmpty()) "accountSuffix" else null,
                    extraValue = accountSuffix
                )
            }
            "boa", "bankofabyssinia" -> BankRequest(
                bank = "boa",
                referenceField = "referenceNumber",
                extraField = "accountSuffix",
                extraValue = paymentExtra?.filter(Char::isDigit)?.takeLast(5),
                validationError = if (paymentExtra.isNullOrBlank()) {
                    "Bank of Abyssinia needs the sender account's last 5 digits from the receipt, or use the manual check."
                } else {
                    null
                }
            )
            "telebirr" -> BankRequest("telebirr", "transactionNumber")
            "mpesa", "m-pesa" -> BankRequest("mpesa", "transactionNumber")
            "cbebirr" -> BankRequest(
                bank = "cbebirr",
                referenceField = "receiptNumber",
                extraField = "phoneNumber",
                extraValue = paymentExtra,
                validationError = if (paymentExtra.isNullOrBlank()) {
                    "CBE Birr needs the sender phone number shown on the receipt, or use the manual check."
                } else {
                    null
                }
            )
            "dashen" -> BankRequest("dashen", "referenceNumber")
            "awash" -> BankRequest("awash", "referenceNumber")
            else -> null
        }
    }

    private data class BankRequest(
        val bank: String,
        val referenceField: String,
        val extraField: String? = null,
        val extraValue: String? = null,
        val validationError: String? = null
    )

    private sealed interface ParsedPayload {
        data class Complete(val evidence: VerifyEtEvidence) : ParsedPayload
        data class Pending(val requestId: String) : ParsedPayload
        data class Invalid(val message: String) : ParsedPayload
    }

    companion object {
        private const val BASE_URL = "https://verify.et"
        private const val POLL_INTERVAL_MS = 2_000L
        private const val MAX_POLL_ATTEMPTS = 15
        private val REQUEST_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,128}$")
        private val PENDING_STATUSES = setOf("pending", "queued", "running")
        private val TERMINAL_STATUSES = setOf("success", "failed", "not_found", "completed")
    }

}
