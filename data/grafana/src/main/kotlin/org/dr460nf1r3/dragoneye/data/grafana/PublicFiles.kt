package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.dashboard.GrafanaFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.lang.ref.SoftReference
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

// Folders and a file with an extension. A dot at the start of a name would lead out of the folder.
private val PATH = Regex("""([\w-][\w.-]*/)*[\w-][\w.-]*\.\w+""")

private const val IMAGE_BYTES = 5_000_000L

/** Keeps the files as long as the memory permits it, because they only change with an update of Grafana. */
@Singleton
public class PublicFiles
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
    ) : GrafanaFiles {
        private val files = ConcurrentHashMap<Pair<ProfileId, String>, File>()

        override suspend fun text(
            profile: Profile,
            path: String,
        ): Outcome<String> = load(profile, path, byteLimit = null)

        override suspend fun image(
            profile: Profile,
            path: String,
        ): Outcome<ByteArray> =
            load(profile, path, IMAGE_BYTES).then { Outcome.Success(it.toByteArray(Charsets.ISO_8859_1)) }

        private suspend fun load(
            profile: Profile,
            path: String,
            byteLimit: Long?,
        ): Outcome<String> {
            if (!PATH.matches(path)) return Outcome.Failure(StackError.NotFound)
            return files.computeIfAbsent(profile.id to path) { File() }.load {
                http.read(profile, ApiRequest(ApiRequest.Method.GET, "/public/$path", byteLimit = byteLimit))
            }
        }

        /** Several panels can ask for the same file at the same moment, so the others wait for the first one. */
        private class File {
            private val lock = Mutex()
            private var kept = SoftReference<String>(null)

            suspend fun load(read: suspend () -> Outcome<String>): Outcome<String> =
                lock.withLock {
                    val text = kept.get()
                    if (text == null) {
                        read().also { if (it is Outcome.Success) kept = SoftReference(it.value) }
                    } else {
                        Outcome.Success(text)
                    }
                }
        }
    }
