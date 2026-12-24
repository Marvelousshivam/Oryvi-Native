package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    private val fast = 1000
    private val data = OryviData(
        mapOf(
            LocalDate.of(2026, 1, 1) to DayLog(Flow.Heavy, setOf("Cramps", "Fatigue"), "Tired", "नोट \"quoted\"\nline two"),
            LocalDate.of(2026, 1, 9) to DayLog(mood = "Calm"),
        ),
        CycleSettings(31, 4, setOf(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 11, 2)), Regularity.Varies, Situation.Perimenopause, AgeBand.From45, Goal.Patterns, setOf("Cramps"), setOf("Dizziness"), setOf(LocalDate.of(2025, 11, 2))),
    )
    private val made = Backup.create("correct horse", fast)
    private val file = Backup.seal(data, made.keys)

    @Test fun passphraseOpensIt() = assertEquals(data, Backup.open(file, "correct horse"))
    @Test fun blankSettingsSurvive() = assertEquals(OryviData(), Codec.decode(Codec.encode(OryviData())))
    @Test fun recoveryKeyOpensIt() = assertEquals(data, Backup.open(file, made.recoveryKey))
    @Test fun sloppyRecoveryKeyOpensIt() =
        assertEquals(data, Backup.open(file, " " + made.recoveryKey.lowercase().replace('-', ' ').replace('0', 'o') + " "))
    @Test fun wrongSecretIsRefused() { assertThrows(WrongSecret::class.java) { Backup.open(file, "Correct horse") } }
    @Test fun emptySecretIsRefused() { assertThrows(WrongSecret::class.java) { Backup.open(file, "") } }
    @Test fun nothingReadableInTheFile() {
        val text = String(file, Charsets.ISO_8859_1)
        for (w in listOf("Cramps", "Heavy", "2026", "correct horse", made.recoveryKey)) assertFalse(w, w in text)
    }
    @Test fun everyChangedByteIsCaught() {
        for (i in file.indices step 7) {
            val bad = file.clone(); bad[i] = (bad[i].toInt() xor 1).toByte()
            try { Backup.open(bad, "correct horse"); fail("byte $i") } catch (_: BadBackup) {} catch (_: WrongSecret) {}
        }
    }
    @Test fun cutOffFilesAreCaught() {
        for (n in 0 until file.size step 11) try { Backup.open(file.copyOf(n), "correct horse"); fail("$n") } catch (_: BadBackup) {}
    }
    @Test fun sameDataNeverLooksTheSame() = assertFalse(file.contentEquals(Backup.seal(data, made.keys)))
    @Test fun hostileIterationCountIsRefused() {
        val s = String(file, Charsets.ISO_8859_1).replace("\"iterations\":1000", "\"iterations\":2000000000")
        assertThrows(BadBackup::class.java) { Backup.open(s.toByteArray(Charsets.ISO_8859_1), "correct horse") }
    }
    @Test fun realStrengthWorks() {
        val b = Backup.create("a long passphrase")
        assertEquals(data, Backup.open(Backup.seal(data, b.keys), "a long passphrase"))
    }
}
