package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** What a LogQL query needs at the cursor. */
public sealed interface LogqlPlace {
    /** The text is blank. */
    public data object Empty : LogqlPlace

    /** A function or an aggregation starts here. */
    public data object Calculation : LogqlPlace

    /** The first bracket of a function that reads lines, so a selector starts here. */
    public data object Stream : LogqlPlace

    public data class LabelNames(
        /** The matchers that the selector already has. */
        val others: List<LabelMatcher>,
    ) : LogqlPlace

    public data class LabelValues(
        val label: String,
        val others: List<LabelMatcher>,
        /** The place of the string with its quotes. Null if the value has no quote yet. */
        val literal: IntRange?,
    ) : LogqlPlace

    /** The labels that an aggregation keeps or removes. */
    public data class Grouping(
        /** The matchers of the lines that it counts. */
        val matchers: List<LabelMatcher>,
    ) : LogqlPlace

    /** Behind a selector or behind a complete stage. */
    public data class AfterStage(
        /** The place of a pipe that the user already wrote, or else of the cursor. */
        val start: Int,
        /** A function around the selector needs a range at the end. */
        val isInFunction: Boolean,
    ) : LogqlPlace

    /** Behind the pipe of a stage. */
    public data class AfterPipe(
        /** As for [AfterStage]. */
        val isInFunction: Boolean,
    ) : LogqlPlace

    public data object Range : LogqlPlace
}
