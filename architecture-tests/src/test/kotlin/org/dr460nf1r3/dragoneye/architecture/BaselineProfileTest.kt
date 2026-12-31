package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val PROFILE = "app/src/main/generated/baselineProfiles/baseline-prof.txt"

private val CLASS_WITHOUT_PACKAGE = Regex("^[HSP]*L[^/;]+;", RegexOption.MULTILINE)

/**
 * Android compiles the code in the profile before the first start. The recording needs an emulator with KVM or a
 * device with root, so the pipeline does not do it.
 */
class BaselineProfileTest {
    private val profile = File(Konsist.projectRootPath, PROFILE)

    @Test
    fun `the app has a baseline profile of its own`() {
        val correction = "Record $PROFILE with scripts/baseline-profile.sh, because it has no code of the app"
        assertTrue(correction, profile.exists() && "Lorg/dr460nf1r3/dragoneye/MainActivity;" in profile.readText())
        assertTrue(
            "$PROFILE has names of R8, which no other build has. Record it from a build without R8",
            CLASS_WITHOUT_PACKAGE !in profile.readText(),
        )
    }
}
