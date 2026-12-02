package com.varzden.gymtracker.testing

import com.varzden.gymtracker.data.backup.BackupFiles
import java.io.IOException

/** Keeps "files" in a map keyed by location. */
class FakeBackupFiles : BackupFiles {
    val files = mutableMapOf<String, String>()
    var failWrites = false

    override suspend fun write(location: String, content: String) {
        if (failWrites) throw IOException("disk full")
        files[location] = content
    }

    override suspend fun read(location: String): String =
        files[location] ?: throw IOException("no such file: $location")
}
