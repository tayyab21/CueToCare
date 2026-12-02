package com.cuetocare.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads the question bank.
 * 1. Bundled copy in assets/questions.json (always available offline).
 * 2. A newer downloaded copy in internal storage, if one exists.
 * 3. [refresh] downloads from CONTENT_URL when it is configured and the remote version is newer.
 */
class ContentRepository(private val context: Context, private val contentUrl: String) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheFile get() = File(context.filesDir, "questions.json")

    suspend fun load(): QuestionBank = withContext(Dispatchers.IO) {
        val bundled = context.assets.open("questions.json").bufferedReader().use { json.decodeFromString<QuestionBank>(it.readText()) }
        val cached = runCatching { json.decodeFromString<QuestionBank>(cacheFile.readText()) }.getOrNull()
        if (cached != null && cached.version > bundled.version) cached else bundled
    }

    /** Returns a newer bank if one was downloaded, otherwise null. Never throws. */
    suspend fun refresh(currentVersion: Int): QuestionBank? = withContext(Dispatchers.IO) {
        if (contentUrl.isBlank()) return@withContext null
        runCatching {
            val conn = (URL(contentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val remote = json.decodeFromString<QuestionBank>(text)
                if (remote.version > currentVersion && remote.items.isNotEmpty()) {
                    cacheFile.writeText(text)
                    remote
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
