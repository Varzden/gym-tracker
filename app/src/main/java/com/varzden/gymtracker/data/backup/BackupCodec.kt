package com.varzden.gymtracker.data.backup

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Thrown when a file is readable but is not a Gym Tracker backup this version understands. */
class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Converts between [BackupFile] and its JSON text form. Pure Kotlin, no Android dependencies. */
object BackupCodec {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(backup: BackupFile): String = json.encodeToString(BackupFile.serializer(), backup)

    fun decode(text: String): BackupFile {
        val backup = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (error: SerializationException) {
            throw InvalidBackupException("Not a valid backup file", error)
        } catch (error: IllegalArgumentException) {
            throw InvalidBackupException("Not a valid backup file", error)
        }
        if (backup.format != BackupFile.FORMAT) {
            throw InvalidBackupException("Unexpected format '${backup.format}'")
        }
        if (backup.version > BackupFile.VERSION) {
            throw InvalidBackupException("Backup version ${backup.version} is newer than this app supports")
        }
        return backup
    }
}
