package com.queuezero.app.data.remote

import java.io.IOException
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** The stored login, as the interceptor needs it. */
interface LoginSession {
    fun accessToken(): String?
    fun refreshToken(): String?
    fun renewed(accessToken: String)
    fun ended()
}

/**
 * Adds "Authorization: Bearer <token>" to every call except the ones that log in or out.
 * If the server answers 401 because the token expired, it is renewed once and the call is repeated.
 * Only when the renewal is refused too is the user logged out.
 */
class AuthInterceptor(
    private val session: LoginSession,
    private val json: Json
) : Interceptor {

    private val renewalLock = Any()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath in PATHS_WITHOUT_TOKEN) return chain.proceed(request)

        val token = session.accessToken() ?: return chain.proceed(request)
        val response = chain.proceed(request.withToken(token)).detachIfUnauthorized()
        if (response.code != 401) return response

        val newToken = renew(chain, rejected = token) ?: return response
        return chain.proceed(request.withToken(newToken))
    }

    /** Several calls can fail together: the first one renews and the others reuse its token. */
    private fun renew(chain: Interceptor.Chain, rejected: String): String? =
        synchronized(renewalLock) {
            val current = session.accessToken()
            if (current != rejected) return current

            val refreshToken = session.refreshToken()
            if (refreshToken == null) {
                session.ended()
                return null
            }
            val body = json.encodeToString(RefreshRequest(refreshToken))
            val request = Request.Builder()
                .url(chain.request().url.resolve(REFRESH_PATH)!!)
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            chain.proceed(request).use { response ->
                if (response.code == 401) {
                    session.ended()
                    return null
                }
                // The server has a problem, but the login may still be good: keep it.
                if (!response.isSuccessful) throw IOException("Login renewal failed (${response.code})")
                val renewed = json.decodeFromString<TokenResponse>(response.body!!.string())
                session.renewed(renewed.accessToken)
                renewed.accessToken
            }
        }

    private fun Request.withToken(token: String) =
        newBuilder().header("Authorization", "Bearer $token").build()

    /** OkHttp only allows a second call once the first answer has been read completely. */
    private fun Response.detachIfUnauthorized(): Response {
        if (code != 401) return this
        val type = body?.contentType()
        val bytes = use { it.body?.bytes() ?: ByteArray(0) }
        return newBuilder().body(bytes.toResponseBody(type)).build()
    }

    private companion object {
        const val REFRESH_PATH = "/api/auth/refresh"
        val PATHS_WITHOUT_TOKEN =
            setOf("/api/auth/login", "/api/auth/register", "/api/auth/logout", REFRESH_PATH)
    }
}
