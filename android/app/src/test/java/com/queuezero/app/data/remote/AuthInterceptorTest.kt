package com.queuezero.app.data.remote

import java.io.IOException
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AuthInterceptorTest {

    private class Session(var access: String?, var refresh: String?) : LoginSession {
        override fun accessToken() = access
        override fun refreshToken() = refresh
        override fun renewed(accessToken: String) { access = accessToken }
        override fun ended() { access = null; refresh = null }
    }

    private val calls = mutableListOf<String>()
    private var refreshCode = 200

    /** A pretend server that only accepts the token "new". */
    private val server = Interceptor { chain ->
        val request = chain.request()
        calls += request.url.encodedPath
        val (code, body) = when {
            request.url.encodedPath == "/api/auth/refresh" -> refreshCode to
                """{"accessToken":"new","tokenType":"Bearer","expiresIn":1800,"refreshToken":"r"}"""
            request.header("Authorization") == "Bearer new" -> 200 to "ok"
            else -> 401 to "expired"
        }
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(code).message("test").body(body.toResponseBody()).build()
    }

    private fun get(session: Session): Pair<Int, String> {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(session, Json))
            .addInterceptor(server)
            .build()
        val request = Request.Builder().url("http://test/api/favorites").build()
        return client.newCall(request).execute().use { it.code to it.body!!.string() }
    }

    @Test
    fun anExpiredTokenIsRenewedAndTheCallRepeated() {
        val session = Session("old", "r")
        assertEquals(200 to "ok", get(session))
        assertEquals("new", session.access)
        assertEquals(listOf("/api/favorites", "/api/auth/refresh", "/api/favorites"), calls)
    }

    @Test
    fun aGoodTokenIsNotRenewed() {
        assertEquals(200 to "ok", get(Session("new", "r")))
        assertEquals(listOf("/api/favorites"), calls)
    }

    @Test
    fun aRefusedRenewalLogsOut() {
        refreshCode = 401
        val session = Session("old", "r")
        assertEquals(401 to "expired", get(session))
        assertEquals(null, session.access)
    }

    @Test
    fun aLoginFromBeforeThisVersionLogsOutWithoutARenewal() {
        val session = Session("old", refresh = null)
        assertEquals(401 to "expired", get(session))
        assertEquals(null, session.access)
        assertEquals(listOf("/api/favorites"), calls)
    }

    @Test
    fun aServerProblemDuringRenewalKeepsTheLogin() {
        refreshCode = 500
        val session = Session("old", "r")
        assertThrows(IOException::class.java) { get(session) }
        assertEquals("old", session.access)
    }
}
