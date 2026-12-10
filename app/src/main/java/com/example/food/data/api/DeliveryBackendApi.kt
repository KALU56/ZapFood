package com.example.food.data.api

import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * DeliveryBackendApi — HTTP client for Delivery 9 automatic driver assignment.
 * Sends the signed-in user's Firebase ID token in the Authorization header.
 * Kept separate from [PaymentBackendApi] so payment code remains untouched.
 */
class DeliveryBackendApi(
    private val baseUrl: String = PaymentBackendApi.DEFAULT_BASE_URL,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    data class AutoAssignResult(
        val status: String = "",
        val offeredToDriverId: String? = null,
        val action: String = ""
    )

    suspend fun autoAssignDriver(orderId: String): Result<AutoAssignResult> = withContext(Dispatchers.IO) {
        try {
            val currentUser = auth.currentUser
                ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
            val idToken = currentUser.getIdToken(false).await().token
                ?: return@withContext Result.failure(IllegalStateException("Missing auth token"))

            val emptyBody = "{}".toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/delivery/$orderId/auto-assign")
                .addHeader("Authorization", "Bearer $idToken")
                .post(emptyBody)
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = try {
                        gson.fromJson(raw, JsonObject::class.java)?.get("detail")?.asString
                    } catch (_: Exception) {
                        null
                    }
                    return@withContext Result.failure(
                        IOException(detail ?: "Auto-assign failed (${response.code})")
                    )
                }
                val json = try {
                    gson.fromJson(raw, JsonObject::class.java)
                } catch (_: Exception) {
                    null
                }
                val result = AutoAssignResult(
                    status = json?.get("status")?.asString ?: "",
                    offeredToDriverId = json?.get("offeredToDriverId")?.takeIf { !it.isJsonNull }?.asString,
                    action = json?.get("action")?.asString ?: ""
                )
                Result.success(result)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
