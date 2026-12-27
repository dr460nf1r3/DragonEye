package org.dr460nf1r3.dragoneye.feature.health.report

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.feature.health.R
import java.time.Instant

/** Writes one value. It only marks a value for one of the [problems], so the marks and the summary agree. */
internal class FactWriter(
    private val problems: List<HealthProblem>,
    val text: HealthText,
) {
    fun write(
        @StringRes label: Int,
        value: String,
        problem: HealthProblem? = null,
    ): HealthFact = write(text.string(label), value, problem)

    fun write(
        label: String,
        value: String,
        problem: HealthProblem?,
    ): HealthFact = HealthFact(label, value, problem.takeIf { it in problems })

    fun uptime(startedAt: Instant): HealthFact = write(R.string.health_uptime, text.uptime(startedAt))

    fun configuration(
        reload: ConfigurationReload,
        problem: HealthProblem,
    ): HealthFact {
        val sentence =
            if (reload.isSuccessful) R.string.health_configuration_loaded else R.string.health_configuration_refused
        return write(R.string.health_configuration, text.string(sentence, text.age(reload.loadedAt)), problem)
    }
}

/** A value that is not known has no fact. The gaps of the [ServiceReport] say why. */
internal fun <T> Reading<T>.facts(write: (T) -> List<HealthFact>): List<HealthFact> =
    if (this is Reading.Known) write(value) else emptyList()
