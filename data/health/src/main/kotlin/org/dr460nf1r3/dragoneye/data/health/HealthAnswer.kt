package org.dr460nf1r3.dragoneye.data.health

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.format.DateTimeParseException

/** A newer service can send more fields. */
internal val answerFormat: Json = Json { ignoreUnknownKeys = true }

internal inline fun <reified T> decode(response: ApiResponse): Outcome<T> {
    val problem =
        try {
            return Outcome.Success(answerFormat.decodeFromString<T>(response.body))
        } catch (exception: SerializationException) {
            exception
        } catch (exception: DateTimeParseException) {
            exception
        }
    return Outcome.Failure(StackError.Malformed("The status is not readable: $problem"))
}
