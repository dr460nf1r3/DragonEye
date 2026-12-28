package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.GrafanaFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/** Has the [files] of the test by their path, and records what the app asks for. */
class FakeGrafanaFiles(
    var files: Map<String, String> = emptyMap(),
) : GrafanaFiles {
    val requests = mutableListOf<Pair<ProfileId, String>>()

    override suspend fun text(
        profile: Profile,
        path: String,
    ): Outcome<String> {
        requests += profile.id to path
        return files[path]?.let { Outcome.Success(it) } ?: Outcome.Failure(StackError.NotFound)
    }

    override suspend fun image(
        profile: Profile,
        path: String,
    ): Outcome<ByteArray> = text(profile, path).then { Outcome.Success(it.toByteArray(Charsets.ISO_8859_1)) }
}
