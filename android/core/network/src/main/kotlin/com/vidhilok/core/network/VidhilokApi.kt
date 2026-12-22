package com.vidhilok.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Thrown when the server answers with an error status. */
class ApiException(val status: Int, val code: String?) : IOException("HTTP $status ${code.orEmpty()}")

@Serializable
data class MeUser(
    val id: String,
    val role: String,
    val status: String,
    val language: String,
    val city: String? = null,
    @SerialName("city_tier") val cityTier: String? = null,
)

@Serializable
data class MeResponse(
    val registered: Boolean,
    val user: MeUser? = null,
    @SerialName("google_name") val googleName: String? = null,
)

@Serializable
private data class ErrorBody(val error: String? = null)

/**
 * Client for the Vidhilok API (Cloudflare Worker).
 * Every protected call sends the Firebase login token as `Authorization: Bearer …`.
 */
class VidhilokApi(
    private val baseUrl: String,
    private val client: OkHttpClient = defaultClient(),
) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    suspend fun me(idToken: String): MeResponse = get("/v1/me", idToken)

    private suspend inline fun <reified T> get(path: String, idToken: String?): T = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .apply { if (idToken != null) header("Authorization", "Bearer $idToken") }
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val code = runCatching { json.decodeFromString<ErrorBody>(body).error }.getOrNull()
                throw ApiException(response.code, code)
            }
            json.decodeFromString<T>(body)
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
