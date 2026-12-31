package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.labelText
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget
import org.dr460nf1r3.dragoneye.core.query.target.TargetFilter
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource
import org.dr460nf1r3.dragoneye.core.query.target.accepts
import org.dr460nf1r3.dragoneye.core.query.target.byPool

internal class ListTargets(
    private val source: TargetSource,
    private val moments: Moments,
) : Tool<ListTargets.Input>(
        ToolName.LIST_TARGETS,
        Input.serializer(),
        "Lists the scrape targets of Prometheus with their health and last error. The ones that are down are first.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val filter = TargetFilter(health = input.health, search = input.search)
        return PreparedCall((input.health + input.search).text(), StepTarget.Targets(input.search)) {
            val found = source.targets(profile).orFail().filter(filter::accepts)
            Listing(ResultSize.Unit.TARGETS, line = ::lineOf)
                .answer(found.byPool().flatMap { it.targets }, listOf(moments.note()))
        }
    }

    private fun lineOf(target: ScrapeTarget): String {
        val scrape = target.lastScrape?.let(moments::text) ?: "never"
        val error = target.lastError?.let { " error=${shortLine(it)}" }.orEmpty()
        return "- ${shortLine(target.url)} [${target.health}] pool=${shortLine(target.pool)} last scrape $scrape " +
            "labels=${labelText(target.labels)}$error"
    }

    @Serializable
    data class Input(
        @Meaning("Only targets with one of these states.")
        val health: Set<ScrapeTarget.Health> = emptySet(),
        @Meaning("A part of the address, of a label or of the error.")
        val search: String = "",
    )
}
