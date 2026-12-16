package com.wb.culinaryfit.data.api

import android.content.Context
import androidx.core.content.edit
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Keeps the JSESSIONID (and any other cookies) across app restarts so the phone stays signed in.
 * Cookies are stored per host as their Set-Cookie strings and re-parsed on load.
 */
class PersistentCookieJar(context: Context) : CookieJar {

    private val prefs = context.getSharedPreferences("cookies", Context.MODE_PRIVATE)

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val merged = (load(url).filterNot { old -> cookies.any { it.name == old.name } } + cookies)
            .filter { it.expiresAt > System.currentTimeMillis() }
        prefs.edit { putStringSet(url.host, merged.map { it.toString() }.toSet()) }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = load(url).filter { it.matches(url) }

    fun clear() = prefs.edit { clear() }

    private fun load(url: HttpUrl): List<Cookie> =
        prefs.getStringSet(url.host, emptySet()).orEmpty()
            .mapNotNull { Cookie.parse(url, it) }
            .filter { it.expiresAt > System.currentTimeMillis() }
}
