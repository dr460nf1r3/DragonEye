package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import java.time.temporal.ChronoUnit
import kotlin.time.Duration
import kotlin.time.toJavaDuration

/** Prometheus measures some of its durations and gets others from the configuration, so both have the same units. */
@Composable
@ReadOnlyComposable
internal fun Duration.text(): String = timeText().duration(toJavaDuration(), ChronoUnit.MILLIS)
