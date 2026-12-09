package com.kraftstudio.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class ProjectStore(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val projectsDir: File
        get() = File(context.filesDir, "projects").apply { mkdirs() }

    private val mediaDir: File
        get() = File(context.filesDir, "media").apply { mkdirs() }

    fun list(): List<Project> {
        val files = projectsDir.listFiles { file -> file.extension == "json" } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching { json.decodeFromString<Project>(file.readText()) }.getOrNull()
        }.sortedByDescending { it.updatedAt }
    }

    fun load(id: String): Project? {
        val file = File(projectsDir, "$id.json")
        if (!file.exists()) return null
        return runCatching { json.decodeFromString<Project>(file.readText()) }.getOrNull()
    }

    fun save(project: Project) {
        val stamped = project.copy(updatedAt = System.currentTimeMillis())
        File(projectsDir, "${project.id}.json").writeText(json.encodeToString(Project.serializer(), stamped))
    }

    fun delete(id: String) {
        File(projectsDir, "$id.json").delete()
    }

    fun importMedia(uri: Uri): Pair<String, String>? {
        return runCatching {
            val name = displayName(uri) ?: "file-${UUID.randomUUID().toString().take(6)}"
            val safeName = "${UUID.randomUUID()}-${name.substringAfterLast('/')}"
            val target = File(mediaDir, safeName)
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                target.outputStream().use { sink -> source.copyTo(sink) }
            }
            target.absolutePath to name
        }.getOrNull()
    }

    private fun displayName(uri: Uri): String? {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return it.getString(index)
            }
        }
        return uri.lastPathSegment
    }
}
