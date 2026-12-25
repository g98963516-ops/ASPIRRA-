package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AuthCredentialsRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null,
)

@JsonClass(generateAdapter = true)
data class RecoverRequest(val email: String)

@JsonClass(generateAdapter = true)
data class SupabaseUser(
    val id: String,
    val email: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any>? = null,
)

@JsonClass(generateAdapter = true)
data class AuthSessionResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: SupabaseUser? = null,
    val msg: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
)

interface SupabaseRestApi {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: AuthCredentialsRequest,
    ): Response<AuthSessionResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body body: AuthCredentialsRequest,
    ): Response<AuthSessionResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Body body: RecoverRequest,
    ): Response<ResponseBody>

    @POST("auth/v1/logout")
    suspend fun logout(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
    ): Response<ResponseBody>

    @POST("rest/v1/{table}")
    suspend fun upsertRow(
        @Path("table") table: String,
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body jsonBody: okhttp3.RequestBody,
    ): Response<ResponseBody>

    @DELETE("rest/v1/{table}")
    suspend fun deleteRow(
        @Path("table") table: String,
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearer: String,
        @Query("id") idFilter: String,
    ): Response<ResponseBody>
}

sealed class RemoteResult<out T> {
    data class Success<T>(val data: T) : RemoteResult<T>()
    data class Failure(val message: String, val isConfigMissing: Boolean = false) : RemoteResult<Nothing>()
}

/**
 * Real Supabase Auth + PostgREST client.
 * Uses BuildConfig.SUPABASE_URL and BuildConfig.SUPABASE_ANON_KEY (publishable/anon key ONLY).
 * Never stores, embeds, or requests a Supabase service_role key.
 */
class SupabaseClient {
    private val baseUrlRaw: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = baseUrlRaw.startsWith("https://") &&
            anonKey.isNotEmpty() &&
            !anonKey.contains("YOUR_") &&
            !baseUrlRaw.contains("YOUR_")

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: SupabaseRestApi? by lazy {
        if (!isConfigured) return@lazy null
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("$baseUrlRaw/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseRestApi::class.java)
    }

    suspend fun signUp(email: String, password: String, fullName: String): RemoteResult<AuthSessionResponse> {
        val client = api ?: return RemoteResult.Failure(
            "Cloud backend is not configured yet. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets, or continue in Offline Workspace.",
            isConfigMissing = true,
        )
        return runCatching {
            val resp = client.signUp(
                apiKey = anonKey,
                body = AuthCredentialsRequest(
                    email = email.trim(),
                    password = password,
                    data = mapOf("full_name" to fullName.trim()),
                ),
            )
            if (resp.isSuccessful && resp.body() != null) {
                RemoteResult.Success(resp.body()!!)
            } else {
                RemoteResult.Failure(parseErrorMessage(resp.errorBody()?.string(), "Registration failed. Please check your details."))
            }
        }.getOrElse {
            RemoteResult.Failure("Unable to reach server. Please check your internet connection.")
        }
    }

    suspend fun signIn(email: String, password: String): RemoteResult<AuthSessionResponse> {
        val client = api ?: return RemoteResult.Failure(
            "Cloud backend is not configured yet. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets, or continue in Offline Workspace.",
            isConfigMissing = true,
        )
        return runCatching {
            val resp = client.signInWithPassword(
                apiKey = anonKey,
                body = AuthCredentialsRequest(email = email.trim(), password = password),
            )
            val body = resp.body()
            if (resp.isSuccessful && body?.accessToken != null && body.user != null) {
                RemoteResult.Success(body)
            } else {
                RemoteResult.Failure(parseErrorMessage(resp.errorBody()?.string(), "Invalid email or password."))
            }
        }.getOrElse {
            RemoteResult.Failure("Unable to reach server. Please check your internet connection.")
        }
    }

    suspend fun recoverPassword(email: String): RemoteResult<Unit> {
        val client = api ?: return RemoteResult.Failure(
            "Cloud backend is not configured yet. Configure Supabase keys to enable email password recovery.",
            isConfigMissing = true,
        )
        return runCatching {
            val resp = client.recoverPassword(anonKey, RecoverRequest(email.trim()))
            if (resp.isSuccessful) {
                RemoteResult.Success(Unit)
            } else {
                RemoteResult.Failure("Could not send recovery email right now. Please try again.")
            }
        }.getOrElse {
            RemoteResult.Failure("Network error. Please verify your connection.")
        }
    }

    suspend fun logout(accessToken: String): RemoteResult<Unit> {
        val client = api ?: return RemoteResult.Success(Unit)
        if (accessToken.isBlank()) return RemoteResult.Success(Unit)
        return runCatching {
            client.logout(anonKey, "Bearer $accessToken")
            RemoteResult.Success(Unit)
        }.getOrElse { RemoteResult.Success(Unit) }
    }

    suspend fun upsertRecord(table: String, payloadJson: String, accessToken: String): RemoteResult<Unit> {
        val client = api ?: return RemoteResult.Failure("Supabase not configured", isConfigMissing = true)
        if (accessToken.isBlank()) return RemoteResult.Failure("Not signed in")
        val safeTable = table.filter { it.isLetterOrDigit() || it == '_' }
        return runCatching {
            val body = payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            val resp = client.upsertRow(
                table = safeTable,
                apiKey = anonKey,
                bearer = "Bearer $accessToken",
                jsonBody = body,
            )
            if (resp.isSuccessful) RemoteResult.Success(Unit)
            else RemoteResult.Failure("Sync failed (${resp.code()})")
        }.getOrElse {
            RemoteResult.Failure("Network unavailable")
        }
    }

    suspend fun deleteRecord(table: String, recordId: String, accessToken: String): RemoteResult<Unit> {
        val client = api ?: return RemoteResult.Failure("Supabase not configured", isConfigMissing = true)
        if (accessToken.isBlank()) return RemoteResult.Failure("Not signed in")
        val safeTable = table.filter { it.isLetterOrDigit() || it == '_' }
        val safeId = recordId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        return runCatching {
            val resp = client.deleteRow(
                table = safeTable,
                apiKey = anonKey,
                bearer = "Bearer $accessToken",
                idFilter = "eq.$safeId",
            )
            if (resp.isSuccessful) RemoteResult.Success(Unit)
            else RemoteResult.Failure("Delete sync failed (${resp.code()})")
        }.getOrElse {
            RemoteResult.Failure("Network unavailable")
        }
    }

    private fun parseErrorMessage(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        return runCatching {
            val map = moshi.adapter(Map::class.java).fromJson(raw)
            (map?.get("error_description") ?: map?.get("msg") ?: map?.get("message"))?.toString()
                ?: fallback
        }.getOrDefault(fallback)
    }
}
