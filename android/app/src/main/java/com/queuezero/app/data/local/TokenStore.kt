package com.queuezero.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.queuezero.app.data.remote.LoginSession
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.queueZeroDataStore by preferencesDataStore(name = "queuezero_prefs")

/** Keeps the login tokens on the device, encrypted. */
class TokenStore(
    private val context: Context,
    private val cipher: TokenCipher
) : LoginSession {

    private val tokenKey = stringPreferencesKey("access_token_encrypted")
    private val refreshTokenKey = stringPreferencesKey("refresh_token_encrypted")

    /** Emits the access token, or null when logged out (or when it cannot be decrypted). */
    val token: Flow<String?> = read(tokenKey)

    suspend fun save(accessToken: String, refreshToken: String) {
        context.queueZeroDataStore.edit {
            it[tokenKey] = cipher.encrypt(accessToken)
            it[refreshTokenKey] = cipher.encrypt(refreshToken)
        }
    }

    suspend fun clear() {
        context.queueZeroDataStore.edit {
            it.remove(tokenKey)
            it.remove(refreshTokenKey)
        }
    }

    suspend fun currentRefreshToken(): String? = read(refreshTokenKey).first()

    // The functions below are for the network interceptor, which already runs on a background thread.

    override fun accessToken(): String? = runBlocking { token.first() }

    override fun refreshToken(): String? = runBlocking { currentRefreshToken() }

    override fun renewed(accessToken: String) {
        runBlocking {
            context.queueZeroDataStore.edit {
                // If the user logged out during the renewal, stay logged out.
                if (refreshTokenKey in it) it[tokenKey] = cipher.encrypt(accessToken)
            }
        }
    }

    override fun ended() = runBlocking { clear() }

    private fun read(key: Preferences.Key<String>): Flow<String?> = context.queueZeroDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs[key]?.let { cipher.decrypt(it) } }
}
