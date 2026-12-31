package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.LocalDate

private val MISSING_UNTIL: LocalDate? = LocalDate.of(2027, 6, 30)

private const val PROFILE = "app/src/main/generated/baselineProfiles/baseline-prof.txt"

private val CLASS_WITHOUT_PACKAGE = Regex("^[HSP]*L[^/;]+;", RegexOption.MULTILINE)

/**
 * Android compiles the code in the profile before the first start. The recording needs an emulator with KVM or a
 * device with root, so the pipeline does not do it. `MISSING_UNTIL` is null as soon as the profile exists.
 */
class BaselineProfileTest {
    private val profile = File(Konsist.projectRootPath, PROFILE)

    @Test
    fun `the app has a baseline profile of its own`() {
        if (MISSING_UNTIL == null || profile.exists()) {
            val correction = "Record $PROFILE with scripts/baseline-profile.sh, because it has no code of the app"
            assertTrue(correction, profile.exists() && "Lorg/dr460nf1r3/dragoneye/MainActivity;" in profile.readText())
            assertTrue(
                "$PROFILE has names of R8, which no other build has. Record it from a build without R8",
                CLASS_WITHOUT_PACKAGE !in profile.readText(),
            )
            assertTrue("The profile exists, so set MISSING_UNTIL to null", MISSING_UNTIL == null)
        } else {
            val correction = "Record $PROFILE with scripts/baseline-profile.sh"
            assertTrue(correction, LocalDate.now(Clock.systemUTC()) <= MISSING_UNTIL)
        }
    }
}
