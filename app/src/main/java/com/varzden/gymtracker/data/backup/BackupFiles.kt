package com.varzden.gymtracker.data.backup

import android.content.Context
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Reads and writes backup text at a location the user picked. The location is the string form
 * of a content URI so that ViewModels and tests never touch Android's [Uri] directly.
 */
interface BackupFiles {
    suspend fun write(location: String, content: String)
    suspend fun read(location: String): String
}

class ContentResolverBackupFiles(private val context: Context) : BackupFiles {

    override suspend fun write(location: String, content: String) = withContext(Dispatchers.IO) {
        val uri = location.toUri()
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Cannot open $location for writing")
        stream.bufferedWriter().use { it.write(content) }
    }

    override suspend fun read(location: String): String = withContext(Dispatchers.IO) {
        val uri = location.toUri()
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open $location for reading")
        stream.bufferedReader().use { it.readText() }
    }
}
