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
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

// Folders and a file with an extension. A dot at the start of a name would lead out of the folder.
private val PATH = Regex("""([\w-][\w.-]*/)*[\w-][\w.-]*\.\w+""")

/** Keeps each file until the app ends, because it only changes with an update of Grafana. */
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
        ): Outcome<String> {
            if (!PATH.matches(path)) return Outcome.Failure(StackError.NotFound)
            return files.computeIfAbsent(profile.id to path) { File() }.load {
                http.read(profile, ApiRequest(ApiRequest.Method.GET, "/public/$path"))
            }
        }

        /** Several panels can ask for the same file at the same moment, so the others wait for the first one. */
        private class File {
            private val lock = Mutex()
            private var text: Outcome<String> = Outcome.Failure(StackError.NotFound)

            suspend fun load(read: suspend () -> Outcome<String>): Outcome<String> =
                lock.withLock {
                    if (text is Outcome.Failure) text = read()
                    text
                }
        }
    }
