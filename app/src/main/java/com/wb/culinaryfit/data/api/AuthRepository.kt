package com.wb.culinaryfit.data.api

import com.wb.culinaryfit.data.local.JsonCache
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val cookies: PersistentCookieJar,
    private val cache: JsonCache,
) {
    suspend fun login(email: String, password: String): UserDto = api.login(LoginRequest(email, password))

    suspend fun loginWithGoogle(idToken: String): UserDto = api.loginWithGoogle(GoogleLoginRequest(idToken))

    /** The signed-in user, or null when the saved session is missing or expired. */
    suspend fun currentUser(): UserDto? = try {
        api.me()
    } catch (e: HttpException) {
        if (e.code() == 401) null else throw e
    }

    suspend fun logout() {
        runCatching { api.logout() }
        cookies.clear()
        cache.clear()
    }
}
