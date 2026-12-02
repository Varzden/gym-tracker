package com.varzden.gymtracker.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private val backup = BackupFile(
        exportedAt = 1_700_000_000_000L,
        days = listOf(
            BackupDay(
                name = "Push",
                exercises = listOf(
                    BackupExercise(
                        name = "Bench Press",
                        target = "4x6-8",
                        logs = listOf(
                            BackupLog(weightKg = 80.0, sets = 4, reps = "8", loggedAt = 1_699_000_000_000L),
                            BackupLog(weightKg = null, sets = null, reps = "max", loggedAt = 1_699_100_000_000L),
                        ),
                    ),
                    BackupExercise(name = "Dips"),
                ),
            ),
            BackupDay(name = "Rest day"),
        ),
    )

    @Test
    fun `round trips through JSON`() {
        val text = BackupCodec.encode(backup)

        assertTrue(text.contains("\"format\": \"gym-tracker-backup\""))
        assertEquals(backup, BackupCodec.decode(text))
    }

    @Test
    fun `tolerates unknown fields from newer minor revisions`() {
        val text = """
            {"format":"gym-tracker-backup","version":1,"exportedAt":1,"note":"extra",
             "days":[{"name":"Push","colour":"lime","exercises":[{"name":"Bench Press","logs":[{"loggedAt":5}]}]}]}
        """.trimIndent()

        val decoded = BackupCodec.decode(text)

        assertEquals("Bench Press", decoded.days.single().exercises.single().name)
        assertEquals("", decoded.days.single().exercises.single().logs.single().reps)
    }

    @Test
    fun `rejects JSON that is not a backup`() {
        assertThrows(InvalidBackupException::class.java) { BackupCodec.decode("""{"hello":"world"}""") }
        assertThrows(InvalidBackupException::class.java) { BackupCodec.decode("not json at all") }
        assertThrows(InvalidBackupException::class.java) {
            BackupCodec.decode("""{"format":"other-app","version":1,"exportedAt":1,"days":[]}""")
        }
    }

    @Test
    fun `rejects backups from a newer major version`() {
        val text = """{"format":"gym-tracker-backup","version":99,"exportedAt":1,"days":[]}"""
        assertThrows(InvalidBackupException::class.java) { BackupCodec.decode(text) }
    }
}
