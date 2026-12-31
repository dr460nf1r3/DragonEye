package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolDescription
import org.dr460nf1r3.dragoneye.core.model.Profile

/** One thing that the model can ask the app for. The class of the input also gives the schema. */
internal abstract class Tool<I : Any>(
    val name: ToolName,
    private val serializer: KSerializer<I>,
    description: String,
) {
    val description: ToolDescription = ToolDescription(name.text, description, schemaOf(serializer.descriptor))

    /** Checks the [input] of the model, and fails with a [ToolFailure] if it is not valid. It sends no query. */
    suspend fun prepare(
        profile: Profile,
        input: String,
    ): PreparedCall = prepare(profile, readInput(serializer, input))

    protected abstract suspend fun prepare(
        profile: Profile,
        input: I,
    ): PreparedCall
}
