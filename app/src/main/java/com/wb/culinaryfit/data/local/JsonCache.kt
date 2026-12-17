package com.wb.culinaryfit.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Last good server response per key, as JSON files, so screens still open offline. */
@Singleton
class JsonCache @Inject constructor(@ApplicationContext context: Context, private val json: Json) {

    private val dir = File(context.cacheDir, "api").apply { mkdirs() }

    suspend fun <T> get(key: String, serializer: KSerializer<T>): T? = withContext(Dispatchers.IO) {
        file(key).takeIf { it.exists() }?.let { runCatching { json.decodeFromString(serializer, it.readText()) }.getOrNull() }
    }

    suspend fun <T> put(key: String, serializer: KSerializer<T>, value: T) = withContext(Dispatchers.IO) {
        file(key).writeText(json.encodeToString(serializer, value))
    }

    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }

    private fun file(key: String) = File(dir, key.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")
}
