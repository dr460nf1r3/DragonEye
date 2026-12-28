package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle.Diverging
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle.OneHue
import org.dr460nf1r3.dragoneye.core.chart.format.RampStyle.TwoHues

private const val CONTINUOUS_COLORS = "continuous-"
private const val RED = 0.0
private const val ORANGE = 30.0
private const val YELLOW = 52.0
private const val GREEN = 120.0
private const val TEAL = 175.0
private const val BLUE = 215.0
private const val PURPLE = 280.0
private const val PINK = 320.0

private val ONE_HUE: Map<String, RampStyle> =
    mapOf(
        "blues" to OneHue(BLUE),
        "greens" to OneHue(GREEN),
        "greys" to OneHue(null),
        "oranges" to OneHue(ORANGE),
        "purples" to OneHue(PURPLE),
        "reds" to OneHue(RED),
    )

private val TWO_HUES: Map<String, RampStyle> =
    mapOf(
        "viridis" to TwoHues(low = PURPLE, high = YELLOW),
        "magma" to TwoHues(low = PURPLE, high = ORANGE),
        "plasma" to TwoHues(low = BLUE, high = YELLOW),
        "inferno" to TwoHues(low = RED, high = YELLOW),
        "cividis" to TwoHues(low = BLUE, high = YELLOW),
        "ylrd" to TwoHues(low = YELLOW, high = RED),
        "blpu" to TwoHues(low = BLUE, high = PURPLE),
        "ylbl" to TwoHues(low = YELLOW, high = BLUE),
        "turbo" to TwoHues(low = BLUE, high = RED),
        "warm" to TwoHues(low = PURPLE, high = YELLOW),
        "cool" to TwoHues(low = PURPLE, high = TEAL),
        "cubehelix" to TwoHues(low = GREEN, high = PINK),
        "bugn" to TwoHues(low = BLUE, high = GREEN),
        "bupu" to TwoHues(low = BLUE, high = PURPLE),
        "gnbu" to TwoHues(low = GREEN, high = BLUE),
        "orrd" to TwoHues(low = ORANGE, high = RED),
        "pubugn" to TwoHues(low = PURPLE, high = TEAL),
        "pubu" to TwoHues(low = PURPLE, high = BLUE),
        "purd" to TwoHues(low = PURPLE, high = RED),
        "rdpu" to TwoHues(low = RED, high = PURPLE),
        "ylgnbu" to TwoHues(low = YELLOW, high = BLUE),
        "ylgn" to TwoHues(low = YELLOW, high = GREEN),
        "ylorbr" to TwoHues(low = YELLOW, high = ORANGE),
        "ylorrd" to TwoHues(low = YELLOW, high = RED),
        "rainbow" to TwoHues(low = PURPLE, high = YELLOW),
        "sinebow" to TwoHues(low = RED, high = TEAL),
    )

// Grafana turns the schemes of D3 around, so that a high value is red.
private val DIVERGING: Map<String, RampStyle> =
    mapOf(
        "grylrd" to Diverging(low = GREEN, high = RED),
        "rdylgr" to Diverging(low = RED, high = GREEN),
        "blylrd" to Diverging(low = BLUE, high = RED),
        "brbg" to Diverging(low = TEAL, high = ORANGE),
        "piyg" to Diverging(low = GREEN, high = PINK),
        "prgn" to Diverging(low = GREEN, high = PURPLE),
        "puor" to Diverging(low = PURPLE, high = ORANGE),
        "rdbu" to Diverging(low = BLUE, high = RED),
        "rdgy" to Diverging(low = null, high = RED),
        "rdylbu" to Diverging(low = BLUE, high = RED),
        "rdylgn" to Diverging(low = GREEN, high = RED),
        "spectral" to Diverging(low = BLUE, high = RED),
    )

internal val RAMP_STYLES: Map<String, RampStyle> = ONE_HUE + TWO_HUES + DIVERGING

/**
 * The style for a continuous colour mode of Grafana, for example `continuous-GrYlRd`, or for a colour scheme of its
 * heatmap, for example `Oranges`. Null for all other names.
 */
internal fun rampStyleOf(scheme: String): RampStyle? = RAMP_STYLES[scheme.removePrefix(CONTINUOUS_COLORS).lowercase()]
