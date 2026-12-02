package com.cuetocare.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

/** Saves learner progress as a small JSON file on the device. */
class ProgressStore(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val file = File(context.filesDir, "progress.json")

    fun load(): Progress = runCatching { json.decodeFromString<Progress>(file.readText()) }.getOrDefault(Progress())

    fun save(progress: Progress) {
        val tmp = File(file.parentFile, "progress.json.tmp")
        tmp.writeText(json.encodeToString(progress))
        tmp.renameTo(file)
    }
}
