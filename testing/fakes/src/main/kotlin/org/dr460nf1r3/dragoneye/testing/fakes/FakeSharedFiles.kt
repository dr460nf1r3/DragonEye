package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.SharedFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.ByteArrayOutputStream

/** Keeps the files in memory. With an [error] nothing is written. */
class FakeSharedFiles : SharedFiles {
    val saved = linkedMapOf<String, ByteArray>()
    val profiles = mutableListOf<Profile>()
    var error: StackError? = null

    override suspend fun save(
        profile: Profile,
        file: SharedFile,
    ): Outcome<String> {
        profiles += profile
        error?.let { return Outcome.Failure(it) }
        saved[file.name] = ByteArrayOutputStream().also(file.write).toByteArray()
        return Outcome.Success("content://org.example.shared/${file.name}")
    }
}
