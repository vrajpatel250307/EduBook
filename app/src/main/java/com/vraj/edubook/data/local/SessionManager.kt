package com.vraj.edubook.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val USER_UID      = stringPreferencesKey("user_uid")
        val USER_ID       = longPreferencesKey("user_id")
        val USER_NAME     = stringPreferencesKey("user_name")
        val USER_EMAIL    = stringPreferencesKey("user_email")
        val USER_ROLE     = stringPreferencesKey("user_role")
        val ACCESS_TOKEN  = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }

    suspend fun saveSession(
        uid: String, 
        name: String, 
        email: String, 
        role: String = "user",
        accessToken: String? = null,
        refreshToken: String? = null
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.USER_UID]   = uid
            prefs[Keys.USER_ID]    = 0L
            prefs[Keys.USER_NAME]  = name
            prefs[Keys.USER_EMAIL] = email
            prefs[Keys.USER_ROLE]  = role
            if (accessToken != null) prefs[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken != null) prefs[Keys.REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun updateAccessToken(token: String) {
        dataStore.edit { it[Keys.ACCESS_TOKEN] = token }
    }

    suspend fun clearSession() {
        dataStore.edit { it.clear() }
    }

    fun getUserUid(): Flow<String?>    = dataStore.data.map { it[Keys.USER_UID] }
    fun getAccessToken(): Flow<String?> = dataStore.data.map { it[Keys.ACCESS_TOKEN] }
    fun getRefreshToken(): Flow<String?> = dataStore.data.map { it[Keys.REFRESH_TOKEN] }
    fun getUserId(): Flow<Long?>       = dataStore.data.map { it[Keys.USER_ID] }
    fun getUserName(): Flow<String?>   = dataStore.data.map { it[Keys.USER_NAME] }
    fun getUserEmail(): Flow<String?>  = dataStore.data.map { it[Keys.USER_EMAIL] }
    fun getUserRole(): Flow<String?>   = dataStore.data.map { it[Keys.USER_ROLE] }

    fun isLoggedIn(): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.USER_UID]?.isNotBlank() == true
    }
}
