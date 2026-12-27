package org.dr460nf1r3.dragoneye.core.chart.format

private val PREFIX_CURRENCIES =
    mapOf(
        "currencyUSD" to "\$",
        "currencyGBP" to "£",
        "currencyEUR" to "€",
        "currencyJPY" to "¥",
        "currencyRUB" to "₽",
        "currencyUAH" to "₴",
        "currencyBRL" to "R\$",
        "currencyCZK" to "czk",
        "currencyCHF" to "CHF",
        "currencyPLN" to "PLN",
        "currencyBTC" to "฿",
        "currencymBTC" to "mBTC",
        "currencyμBTC" to "μBTC",
        "currencyZAR" to "R",
        "currencyINR" to "₹",
        "currencyKRW" to "₩",
        "currencyIDR" to "Rp",
        "currencyPHP" to "PHP",
        "currencyMYR" to "RM",
        "currencyXPF" to "XPF",
        "currencyBGN" to "BGN",
        "currencyPYG" to "₲",
        "currencyUYU" to "UYU",
        "currencyILS" to "₪",
    )
private val SUFFIX_CURRENCIES =
    mapOf(
        "currencyDKK" to "kr",
        "currencyISK" to "kr",
        "currencyNOK" to "kr",
        "currencySEK" to "kr",
        "currencyVND" to "đ",
        "currencyTRY" to "₺",
    )

/** Ported from packages/grafana-data/src/valueFormats/categories.ts of Grafana 13.4.0 (Apache-2.0). */
internal val CURRENCIES: Map<String, UnitFormat> =
    PREFIX_CURRENCIES.mapValues { (_, symbol) -> currency(symbol) } +
        SUFFIX_CURRENCIES.mapValues { (_, symbol) -> currency(symbol, isSuffix = true) }
