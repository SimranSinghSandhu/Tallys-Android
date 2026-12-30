package com.simran.tallys.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochMs: Long,
    val userId: String,
    val phone: String?
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() + 60_000L >= expiresAtEpochMs
}

class SupabaseException(message: String) : Exception(message)

/**
 * Zero-dependency async client for Supabase Auth, PostgREST, and Storage.
 * Works seamlessly with `sb_publishable_...` keys and legacy JWT anon keys.
 */
object SupabaseClient {
    private const val PREFS_NAME = "tallys_supabase_session"
    private const val KEY_ACCESS = "access_token"
    private const val KEY_REFRESH = "refresh_token"
    private const val KEY_EXPIRES_AT = "expires_at"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_PHONE = "phone"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var currentSession: SupabaseSession? = null
        private set

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val access = prefs.getString(KEY_ACCESS, null)
        val refresh = prefs.getString(KEY_REFRESH, null)
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        val userId = prefs.getString(KEY_USER_ID, null)
        val phone = prefs.getString(KEY_PHONE, null)
        currentSession = if (access != null && refresh != null && userId != null) {
            SupabaseSession(access, refresh, expiresAt, userId, phone)
        } else {
            null
        }
    }

    val isAuthenticated: Boolean
        get() = currentSession != null

    private fun persistSession(session: SupabaseSession?) {
        currentSession = session
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        prefs.edit().apply {
            if (session == null) {
                clear()
            } else {
                putString(KEY_ACCESS, session.accessToken)
                putString(KEY_REFRESH, session.refreshToken)
                putLong(KEY_EXPIRES_AT, session.expiresAtEpochMs)
                putString(KEY_USER_ID, session.userId)
                putString(KEY_PHONE, session.phone)
            }
            apply()
        }
    }

    // ---- Phone OTP Auth ----

    suspend fun sendPhoneOtp(phone: String) = withContext(Dispatchers.IO) {
        val url = "${SupabaseConfig.PROJECT_URL}/auth/v1/otp"
        val body = JSONObject().put("phone", phone).toString()
        execute(url, "POST", bearerToken = null, bodyBytes = body.toByteArray(Charsets.UTF_8))
        Unit
    }

    suspend fun verifyPhoneOtp(phone: String, token: String): SupabaseSession =
        withContext(Dispatchers.IO) {
            val url = "${SupabaseConfig.PROJECT_URL}/auth/v1/verify"
            val body = JSONObject()
                .put("phone", phone)
                .put("token", token)
                .put("type", "sms")
                .toString()
            val bytes = execute(url, "POST", bearerToken = null, bodyBytes = body.toByteArray(Charsets.UTF_8))
            val session = parseAuthResponse(String(bytes, Charsets.UTF_8))
            persistSession(session)
            session
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val token = currentSession?.accessToken
        if (token != null) {
            runCatching {
                execute(
                    url = "${SupabaseConfig.PROJECT_URL}/auth/v1/logout",
                    method = "POST",
                    bearerToken = token
                )
            }
        }
        persistSession(null)
    }

    suspend fun validSession(): SupabaseSession = withContext(Dispatchers.IO) {
        val session = currentSession ?: throw SupabaseException("Please sign in again.")
        if (!session.isExpired) return@withContext session

        val url = "${SupabaseConfig.PROJECT_URL}/auth/v1/token?grant_type=refresh_token"
        val body = JSONObject().put("refresh_token", session.refreshToken).toString()
        val bytes = execute(url, "POST", bearerToken = null, bodyBytes = body.toByteArray(Charsets.UTF_8))
        val refreshed = parseAuthResponse(String(bytes, Charsets.UTF_8))
        persistSession(refreshed)
        refreshed
    }

    // ---- PostgREST Helpers ----

    suspend fun getArray(
        table: String,
        query: Map<String, String> = emptyMap()
    ): JSONArray = withContext(Dispatchers.IO) {
        val session = validSession()
        val qs = if (query.isEmpty()) "" else {
            "?" + query.entries.joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
            }
        }
        val url = "${SupabaseConfig.PROJECT_URL}/rest/v1/$table$qs"
        val bytes = execute(url, "GET", bearerToken = session.accessToken)
        JSONArray(String(bytes, Charsets.UTF_8))
    }

    suspend fun upsert(
        table: String,
        rows: JSONArray,
        onConflict: String = "id"
    ) = withContext(Dispatchers.IO) {
        if (rows.length() == 0) return@withContext
        val session = validSession()
        val url = "${SupabaseConfig.PROJECT_URL}/rest/v1/$table?on_conflict=${URLEncoder.encode(onConflict, "UTF-8")}"
        execute(
            url = url,
            method = "POST",
            bearerToken = session.accessToken,
            bodyBytes = rows.toString().toByteArray(Charsets.UTF_8),
            extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
        )
        Unit
    }

    suspend fun delete(table: String, id: String) = withContext(Dispatchers.IO) {
        val session = validSession()
        val url = "${SupabaseConfig.PROJECT_URL}/rest/v1/$table?id=eq.${URLEncoder.encode(id, "UTF-8")}"
        execute(url, "DELETE", bearerToken = session.accessToken)
        Unit
    }

    // ---- Storage Helpers (Receipt Photos) ----

    suspend fun uploadReceipt(expenseId: String, jpegBytes: ByteArray): String =
        withContext(Dispatchers.IO) {
            val session = validSession()
            val path = "${session.userId}/$expenseId.jpg"
            val url = "${SupabaseConfig.PROJECT_URL}/storage/v1/object/${SupabaseConfig.RECEIPTS_BUCKET}/$path"
            execute(
                url = url,
                method = "POST",
                bearerToken = session.accessToken,
                contentType = "image/jpeg",
                bodyBytes = jpegBytes,
                extraHeaders = mapOf("x-upsert" to "true")
            )
            path
        }

    suspend fun downloadReceipt(path: String): ByteArray = withContext(Dispatchers.IO) {
        val session = validSession()
        val url = "${SupabaseConfig.PROJECT_URL}/storage/v1/object/${SupabaseConfig.RECEIPTS_BUCKET}/$path"
        execute(url, "GET", bearerToken = session.accessToken)
    }

    // ---- HTTP Core ----

    private fun execute(
        url: String,
        method: String,
        bearerToken: String?,
        contentType: String = "application/json",
        bodyBytes: ByteArray? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): ByteArray {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("Accept", "application/json")
            if (bearerToken != null) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            if (bodyBytes != null) {
                doOutput = true
                outputStream.use { it.write(bodyBytes) }
            }
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val responseBytes = stream?.use { input ->
            val out = ByteArrayOutputStream()
            input.copyTo(out)
            out.toByteArray()
        } ?: ByteArray(0)
        conn.disconnect()

        if (code !in 200..299) {
            val text = String(responseBytes, Charsets.UTF_8)
            val parsed = runCatching {
                val json = JSONObject(text)
                when {
                    json.has("msg") -> json.getString("msg")
                    json.has("message") -> json.getString("message")
                    json.has("error_description") -> json.getString("error_description")
                    json.has("error") -> json.getString("error")
                    else -> null
                }
            }.getOrNull()
            throw SupabaseException(parsed ?: "Request failed ($code).")
        }
        return responseBytes
    }

    private fun parseAuthResponse(raw: String): SupabaseSession {
        val json = JSONObject(raw)
        val user = json.getJSONObject("user")
        val expiresInSec = json.optLong("expires_in", 3600L)
        return SupabaseSession(
            accessToken = json.getString("access_token"),
            refreshToken = json.getString("refresh_token"),
            expiresAtEpochMs = System.currentTimeMillis() + expiresInSec * 1000L,
            userId = user.getString("id"),
            phone = if (user.isNull("phone")) null else user.optString("phone")
        )
    }
}
