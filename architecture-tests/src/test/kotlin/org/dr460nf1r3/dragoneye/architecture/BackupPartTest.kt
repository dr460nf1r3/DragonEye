package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

private val SETTINGS_FILE = Regex(""""([\w-]+)\.json"""")
private val SEALED_FILE = Regex("""\bstorage\s*\.open\(\s*([^,\s]+)""")
private val PART = Regex("""\b(?:SettingPart|ProfilePart)<""")
private val PART_NAME = Regex("""\bname(?:: String)? = "([\w-]+)"""")

/**
 * A new store must not be missing in a backup without a decision, because the user would notice it only after the old
 * phone is gone (docs/specs/backup.md). A part has the name of the file that it reads.
 */
class BackupPartTest {
    private val files = productionFiles.filterNot { it.gradlePath == RELAY || it.gradlePath.startsWith(":testing:") }
    private val opened =
        files.filter { it.name == "SettingsFiles" }.flatMap { file -> file.text.namesOf(SETTINGS_FILE) } +
            files.filter { "SealedStorage" in it.text }.flatMap { file ->
                file.text.namesOf(SEALED_FILE).map { name -> file.text.textOrConstant(name) }
            }
    private val parts =
        files
            .asSequence()
            .filterNot { it.gradlePath == ":core:backup" }
            .filter { PART.containsMatchIn(it.text) }
            .flatMap { it.text.namesOf(PART_NAME) }
            .toSet()

    @Test
    fun `each file has a part in the backup or a reason`() {
        assertEquals(
            "Add a SettingPart or a ProfilePart with the name of the file, or the reason why the backup has none",
            emptySet<String>(),
            opened.toSet() - parts - REASONS.keys,
        )
    }

    @Test
    fun `each part has a file, and each reason is still necessary`() {
        assertEquals(emptySet<String>(), parts - opened.toSet() - OTHER_NAMES.keys)
        assertEquals(emptySet<String>(), REASONS.keys - opened.toSet() + REASONS.keys.intersect(parts))
        assertEquals(emptySet<String>(), OTHER_NAMES.keys - parts + OTHER_NAMES.keys.intersect(opened.toSet()))
    }

    private fun String.namesOf(pattern: Regex): List<String> = pattern.findAll(this).map { it.groupValues[1] }.toList()

    private fun String.textOrConstant(name: String): String =
        if (name.startsWith('"')) {
            name.trim('"')
        } else {
            checkNotNull(Regex("""\bval $name = "([\w-]+)"""").find(this)) { "$name is not in the file" }.groupValues[1]
        }

    private companion object {
        /** The file and the reason why a backup has no part for it. */
        val REASONS =
            mapOf(
                "profiles" to "core:backup writes the profiles itself, because each part needs the ID of one.",
                "pending-ends" to "It has the profiles that must go from this phone.",
                "surfaces" to "Android gives each widget a number on one phone.",
                "recent" to "The user did not enter or choose it, and the next openings fill it again.",
                "investigations" to "An investigation is over when its alert is.",
                "restore-journal" to "It is about one restore on this phone.",
            )

        /** The part and the reason why it has another name than its file. */
        val OTHER_NAMES = mapOf("relays" to "The logins of Grafana and the relay are in the file of the sessions.")
    }
}
