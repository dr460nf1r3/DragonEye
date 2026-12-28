package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseAnswer
import org.dr460nf1r3.dragoneye.core.update.ReleaseSource
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion

class FakeReleaseSource(
    latest: Release = Release(ReleaseVersion(major = 0, minor = 1, patch = 0), changes = ""),
) : ReleaseSource {
    var answer: ReleaseAnswer = ReleaseAnswer.Found(latest)

    /** What happens on the phone while the server works. */
    var beforeAnswer: suspend () -> Unit = {}
    var requests = 0
        private set

    override suspend fun latest(): ReleaseAnswer {
        requests++
        beforeAnswer()
        return answer
    }

    override fun pageOf(version: ReleaseVersion): String = "https://releases.example/$version"
}
