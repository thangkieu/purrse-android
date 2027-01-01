package com.thangkieu.purrse.core

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * A currency Purrse supports. Amounts are kept in hundredths of a unit for every currency, like cents,
 * so old data needs no change; [decimals] only says how many to show. [unit] is how many units the
 * Exchange rates page quotes at once (10,000 dong, 100 yen), so the numbers stay readable.
 */
data class Currency(val code: String, val symbol: String, val name: String, val decimals: Int = 2, val unit: Int = 1)

object Currencies {
    const val SGD = "SGD"

    val all = listOf(
        Currency("SGD", "S$", "Singapore dollar"),
        Currency("USD", "US$", "US dollar"),
        Currency("VND", "₫", "Vietnamese dong", decimals = 0, unit = 10_000),
        Currency("MYR", "RM", "Malaysian ringgit"),
        Currency("JPY", "¥", "Japanese yen", decimals = 0, unit = 100),
        Currency("TWD", "NT$", "New Taiwan dollar"),
        Currency("CNY", "CN¥", "Chinese yuan"),
    )

    /** Every currency but SGD, the ones Purrse asks MAS's rates for. */
    val foreign get() = all.filter { it.code != SGD }

    fun of(code: String?): Currency = all.firstOrNull { it.code == code } ?: all[0]

    /** SGD for one unit of [code], from MAS's rates, or null while no rate is known yet. */
    fun sgdPerUnit(rates: Map<String, Double>, code: String): Double? =
        if (code == SGD) 1.0 else rates[code]?.takeIf { it > 0 }

    /** How many [to] one [from] is worth. Pairs without SGD, like VND to USD, are worked out through SGD. */
    fun rate(rates: Map<String, Double>, from: String, to: String): Double? {
        if (from == to) return 1.0
        val a = sgdPerUnit(rates, from) ?: return null
        val b = sgdPerUnit(rates, to) ?: return null
        return a / b
    }

    /** Converts hundredths of [from] to hundredths of [to], or null while a rate is missing. */
    fun convert(rates: Map<String, Double>, cents: Long, from: String, to: String): Long? {
        if (from == to) return cents
        val r = rate(rates, from, to) ?: return null
        return (cents * r).roundToLong()
    }

    /** Reads the rows Frankfurter sends for base SGD: each row's rate is units of the quote per 1 SGD. */
    fun fromRows(rows: List<Pair<String, Double>>): Map<String, Double> =
        rows.filter { (code, r) -> r > 0 && all.any { it.code == code } && code != SGD }.associate { (code, r) -> code to 1.0 / r }
}

/** "S$1,234.56", "US$12.00", "₫25,000,000", "¥1,200". */
fun Money.format(cents: Long, code: String, sign: Boolean = false): String {
    val c = Currencies.of(code)
    if (c.code == Currencies.SGD) return format(cents, sign)
    val a = abs(cents)
    val prefix = when {
        cents < 0 -> "−"
        sign && cents > 0 -> "+"
        else -> ""
    }
    fun group(n: Long) = n.toString().reversed().chunked(3).joinToString(",").reversed()
    return if (c.decimals == 0) "$prefix${c.symbol}${group((a + 50) / 100)}"
    else "$prefix${c.symbol}${group(a / 100)}.${(a % 100).toString().padStart(2, '0')}"
}

/** Short form without cents when whole, in any currency. */
fun Money.short(cents: Long, code: String): String {
    val s = format(cents, code)
    return if (s.endsWith(".00")) s.dropLast(3) else s
}
