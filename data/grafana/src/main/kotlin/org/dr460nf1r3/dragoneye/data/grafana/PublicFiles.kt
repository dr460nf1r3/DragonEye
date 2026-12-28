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
private val PATH = Regex("""([0-9A-Za-z_-][0-9A-Za-z_.-]*/)*[0-9A-Za-z_-][0-9A-Za-z_.-]*\.[0-9A-Za-z_]+""")

// The largest file of a map in Grafana has 270 kB.
private const val MOST_BYTES = 5_000_000L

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
        ): Outcome<String> = load(profile, path).then { Outcome.Success(it.decodeToString()) }

        override suspend fun image(
            profile: Profile,
            path: String,
        ): Outcome<ByteArray> = load(profile, path)

        private suspend fun load(
            profile: Profile,
            path: String,
        ): Outcome<ByteArray> {
            if (!PATH.matches(path)) return Outcome.Failure(StackError.NotFound)
            return files.computeIfAbsent(profile.id to path) { File() }.load {
                http
                    .read(profile, ApiRequest(ApiRequest.Method.GET, "/public/$path", byteLimit = MOST_BYTES))
                    .then { Outcome.Success(it.toByteArray(Charsets.ISO_8859_1)) }
            }
        }

        /** Several panels can ask for the same file at the same moment, so the others wait for the first one. */
        private class File {
            private val lock = Mutex()
            private var kept = SoftReference<ByteArray>(null)

            suspend fun load(read: suspend () -> Outcome<ByteArray>): Outcome<ByteArray> =
                lock.withLock {
                    val bytes = kept.get()
                    if (bytes == null) {
                        read().also { if (it is Outcome.Success) kept = SoftReference(it.value) }
                    } else {
                        Outcome.Success(bytes)
                    }
                }
        }
    }
