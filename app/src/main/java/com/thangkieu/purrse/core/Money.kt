package com.thangkieu.purrse.core

import kotlin.math.abs

object Money {
    /** 123456 -> "S$1,234.56". */
    fun format(cents: Long, sign: Boolean = false): String {
        val a = abs(cents)
        val dollars = a / 100
        val c = a % 100
        val grouped = dollars.toString().reversed().chunked(3).joinToString(",").reversed()
        val prefix = when {
            cents < 0 -> "−"
            sign && cents > 0 -> "+"
            else -> ""
        }
        return "${prefix}S$$grouped.${c.toString().padStart(2, '0')}"
    }

    /** Short form without cents when whole: "S$1,200". */
    fun short(cents: Long): String {
        val s = format(cents)
        return if (s.endsWith(".00")) s.dropLast(3) else s
    }

    /** "1,234.5", "12", "S$ 3.40" -> cents, or null. */
    fun parse(text: String): Long? {
        val t = text.replace("S$", "").replace("SGD", "", ignoreCase = true).replace("$", "")
            .replace(",", "").trim()
        if (t.isEmpty()) return null
        val m = Regex("""^(\d+)(?:\.(\d{1,2}))?$""").matchEntire(t) ?: return null
        val whole = m.groupValues[1].toLongOrNull() ?: return null
        val frac = m.groupValues[2].padEnd(2, '0').ifEmpty { "00" }.toLong()
        return whole * 100 + frac
    }

    /** Cents to text for an edit field: 1250 -> "12.50". */
    fun editText(cents: Long): String = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
}
