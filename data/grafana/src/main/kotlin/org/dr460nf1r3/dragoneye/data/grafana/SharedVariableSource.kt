package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** Reads the variables that dashboards share. The server gives them in parts. */
internal class SharedVariableSource(
    private val http: AuthenticatedHttp,
    private val parserThreads: ParserThreads,
) {
    suspend fun read(
        profile: Profile,
        api: NewerApi,
        folder: String?,
    ): Outcome<SharedVariables> =
        coroutineScope {
            val global = async { list(profile, api, "!$FOLDER_ANNOTATION") }
            val inFolder = folder?.let { async { list(profile, api, "$FOLDER_ANNOTATION=$it") } }
            global.await().then { all ->
                (inFolder?.await() ?: Outcome.Success(emptyList())).then { own ->
                    Outcome.Success(SharedVariables(global = all, folder = own))
                }
            }
        }

    private tailrec suspend fun list(
        profile: Profile,
        api: NewerApi,
        selector: String,
        next: String = "",
        found: List<JsonObject> = emptyList(),
    ): Outcome<List<JsonObject>> {
        val part = if (next.isEmpty()) emptyList() else listOf("continue" to next)
        val request = api.variables(listOf("labelSelector" to selector, "limit" to "$PART_SIZE") + part)
        val answer =
            http.read(profile, request).then { text ->
                parserThreads.parse { decode<Part>(text, subject = "The shared variables") }
            }
        return when (answer) {
            is Outcome.Failure -> {
                answer
            }

            is Outcome.Success -> {
                val all = found + answer.value.items.map { it.spec }
                val following = answer.value.metadata.next
                val isLast = following.isEmpty() || following == next
                if (isLast) {
                    Outcome.Success(all)
                } else {
                    list(
                        profile = profile,
                        api = api,
                        selector = selector,
                        next = following,
                        found = all,
                    )
                }
            }
        }
    }

    @Serializable
    private data class Part(
        val items: List<Item> = emptyList(),
        val metadata: Metadata = Metadata(),
    )

    @Serializable
    private data class Item(
        val spec: JsonObject,
    )

    @Serializable
    private data class Metadata(
        @SerialName("continue")
        val next: String = "",
    )

    private companion object {
        const val PART_SIZE = 500
    }
}
