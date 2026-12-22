package com.wb.culinaryfit.data.api

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class GoogleLoginRequest(val idToken: String)

@Serializable
data class UserDto(val id: String, val email: String, val displayName: String)

interface AuthApi {
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): UserDto

    /** Exchanges a Google ID token from "Sign in with Google" for a session. */
    @POST("api/v1/auth/google")
    suspend fun loginWithGoogle(@Body request: GoogleLoginRequest): UserDto

    @GET("api/v1/auth/me")
    suspend fun me(): UserDto

    @POST("api/v1/auth/logout")
    suspend fun logout()
}
