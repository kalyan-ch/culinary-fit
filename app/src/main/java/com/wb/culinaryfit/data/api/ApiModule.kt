package com.wb.culinaryfit.data.api

import android.content.Context
import com.wb.culinaryfit.data.local.SettingsStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    @Provides @Singleton
    fun cookieJar(@ApplicationContext context: Context) = PersistentCookieJar(context)

    @Provides @Singleton
    fun okHttp(settings: SettingsStore, cookies: PersistentCookieJar): OkHttpClient =
        OkHttpClient.Builder()
            .cookieJar(cookies)
            // The server URL is a user setting, so point each request at the current one.
            .addInterceptor { chain ->
                val server = runBlocking { settings.serverUrlNow() }.toHttpUrl()
                val url = chain.request().url.newBuilder()
                    .scheme(server.scheme).host(server.host).port(server.port).build()
                chain.proceed(chain.request().newBuilder().url(url).build())
            }
            .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            .build()

    @Provides @Singleton
    fun json() = Json { ignoreUnknownKeys = true }

    @Provides @Singleton
    fun retrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl("http://placeholder/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides @Singleton
    fun authApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides @Singleton
    fun culinaryApi(retrofit: Retrofit): CulinaryApi = retrofit.create(CulinaryApi::class.java)
}
