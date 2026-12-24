package com.vidhilok.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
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
    val name: String? = null,
    val city: String? = null,
    @SerialName("city_tier") val cityTier: String? = null,
    val profession: String? = null,
    @SerialName("is_minor") val isMinor: Int = 0,
    /** Decrypted by the server for its owner only. */
    val phone: String? = null,
    /** The Google account's email, from the login token (not stored by the server). */
    val email: String? = null,
    val gender: String? = null,
    @SerialName("birth_year") val birthYear: Int? = null,
    @SerialName("native_place") val nativePlace: String? = null,
    val gotra: String? = null,
    /** False until every required profile field is filled. */
    val complete: Boolean = false,
    /** This login may hold a devotee account and a Panditji account (a short list on the server). */
    @SerialName("both_roles") val bothRoles: Boolean = false,
)

@Serializable
data class MeResponse(
    val registered: Boolean,
    val user: MeUser? = null,
    @SerialName("google_name") val googleName: String? = null,
    val email: String? = null,
)

@Serializable
data class CityName(val en: String, val hi: String)

@Serializable
data class CityDto(val id: String, val group: String, val name: CityName)

@Serializable
data class CitiesResponse(val cities: List<CityDto>)

@Serializable
data class ConsentDto(
    val reminders: Boolean,
    @SerialName("profession_analytics") val professionAnalytics: Boolean,
    @SerialName("app_analytics") val appAnalytics: Boolean,
    @SerialName("notice_version") val noticeVersion: String,
    @SerialName("accepted_at") val acceptedAt: Long,
)

@Serializable
data class RegisterRequest(
    val role: String,
    val language: String,
    val name: String? = null,
    val city: String? = null,
    val phone: String? = null,
    val gender: String? = null,
    @SerialName("birth_year") val birthYear: Int? = null,
    @SerialName("native_place") val nativePlace: String? = null,
    val gotra: String? = null,
    val profession: String? = null,
    val consent: ConsentDto,
    /** "Skip for now": only role, language and consent are needed; the details sent are still saved. */
    @SerialName("skip_details") val skipDetails: Boolean? = null,
)

/** Only the fields that are set (non-null) are sent and changed. An empty [gotra] clears it. */
@Serializable
data class UpdateMeRequest(
    val name: String? = null,
    val city: String? = null,
    val language: String? = null,
    val profession: String? = null,
    val phone: String? = null,
    val gender: String? = null,
    @SerialName("birth_year") val birthYear: Int? = null,
    @SerialName("native_place") val nativePlace: String? = null,
    val gotra: String? = null,
)

@Serializable
data class ServiceName(val mai: String, val hi: String, val en: String)

@Serializable
data class ServiceDto(
    val id: String,
    val kind: String,
    val name: ServiceName,
    @SerialName("duration_min") val durationMin: Int,
    val size: String,
    @SerialName("dakshina_paise") val dakshinaPaise: Int,
    @SerialName("kit_paise") val kitPaise: Int,
)

@Serializable
data class ServicesResponse(val tier: String, val services: List<ServiceDto>)

@Serializable
data class LangText(val mai: String? = null, val hi: String? = null, val en: String? = null)

@Serializable
data class BookSummaryDto(
    val id: String,
    val title: LangText,
    val collection: String = "general",
    val verses: Int,
    @SerialName("updated_at") val updatedAt: Long,
)

@Serializable
data class BooksResponse(val books: List<BookSummaryDto>)

@Serializable
data class VerseDto(
    val id: String,
    val n: Int,
    val kind: String,
    val original: String,
    val meaning: LangText? = null,
)

@Serializable
data class ChapterDto(val id: String, val n: Int, val title: LangText, val verses: List<VerseDto>)

@Serializable
data class BookDto(
    val id: String,
    val title: LangText,
    val about: LangText? = null,
    val credit: LangText? = null,
    val collection: String = "general",
    val source: String,
    @SerialName("checked_by") val checkedBy: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
)

@Serializable
data class BookResponse(val book: BookDto, val chapters: List<ChapterDto>)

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
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true }
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /**
     * [role] ("devotee" or "panditji") says which account is meant. It only matters for the few logins
     * that may hold both; everyone else always gets the one account they have.
     */
    suspend fun me(idToken: String, role: String? = null): MeResponse = call("GET", "/v1/me", idToken, role = role)

    suspend fun cities(): CitiesResponse = call("GET", "/v1/cities", null)

    /** Price list for a city tier ("patna", "bihar_other", "delhi_ncr"). Public. */
    suspend fun services(tier: String): ServicesResponse = call("GET", "/v1/services?tier=$tier", null)

    /** Published books (public). */
    suspend fun books(): BooksResponse = call("GET", "/v1/books", null)

    /** One whole book as JSON text, so the app can keep a copy for offline reading. */
    suspend fun bookJson(id: String): String = callText("GET", "/v1/books/$id")

    fun parseBook(text: String): BookResponse = json.decodeFromString(BookResponse.serializer(), text)

    suspend fun register(idToken: String, request: RegisterRequest): MeResponse =
        call("POST", "/v1/register", idToken, json.encodeToString(RegisterRequest.serializer(), request).toRequestBody(jsonType), request.role)

    suspend fun updateMe(idToken: String, request: UpdateMeRequest, role: String? = null): MeResponse =
        call("PATCH", "/v1/me", idToken, json.encodeToString(UpdateMeRequest.serializer(), request).toRequestBody(jsonType), role)

    private suspend inline fun <reified T> call(
        method: String,
        path: String,
        idToken: String?,
        body: RequestBody? = null,
        role: String? = null,
    ): T = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .method(method, body)
            .apply { if (idToken != null) header("Authorization", "Bearer $idToken") }
            .apply { if (role != null) header("X-Vidhilok-Role", role) }
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) {
                val code = runCatching { json.decodeFromString<ErrorBody>(text).error }.getOrNull()
                throw ApiException(response.code, code)
            }
            json.decodeFromString<T>(text)
        }
    }

    private suspend fun callText(method: String, path: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(baseUrl.trimEnd('/') + path).method(method, null)
            .header("Accept", "application/json").build()
        client.newCall(request).execute().use { response ->
            val text = response.body.string()
            if (!response.isSuccessful) {
                val code = runCatching { json.decodeFromString<ErrorBody>(text).error }.getOrNull()
                throw ApiException(response.code, code)
            }
            text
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
