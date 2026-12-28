package org.dr460nf1r3.dragoneye.core.chart.format

// The number is the power of a thousand at which the values of the data source are.
private val DECIMAL_SYMBOLS =
    mapOf(
        "" to mapOf("sishort" to 0),
        "cd" to mapOf("candela" to 0),
        "FLOPS" to
            mapOf(
                "flops" to 0,
                "mflops" to 2,
                "gflops" to 3,
                "tflops" to 4,
                "pflops" to 5,
                "eflops" to 6,
                "zflops" to 7,
                "yflops" to 8,
            ),
        "B" to
            mapOf(
                "decbytes" to 0,
                "deckbytes" to 1,
                "decmbytes" to 2,
                "decgbytes" to 3,
                "dectbytes" to 4,
                "decpbytes" to 5,
            ),
        "b" to mapOf("decbits" to 0),
        "p/s" to mapOf("pps" to 0),
        "B/s" to mapOf("Bps" to 0, "KBs" to 1, "MBs" to 2, "GBs" to 3, "TBs" to 4, "PBs" to 5),
        "b/s" to mapOf("bps" to 0, "Kbits" to 1, "Mbits" to 2, "Gbits" to 3, "Tbits" to 4, "Pbits" to 5),
        "W" to mapOf("watt" to 0, "kwatt" to 1, "megwatt" to 2, "gwatt" to 3, "mwatt" to -1),
        "W/m²" to mapOf("Wm2" to 0),
        "VA" to mapOf("voltamp" to 0, "kvoltamp" to 1),
        "VAr" to mapOf("voltampreact" to 0, "kvoltampreact" to 1),
        "Wh" to mapOf("watth" to 0, "kwatth" to 1, "mwatth" to 2),
        "Wh/kg" to mapOf("watthperkg" to 0),
        "W-Min" to mapOf("kwattm" to 1),
        "Ah" to mapOf("amph" to 0, "kamph" to 1, "mamph" to -1),
        "J" to mapOf("joule" to 0),
        "eV" to mapOf("ev" to 0),
        "A" to mapOf("amp" to 0, "kamp" to 1, "mamp" to -1),
        "V" to mapOf("volt" to 0, "kvolt" to 1, "mvolt" to -1),
        "Ω" to mapOf("mohm" to -1, "ohm" to 0, "kohm" to 1, "Mohm" to 2),
        "F" to mapOf("farad" to 0, "µfarad" to -2, "nfarad" to -3, "pfarad" to -4, "ffarad" to -5),
        "H" to mapOf("henry" to 0, "mhenry" to -1, "µhenry" to -2),
        "Lm" to mapOf("lumens" to 0),
        "Nm" to mapOf("forceNm" to 0, "forcekNm" to 1),
        "N" to mapOf("forceN" to 0, "forcekN" to 1),
        "H/s" to mapOf("Hs" to 0, "KHs" to 1, "MHs" to 2, "GHs" to 3, "THs" to 4, "PHs" to 5, "EHs" to 6),
        "g" to mapOf("massmg" to -1, "massg" to 0, "masskg" to 1),
        "m" to mapOf("lengthmm" to -1, "lengthm" to 0, "lengthkm" to 1),
        "bar" to mapOf("pressurembar" to -1, "pressurebar" to 0, "pressurekbar" to 1),
        "Pa" to mapOf("pressurepa" to 0),
        "Bq" to mapOf("radbq" to 0),
        "Ci" to mapOf("radci" to 0),
        "Gy" to mapOf("radgy" to 0),
        "rad" to mapOf("radrad" to 0),
        "Sv" to mapOf("radsv" to 0, "radmsv" to -1, "radusv" to -2),
        "rem" to mapOf("radrem" to 0),
        "C/kg" to mapOf("radexpckg" to 0),
        "R" to mapOf("radr" to 0),
        "Sv/h" to mapOf("radsvh" to 0, "radmsvh" to -1, "radusvh" to -2),
        "Hz" to mapOf("rothz" to 0, "rotkhz" to 1, "rotmhz" to 2, "rotghz" to 3, "hertz" to 0),
        "L" to mapOf("mlitre" to -1, "litre" to 0),
    )
private val BINARY_SYMBOLS =
    mapOf(
        "B" to mapOf("bytes" to 0, "kbytes" to 1, "mbytes" to 2, "gbytes" to 3, "tbytes" to 4, "pbytes" to 5),
        "b" to mapOf("bits" to 0),
        "B/s" to mapOf("binBps" to 0, "KiBs" to 1, "MiBs" to 2, "GiBs" to 3, "TiBs" to 4, "PiBs" to 5),
        "b/s" to mapOf("binbps" to 0, "Kibits" to 1, "Mibits" to 2, "Gibits" to 3, "Tibits" to 4, "Pibits" to 5),
    )

/** Ported from packages/grafana-data/src/valueFormats/categories.ts of Grafana 13.4.0 (Apache-2.0). */
internal val DECIMAL_UNITS: Map<String, UnitFormat> =
    DECIMAL_SYMBOLS
        .flatMap { (symbol, powers) -> powers.map { (id, power) -> id to decimalUnit(symbol, power) } }
        .toMap()

/** Ported from packages/grafana-data/src/valueFormats/categories.ts of Grafana 13.4.0 (Apache-2.0). */
internal val BINARY_UNITS: Map<String, UnitFormat> =
    BINARY_SYMBOLS
        .flatMap { (symbol, powers) -> powers.map { (id, power) -> id to binaryUnit(symbol, power) } }
        .toMap()
